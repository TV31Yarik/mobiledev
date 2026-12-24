package ua.kpi.practical_19.data

import kotlin.math.PI
import kotlin.math.max
import kotlin.math.sin
import kotlin.random.Random

/** Зона споживання власних потреб ВЕС. */
enum class Zone(val title: String, val baseKw: Double) {
    ADMIN("Адмінкорпус", 42.0), SUBSTATION("Підстанція", 85.0), LIGHTING("Освітлення", 18.0),
    COOLING("Охолодження", 64.0), STORAGE("СНЕ (заряд)", 120.0)
}

/** Погодинне значення: споживання (кВт·год) і виробіток станції (МВт·год). */
data class HourPoint(val hour: Int, val consumptionKwh: Double, val generationMwh: Double, val byZone: Map<Zone, Double>) {
    /** Мітка: «Пн 14:00» — день тижня і година. */
    val label: String get() = "${DAYS[(hour / 24) % 7]} %02d:00".format(hour % 24)
    companion object { val DAYS = listOf("Пн", "Вт", "Ср", "Чт", "Пт", "Сб", "Нд") }
}

/**
 * Генератор даних енергоспоживання (власні потреби ВЕС): добовий цикл
 * (вдень більше, вночі менше освітлення), тижневі коливання і шум.
 */
object EnergyGenerator {
    fun point(hour: Int, seed: Int = 7): HourPoint {
        val r = Random(seed * 10_000 + hour)
        val day = sin((hour % 24 - 6) / 24.0 * 2 * PI)          // добовий цикл
        val week = if ((hour / 24) % 7 >= 5) 0.85 else 1.0       // вихідні
        val zones = Zone.entries.associateWith { z ->
            val k = when (z) {
                Zone.LIGHTING -> 1 - 0.8 * max(day, 0.0)            // світло вночі
                Zone.COOLING -> 1 + 0.5 * day                        // охолодження вдень
                Zone.ADMIN -> (0.4 + 0.8 * max(day, 0.0)) * week
                else -> 1 + 0.15 * day
            }
            (z.baseKw * k * (1 + r.nextDouble(-0.08, 0.08))).coerceAtLeast(0.0)
        }
        val gen = (32 + 12 * sin(hour / 9.0) + r.nextDouble(-4.0, 4.0)).coerceAtLeast(0.0)
        return HourPoint(hour, zones.values.sum(), gen, zones)
    }

    fun range(from: Int, count: Int) = (from until from + count).map { point(it) }
}

/** Часовий інтервал відображення. */
enum class Interval(val title: String, val hours: Int) { DAY("24 год", 24), WEEK("7 днів", 168), MONTH("30 днів", 720) }

/** Агреговані показники для набору точок. */
data class Stats(val avg: Double, val peak: Double, val min: Double, val total: Double, val peakLabel: String)

fun List<HourPoint>.stats(): Stats {
    if (isEmpty()) return Stats(0.0, 0.0, 0.0, 0.0, "—")
    val p = maxBy { it.consumptionKwh }
    return Stats(sumOf { it.consumptionKwh } / size, p.consumptionKwh, minOf { it.consumptionKwh }, sumOf { it.consumptionKwh }, p.label)
}

/** Групування погодинних даних (для тижня/місяця — по днях), щоб графік лишався читабельним. */
fun List<HourPoint>.aggregate(interval: Interval): List<Pair<String, Double>> = when (interval) {
    Interval.DAY -> map { "%02d".format(it.hour % 24) to it.consumptionKwh }
    else -> chunked(24).mapIndexed { i, day -> (if (interval == Interval.WEEK) HourPoint.DAYS[(day.first().hour / 24) % 7] else "${i + 1}") to day.sumOf { it.consumptionKwh } }
}
