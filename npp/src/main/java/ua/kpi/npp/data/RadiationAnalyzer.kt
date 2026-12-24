package ua.kpi.npp.data

import kotlin.math.abs

/**
 * Бізнес-логіка аналізу радіаційного фону. Чисті функції без Android-залежностей,
 * тому їх покривають unit-тести (ПЗ25) і використовують усі модулі ПР6.
 */
object RadiationAnalyzer {

    enum class Trend(val title: String, val arrow: String) { RISING("Зростає", "↑"), FALLING("Знижується", "↓"), STABLE("Стабільно", "→") }

    data class Stats(val count: Int, val average: Double, val min: Double, val max: Double, val maxLevel: RadiationLevel)

    /** Статистика вибірки; для порожнього списку — null. */
    fun stats(values: List<Double>): Stats? {
        if (values.isEmpty()) return null
        val mx = values.max()
        return Stats(values.size, values.average(), values.min(), mx, RadiationLevel.of(mx))
    }

    /**
     * Тенденція: порівнюємо середнє останньої третини ряду з середнім першої третини.
     * Зміна менше ніж на [tolerance] (частка) вважається стабільною.
     */
    fun trend(values: List<Double>, tolerance: Double = 0.05): Trend {
        if (values.size < 3) return Trend.STABLE
        val n = values.size / 3
        val first = values.take(n).average()
        val last = values.takeLast(n).average()
        if (first == 0.0) return if (last > 0) Trend.RISING else Trend.STABLE
        val change = (last - first) / first
        return when {
            change > tolerance -> Trend.RISING
            change < -tolerance -> Trend.FALLING
            else -> Trend.STABLE
        }
    }

    /** Ковзне середнє з вікном [window] (перші значення усереднюються за наявною кількістю точок). */
    fun movingAverage(values: List<Double>, window: Int): List<Double> {
        require(window > 0) { "Вікно має бути додатним" }
        var sum = 0.0
        return values.mapIndexed { i, v ->
            sum += v
            if (i >= window) sum -= values[i - window]
            sum / minOf(i + 1, window)
        }
    }

    /**
     * Індекси «сплесків» — значень, що перевищують ковзне середнє попередніх [window] точок
     * більше ніж у [factor] разів.
     */
    fun spikes(values: List<Double>, window: Int = 6, factor: Double = 1.5): List<Int> =
        values.indices.filter { i ->
            if (i < window) false else values.subList(i - window, i).average().let { avg -> avg > 0 && values[i] > avg * factor }
        }

    /**
     * Накопичена доза, мкЗв: інтеграл потужності дози за часом методом трапецій.
     * Виміри сортуються за часом; час — у мілісекундах.
     */
    fun accumulatedDose(readings: List<DoseReading>): Double {
        val sorted = readings.sortedBy { it.timeMillis }
        var dose = 0.0
        for (i in 1 until sorted.size) {
            val hours = (sorted[i].timeMillis - sorted[i - 1].timeMillis) / NppTime.HOUR.toDouble()
            dose += (sorted[i].doseRate + sorted[i - 1].doseRate) / 2 * hours
        }
        return dose
    }

    /** Переведення мкЗв/год у мкР/год (для гамма-випромінювання 1 мкЗв ≈ 100 мкР). */
    fun toMicroRoentgen(microSievert: Double) = microSievert * 100

    /** Час (год), за який при поточній потужності дози буде набрано [limitMicroSv] мкЗв. */
    fun hoursToLimit(doseRate: Double, limitMicroSv: Double): Double? =
        if (doseRate <= 0) null else limitMicroSv / doseRate

    sealed interface Validation {
        data class Ok(val value: Double) : Validation
        data class Error(val message: String) : Validation
    }

    /** Перевірка введеного користувачем значення потужності дози (кома або крапка як роздільник). */
    fun validateDose(text: String): Validation {
        val t = text.trim().replace(',', '.')
        if (t.isEmpty()) return Validation.Error("Введіть значення")
        val v = t.toDoubleOrNull() ?: return Validation.Error("Некоректне число")
        if (v.isNaN() || v.isInfinite()) return Validation.Error("Некоректне число")
        if (v < 0) return Validation.Error("Значення не може бути від'ємним")
        if (v > RadiationNorms.SENSOR_MAX) return Validation.Error("Поза діапазоном дозиметра (0–${RadiationNorms.SENSOR_MAX.toInt()})")
        return Validation.Ok(v)
    }

    /** Чи відрізняються два значення суттєво (для анімації «зміни стану»). */
    fun changedSignificantly(old: Double, new: Double, eps: Double = 0.005) = abs(old - new) > eps

    /** Форматування потужності дози: «0.152 мкЗв/год». */
    fun format(doseRate: Double) = "%.3f мкЗв/год".format(java.util.Locale.US, doseRate)
}
