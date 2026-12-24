package ua.kpi.npp.data

import kotlin.math.PI
import kotlin.math.max
import kotlin.math.sin
import kotlin.random.Random

/**
 * Генератор правдоподібних показників АЕС (детермінований: однаковий seed → однакові дані).
 * Потужність дози = природний фон поста + добові коливання (радон, опади) + шум;
 * пости біля енергоблоків і сховища мають трохи вищий фон. Можна задати «інцидент» —
 * короткочасне підвищення на одному посту.
 */
object NppData {
    private val baseByType = mapOf(
        PostType.UNIT to 0.16, PostType.STORAGE to 0.21, PostType.PERIMETER to 0.13, PostType.SETTLEMENT to 0.11
    )

    data class Incident(val postId: String, val fromHour: Int, val hours: Int, val peak: Double)

    /** Погодинні виміри для всіх (або обраних) постів за [hours] годин від [start]. */
    fun readings(
        hours: Int,
        start: Long = NppTime.DEMO_START,
        seed: Int = 4,
        posts: List<MonitoringPost> = NppCatalog.posts,
        incident: Incident? = Incident("S1", 30, 5, 1.1)
    ): List<DoseReading> {
        val rnd = Random(seed)
        val out = ArrayList<DoseReading>(hours * posts.size)
        for (h in 0 until hours) {
            for (p in posts) {
                val base = baseByType.getValue(p.type)
                val daily = 0.015 * sin(2 * PI * ((h + 6) % 24) / 24.0)
                var value = base + daily + rnd.nextDouble(-0.012, 0.012)
                if (incident != null && p.id == incident.postId && h in incident.fromHour until incident.fromHour + incident.hours) {
                    val k = h - incident.fromHour
                    value += incident.peak * sin(PI * (k + 0.5) / incident.hours)
                }
                out += DoseReading(start + h * NppTime.HOUR, p.id, round3(max(0.05, value)))
            }
        }
        return out
    }

    /** Ряд значень одного поста. */
    fun series(postId: String, hours: Int, seed: Int = 4, incident: Incident? = Incident("S1", 30, 5, 1.1)): List<DoseReading> =
        readings(hours, seed = seed, posts = listOfNotNull(NppCatalog.post(postId)), incident = incident)

    /** Технологічний стан енергоблоків (блок №3 — у ремонті, №4 — зі зниженою потужністю). */
    fun unitStates(seed: Int = 4): List<UnitState> {
        val rnd = Random(seed)
        return NppCatalog.units.map { u ->
            when (u.number) {
                3 -> UnitState(u, 0.0, 62.0 + rnd.nextDouble(0.0, 2.0), 0.1, UnitStatus.OUTAGE)
                4 -> UnitState(u, 742.0 + rnd.nextDouble(-5.0, 5.0), 305.0 + rnd.nextDouble(-1.0, 1.0), 15.6, UnitStatus.REDUCED)
                else -> UnitState(u, 985.0 + rnd.nextDouble(-12.0, 10.0), 318.0 + rnd.nextDouble(-1.5, 1.5), 15.7, UnitStatus.RUNNING)
            }
        }
    }

    /** Погодинна електрична потужність блока, МВт (для графіків і звітів). */
    fun unitPowerSeries(state: UnitState, hours: Int, seed: Int = 4): List<Double> {
        val rnd = Random(seed * 31 + state.unit.number)
        return List(hours) { h ->
            if (state.status == UnitStatus.OUTAGE) 0.0
            else round1(state.powerMw + 6 * sin(2 * PI * h / 24.0) + rnd.nextDouble(-4.0, 4.0))
        }
    }

    fun round3(v: Double) = Math.round(v * 1000) / 1000.0
    fun round1(v: Double) = Math.round(v * 10) / 10.0
}
