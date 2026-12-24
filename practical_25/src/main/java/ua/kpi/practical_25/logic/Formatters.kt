package ua.kpi.practical_25.logic

import java.util.Locale

/** Допоміжні функції: розбір введення, перетворення одиниць, форматування (покриті unit-тестами). */
object Formatters {
    /** Розбір числа з комою або крапкою; порожній рядок і сміття → null. */
    fun parseDecimal(text: String): Double? {
        val t = text.trim().replace(',', '.').replace(" ", "")
        if (t.isEmpty() || t.count { it == '.' } > 1) return null
        return t.toDoubleOrNull()?.takeIf { it.isFinite() }
    }

    fun microToMilli(microSv: Double) = microSv / 1000.0
    fun milliToMicro(milliSv: Double) = milliSv * 1000.0
    /** 1 мкЗв/год ≈ 100 мкР/год для гамма-випромінювання. */
    fun sievertToRoentgen(microSvPerHour: Double) = microSvPerHour * 100.0
    fun roentgenToSievert(microRPerHour: Double) = microRPerHour / 100.0

    /** Дозу показуємо в зручних одиницях: < 1000 мкЗв — у мкЗв, інакше — у мЗв. */
    fun formatDose(microSv: Double): String =
        if (microSv < 1000) "%.2f мкЗв".format(Locale.US, microSv) else "%.2f мЗв".format(Locale.US, microToMilli(microSv))

    /** Тривалість у годинах → «2 год 30 хв»; більше доби — «3 доби 4 год». */
    fun formatHours(hours: Double): String {
        if (hours.isInfinite() || hours > 24 * 365 * 10) return "необмежено"
        val totalMin = Math.round(hours * 60)
        val d = totalMin / (24 * 60); val h = (totalMin % (24 * 60)) / 60; val m = totalMin % 60
        return when {
            d > 0 -> "$d ${if (d == 1L) "доба" else if (d in 2..4) "доби" else "діб"} $h год"
            h > 0 -> "$h год $m хв"
            else -> "$m хв"
        }
    }
}
