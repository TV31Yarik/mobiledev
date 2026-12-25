package ua.kpi.rgr.domain

import kotlin.math.abs
import kotlin.math.asin
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.pow
import kotlin.math.sin
import kotlin.math.sqrt

/** Аналіз рядів вимірів: статистика, тенденція, накопичена доза, перевірка введення. */
object RadiationAnalyzer {
    enum class Trend(val title: String, val arrow: String) { RISING("Зростає", "↑"), FALLING("Знижується", "↓"), STABLE("Стабільно", "→") }

    data class Stats(val count: Int, val average: Double, val min: Double, val max: Double) {
        val maxLevel get() = RadiationLevel.of(max)
    }

    fun stats(values: List<Double>): Stats? =
        if (values.isEmpty()) null else Stats(values.size, values.average(), values.min(), values.max())

    /** Порівняння середнього останньої третини ряду з першою; зміна менше [tolerance] — стабільно. */
    fun trend(values: List<Double>, tolerance: Double = 0.05): Trend {
        if (values.size < 3) return Trend.STABLE
        val n = values.size / 3
        val first = values.take(n).average(); val last = values.takeLast(n).average()
        if (first <= 0) return Trend.STABLE
        val ch = (last - first) / first
        return if (ch > tolerance) Trend.RISING else if (ch < -tolerance) Trend.FALLING else Trend.STABLE
    }

    /** Накопичена доза (мкЗв) — інтеграл потужності дози за часом методом трапецій. */
    fun accumulatedDose(readings: List<DoseReading>): Double {
        val s = readings.sortedBy { it.timeMillis }
        var dose = 0.0
        for (i in 1 until s.size) dose += (s[i].doseRate + s[i - 1].doseRate) / 2 * (s[i].timeMillis - s[i - 1].timeMillis) / Time.HOUR.toDouble()
        return dose
    }

    /** Новий рівень поста, якщо він вищий за попередній (момент для тривоги), інакше null. */
    fun escalation(previous: Double?, current: Double): RadiationLevel? {
        val now = RadiationLevel.of(current)
        val was = previous?.let { RadiationLevel.of(it) } ?: RadiationLevel.NORMAL
        return if (now.ordinal > was.ordinal) now else null
    }

    sealed interface Validation {
        data class Ok(val value: Double) : Validation
        data class Error(val message: String) : Validation
    }

    fun validateDose(text: String): Validation {
        val t = text.trim().replace(',', '.')
        if (t.isEmpty()) return Validation.Error("Введіть значення")
        val v = t.toDoubleOrNull()?.takeIf { it.isFinite() } ?: return Validation.Error("Некоректне число")
        if (v < 0) return Validation.Error("Значення не може бути від'ємним")
        if (v > RadiationNorms.SENSOR_MAX) return Validation.Error("Поза діапазоном дозиметра (0–100 мкЗв/год)")
        return Validation.Ok(v)
    }

    fun format(v: Double) = "%.3f".format(java.util.Locale.US, v)
}

/**
 * Короткостроковий прогноз потужності дози методом подвійного експоненційного згладжування (Холта)
 * із затуханням тренду: рівень L і тренд T оновлюються для кожної точки, прогноз на h кроків —
 * L + (φ + φ² + … + φʰ)·T. Затухання φ < 1 не дає прогнозу безмежно зростати після короткого сплеску.
 */
object Forecaster {
    data class Result(val points: List<Double>, val level: Double, val trendPerStep: Double) {
        /** Через скільки кроків прогноз уперше досягне [threshold], або null. */
        fun stepsTo(threshold: Double): Int? = points.indexOfFirst { it >= threshold }.takeIf { it >= 0 }?.plus(1)
    }

    fun holt(values: List<Double>, steps: Int, alpha: Double = 0.5, beta: Double = 0.3, phi: Double = 0.85): Result? {
        if (values.size < 2 || steps <= 0) return null
        require(alpha in 0.0..1.0 && beta in 0.0..1.0 && phi in 0.0..1.0) { "Коефіцієнти мають бути в межах 0..1" }
        var level = values[0]
        var trend = values[1] - values[0]
        for (i in 1 until values.size) {
            val prev = level
            level = alpha * values[i] + (1 - alpha) * (level + phi * trend)
            trend = beta * (level - prev) + (1 - beta) * phi * trend
        }
        var damp = 0.0
        return Result(List(steps) { h -> damp += Math.pow(phi, (h + 1).toDouble()); maxOf(0.0, level + damp * trend) }, level, trend)
    }
}

/** Геометрія: відстані, азимути, інтерполяція поля потужності дози. */
object GeoMath {
    private const val R = 6371.0

    /** Відстань за формулою гаверсинусів, км. */
    fun distanceKm(a: GeoPos, b: GeoPos): Double {
        val dLat = Math.toRadians(b.lat - a.lat); val dLon = Math.toRadians(b.lon - a.lon)
        val h = sin(dLat / 2).pow(2) + cos(Math.toRadians(a.lat)) * cos(Math.toRadians(b.lat)) * sin(dLon / 2).pow(2)
        return 2 * R * asin(sqrt(h))
    }

    /** Початковий азимут з точки a на точку b, градуси від півночі за годинниковою стрілкою (0..360). */
    fun bearingDeg(a: GeoPos, b: GeoPos): Double {
        val phi1 = Math.toRadians(a.lat); val phi2 = Math.toRadians(b.lat); val dLon = Math.toRadians(b.lon - a.lon)
        val y = sin(dLon) * cos(phi2); val x = cos(phi1) * sin(phi2) - sin(phi1) * cos(phi2) * cos(dLon)
        return (Math.toDegrees(atan2(y, x)) + 360) % 360
    }

    /** Найменша різниця між двома напрямками, 0..180°. */
    fun angleDiff(a: Double, b: Double): Double { val d = abs(a - b) % 360; return if (d > 180) 360 - d else d }

    fun compass(deg: Double): String = listOf("Пн", "ПнСх", "Сх", "ПдСх", "Пд", "ПдЗх", "Зх", "ПнЗх")[(((deg + 22.5) % 360) / 45).toInt()]

    data class Nearest(val post: Post, val distanceKm: Double)

    fun nearest(user: GeoPos, posts: List<Post>): Nearest? = posts.map { Nearest(it, distanceKm(user, it.pos)) }.minByOrNull { it.distanceKm }

    /**
     * Оцінка потужності дози в довільній точці методом зворотних зважених відстаней (IDW):
     * v = Σ(vᵢ / dᵢᵖ) / Σ(1 / dᵢᵖ). Якщо точка збігається з постом (d < 10 м) — значення поста.
     */
    fun idw(at: GeoPos, values: List<Pair<GeoPos, Double>>, power: Double = 2.0): Double? {
        if (values.isEmpty()) return null
        var num = 0.0; var den = 0.0
        for ((p, v) in values) {
            val d = distanceKm(at, p)
            if (d < 0.01) return v
            val w = 1 / d.pow(power); num += w * v; den += w
        }
        return num / den
    }
}

/**
 * Метеорологічний вплив на радіаційну обстановку:
 *  — вітер переносить можливий викид за вітром (напрямок «куди» = «звідки» + 180°);
 *    пости в секторі ±[halfSectorDeg] від цього напрямку — у зоні можливого переносу;
 *  — опади вимивають дочірні продукти радону з повітря, що короткочасно підвищує гамма-фон.
 */
object Meteo {
    fun downwindDeg(w: Weather) = (w.windFromDeg + 180) % 360

    fun downwindPosts(w: Weather, posts: List<Post>, halfSectorDeg: Double = 30.0): List<Post> {
        if (w.windSpeedMs < 0.5) return emptyList()      // штиль — переносу немає
        val to = downwindDeg(w)
        return posts.filter { p -> p.distanceKm > 0.6 && GeoMath.angleDiff(GeoMath.bearingDeg(Station.CENTER, p.pos), to) <= halfSectorDeg }
    }

    fun washoutRisk(w: Weather) = w.precipitationMm >= 0.5
}
