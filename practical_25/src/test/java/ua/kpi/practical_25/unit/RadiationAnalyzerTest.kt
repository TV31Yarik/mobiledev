package ua.kpi.practical_25.unit

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import ua.kpi.npp.data.DoseReading
import ua.kpi.npp.data.NppData
import ua.kpi.npp.data.NppTime
import ua.kpi.npp.data.RadiationAnalyzer
import ua.kpi.npp.data.RadiationAnalyzer.Trend
import ua.kpi.npp.data.RadiationAnalyzer.Validation
import ua.kpi.npp.data.RadiationLevel

/** Тести спільної бізнес-логіки аналізу фону (модуль npp), яку використовують усі застосунки ПР6. */
class RadiationAnalyzerTest {
    @Test fun level_boundaries() {
        assertEquals(RadiationLevel.NORMAL, RadiationLevel.of(0.299))
        assertEquals(RadiationLevel.ELEVATED, RadiationLevel.of(0.30))
        assertEquals(RadiationLevel.ELEVATED, RadiationLevel.of(1.199))
        assertEquals(RadiationLevel.ALARM, RadiationLevel.of(1.20))
    }

    @Test fun stats_emptyAndValues() {
        assertNull(RadiationAnalyzer.stats(emptyList()))
        val s = RadiationAnalyzer.stats(listOf(0.1, 0.2, 0.6))!!
        assertEquals(0.3, s.average, 1e-9); assertEquals(0.1, s.min, 0.0); assertEquals(RadiationLevel.ELEVATED, s.maxLevel)
    }

    @Test fun trend_detection() {
        assertEquals(Trend.RISING, RadiationAnalyzer.trend(listOf(0.1, 0.1, 0.1, 0.15, 0.2, 0.2)))
        assertEquals(Trend.FALLING, RadiationAnalyzer.trend(listOf(0.3, 0.3, 0.2, 0.2, 0.1, 0.1)))
        assertEquals(Trend.STABLE, RadiationAnalyzer.trend(listOf(0.1, 0.101, 0.1, 0.102, 0.1, 0.101)))
        assertEquals(Trend.STABLE, RadiationAnalyzer.trend(listOf(0.1, 0.5)))
    }

    @Test fun movingAverage_andSpikes() {
        assertEquals(listOf(1.0, 1.5, 2.5), RadiationAnalyzer.movingAverage(listOf(1.0, 2.0, 3.0), 2))
        val v = List(10) { 0.12 } + 0.5 + List(3) { 0.12 }
        assertEquals(listOf(10), RadiationAnalyzer.spikes(v))
    }

    @Test fun accumulatedDose_trapezoid() {
        val t0 = NppTime.DEMO_START
        val r = listOf(DoseReading(t0 + NppTime.HOUR, "P1", 0.3), DoseReading(t0, "P1", 0.1), DoseReading(t0 + 2 * NppTime.HOUR, "P1", 0.3))
        assertEquals(0.5, RadiationAnalyzer.accumulatedDose(r), 1e-9)     // (0.1+0.3)/2 + (0.3+0.3)/2
        assertEquals(0.0, RadiationAnalyzer.accumulatedDose(r.take(1)), 0.0)
    }

    @Test fun validateDose_cases() {
        assertEquals(Validation.Ok(0.15), RadiationAnalyzer.validateDose("0,15"))
        assertTrue(RadiationAnalyzer.validateDose("") is Validation.Error)
        assertTrue(RadiationAnalyzer.validateDose("-0.1") is Validation.Error)
        assertTrue(RadiationAnalyzer.validateDose("150") is Validation.Error)
    }

    @Test fun generator_isDeterministic_andHasIncident() {
        assertEquals(NppData.readings(48), NppData.readings(48))
        val storage = NppData.series("S1", 48).map { it.doseRate }
        assertTrue(storage.max() >= 1.2)
        assertTrue(NppData.series("P1", 48).all { it.level == RadiationLevel.NORMAL })
    }
}
