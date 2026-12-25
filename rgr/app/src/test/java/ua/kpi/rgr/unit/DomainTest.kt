package ua.kpi.rgr.unit

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import ua.kpi.rgr.TestData
import ua.kpi.rgr.domain.CsvCodec
import ua.kpi.rgr.domain.DoseReading
import ua.kpi.rgr.domain.Forecaster
import ua.kpi.rgr.domain.GeoMath
import ua.kpi.rgr.domain.GeoPos
import ua.kpi.rgr.domain.Meteo
import ua.kpi.rgr.domain.RadiationAnalyzer
import ua.kpi.rgr.domain.RadiationAnalyzer.Validation
import ua.kpi.rgr.domain.RadiationLevel
import ua.kpi.rgr.domain.ReadingGenerator
import ua.kpi.rgr.domain.ReadingSource
import ua.kpi.rgr.domain.Station
import ua.kpi.rgr.domain.Time

/** Unit-тести бізнес-логіки (шар domain, без Android). */
class DomainTest {
    private val t0 = Time.of(2026, 12, 4, 0)

    @Test fun level_boundaries() {
        assertEquals(RadiationLevel.NORMAL, RadiationLevel.of(0.299))
        assertEquals(RadiationLevel.ELEVATED, RadiationLevel.of(0.30))
        assertEquals(RadiationLevel.ALARM, RadiationLevel.of(1.20))
    }

    @Test fun escalation_onlyWhenLevelRises() {
        assertEquals(RadiationLevel.ELEVATED, RadiationAnalyzer.escalation(0.15, 0.45))
        assertEquals(RadiationLevel.ALARM, RadiationAnalyzer.escalation(0.45, 1.3))
        assertNull(RadiationAnalyzer.escalation(0.45, 0.6))       // той самий рівень
        assertNull(RadiationAnalyzer.escalation(1.3, 0.2))        // зниження
        assertEquals(RadiationLevel.ELEVATED, RadiationAnalyzer.escalation(null, 0.5))
    }

    @Test fun validateDose_cases() {
        assertEquals(Validation.Ok(0.15), RadiationAnalyzer.validateDose(" 0,15 "))
        assertEquals(Validation.Error("Введіть значення"), RadiationAnalyzer.validateDose(""))
        assertEquals(Validation.Error("Некоректне число"), RadiationAnalyzer.validateDose("0.1.2"))
        assertEquals(Validation.Error("Значення не може бути від'ємним"), RadiationAnalyzer.validateDose("-1"))
        assertTrue(RadiationAnalyzer.validateDose("150") is Validation.Error)
    }

    @Test fun stats_trend_and_accumulatedDose() {
        val s = RadiationAnalyzer.stats(listOf(0.1, 0.2, 0.6))!!
        assertEquals(0.3, s.average, 1e-9); assertEquals(RadiationLevel.ELEVATED, s.maxLevel)
        assertNull(RadiationAnalyzer.stats(emptyList()))
        assertEquals(RadiationAnalyzer.Trend.RISING, RadiationAnalyzer.trend(listOf(0.1, 0.1, 0.15, 0.2, 0.2, 0.2)))
        assertEquals(RadiationAnalyzer.Trend.STABLE, RadiationAnalyzer.trend(listOf(0.1, 0.101, 0.1, 0.1, 0.101, 0.1)))
        val r = listOf(DoseReading("P1", t0, 0.1), DoseReading("P1", t0 + 2 * Time.HOUR, 0.3), DoseReading("P1", t0 + Time.HOUR, 0.3))
        assertEquals(0.5, RadiationAnalyzer.accumulatedDose(r), 1e-9)   // (0.1+0.3)/2 + (0.3+0.3)/2
    }

    @Test fun holt_followsLinearTrend() {
        val f = Forecaster.holt(listOf(0.10, 0.12, 0.14, 0.16, 0.18, 0.20), 3, phi = 1.0)!!
        assertEquals(0.22, f.points[0], 0.01); assertEquals(0.26, f.points[2], 0.015)
        assertEquals(1, Forecaster.holt(listOf(0.24, 0.26, 0.28), 5, phi = 1.0)!!.stepsTo(0.299))
        assertNull(Forecaster.holt(listOf(0.1), 3))
        // Із затуханням прогноз після сплеску зростає повільніше, ніж лінійна екстраполяція
        val spike = listOf(0.2, 0.2, 0.2, 0.55, 1.1, 1.31)
        assertTrue(Forecaster.holt(spike, 6)!!.points.last() < Forecaster.holt(spike, 6, phi = 1.0)!!.points.last())
        assertTrue(Forecaster.holt(listOf(0.3, 0.2, 0.1, 0.05), 6)!!.points.all { it >= 0 })   // не від'ємний
    }

    @Test fun geo_distance_bearing_idw() {
        val kyiv = GeoPos(50.4501, 30.5234); val lviv = GeoPos(49.8397, 24.0297)
        assertEquals(468.0, GeoMath.distanceKm(kyiv, lviv), 5.0)
        assertEquals(90.0, GeoMath.bearingDeg(GeoPos(0.0, 0.0), GeoPos(0.0, 1.0)), 1e-6)
        assertEquals(10.0, GeoMath.angleDiff(355.0, 5.0), 1e-9)
        assertEquals("Пд", GeoMath.compass(185.0))
        val a = GeoPos(49.0, 31.0); val b = GeoPos(49.0, 31.02)
        assertEquals(0.2, GeoMath.idw(GeoPos(49.0, 31.01), listOf(a to 0.1, b to 0.3))!!, 1e-6)  // посередині — середнє
        assertEquals(0.1, GeoMath.idw(a, listOf(a to 0.1, b to 0.3))!!, 0.0)
        assertNull(GeoMath.idw(a, emptyList()))
        assertEquals("Z1", GeoMath.nearest(Station.toGeo(0.4, 2.0), Station.posts)!!.post.id)
    }

    @Test fun meteo_downwindAndWashout() {
        // Вітер з півдня (200°) дме на північ ~20° → північний пост СЗЗ у секторі переносу
        val down = Meteo.downwindPosts(TestData.WEATHER, Station.posts).map { it.id }
        assertTrue("Z1" in down); assertTrue("Z2" !in down)
        assertTrue(Meteo.downwindPosts(TestData.WEATHER.copy(windSpeedMs = 0.2), Station.posts).isEmpty())  // штиль
        assertTrue(Meteo.washoutRisk(TestData.RAIN)); assertTrue(!Meteo.washoutRisk(TestData.WEATHER))
    }

    @Test fun generator_deterministic_withIncident() {
        val day = ReadingGenerator.readings(t0, t0 + 24 * Time.HOUR)
        assertEquals(24 * 8, day.size)
        assertEquals(day, ReadingGenerator.readings(t0, t0 + 24 * Time.HOUR))
        val s1 = day.filter { it.postId == "S1" }
        assertTrue(s1.maxOf { it.doseRate } >= 1.2)
        assertTrue(day.filter { it.postId != "S1" }.all { it.level == RadiationLevel.NORMAL })
    }

    @Test fun csv_roundTrip_andErrors() {
        val list = listOf(DoseReading("P1", t0, 0.151), DoseReading("S1", t0 + Time.HOUR, 0.42, ReadingSource.MANUAL, "перевірка, \"переносний\""))
        val back = CsvCodec.decode(CsvCodec.encode(list))
        assertEquals(list.map { it.copy(synced = true) }, back.readings); assertTrue(back.errors.isEmpty())
        val bad = CsvCodec.decode(CsvCodec.HEADER + "\n04.12.2026 25:00,P1,0.1,AUTO,\n04.12.2026 10:00,XX,0.1,AUTO,\n04.12.2026 10:00,P1,-3,AUTO,\n04.12.2026 10:00,P1,0.1,AUTO,ok")
        assertEquals(1, bad.readings.size); assertEquals(3, bad.errors.size)
        assertNotNull(bad.errors.firstOrNull { it.startsWith("Рядок 3") && it.contains("невідомий пост") })
    }
}
