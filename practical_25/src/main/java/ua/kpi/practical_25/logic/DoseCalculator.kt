package ua.kpi.practical_25.logic

import kotlin.math.pow

/** Матеріал захисту і його шар половинного ослаблення для гамма-випромінювання Cs-137 (наближено), см. */
enum class Shield(val title: String, val hvlCm: Double) { NONE("Без захисту", Double.POSITIVE_INFINITY), LEAD("Свинець", 0.65), STEEL("Сталь", 1.6), CONCRETE("Бетон", 4.8) }

/**
 * Бізнес-логіка дозиметричного калькулятора для персоналу АЕС:
 *  — доза за час роботи в зоні;
 *  — допустимий час до досягнення ліміту;
 *  — захист відстанню (закон обернених квадратів) і екраном (шари половинного ослаблення).
 * Ліміт за замовчуванням — 20 мЗв/рік для персоналу категорії А, тобто ≈ 80 мкЗв за робочий день (250 днів).
 */
object DoseCalculator {
    const val ANNUAL_LIMIT_MICRO_SV = 20_000.0
    const val DAILY_LIMIT_MICRO_SV = ANNUAL_LIMIT_MICRO_SV / 250

    data class Input(
        val doseRate: Double,          // мкЗв/год на відстані distanceFrom
        val hours: Double,             // тривалість роботи
        val distanceFrom: Double = 1.0,// м, де виміряно
        val distanceTo: Double = 1.0,  // м, де працює людина
        val shield: Shield = Shield.NONE,
        val thicknessCm: Double = 0.0,
        val limitMicroSv: Double = DAILY_LIMIT_MICRO_SV
    )

    data class Result(val effectiveRate: Double, val dose: Double, val allowedHours: Double, val limitShare: Double, val exceeds: Boolean)

    sealed interface Outcome {
        data class Ok(val result: Result) : Outcome
        data class Invalid(val message: String) : Outcome
    }

    /** Ослаблення відстанню: P2 = P1 · (r1 / r2)². */
    fun byDistance(rate: Double, from: Double, to: Double): Double {
        require(from > 0 && to > 0) { "Відстань має бути додатною" }
        return rate * (from / to).pow(2)
    }

    /** Ослаблення екраном: P = P0 · 0.5^(d / HVL). */
    fun byShield(rate: Double, shield: Shield, thicknessCm: Double): Double {
        require(thicknessCm >= 0) { "Товщина не може бути від'ємною" }
        if (shield == Shield.NONE || thicknessCm == 0.0) return rate
        return rate * 0.5.pow(thicknessCm / shield.hvlCm)
    }

    fun calculate(i: Input): Outcome {
        if (!i.doseRate.isFinite() || i.doseRate < 0) return Outcome.Invalid("Потужність дози має бути невід'ємною")
        if (i.doseRate > 10_000) return Outcome.Invalid("Потужність дози поза діапазоном приладу")
        if (!i.hours.isFinite() || i.hours < 0) return Outcome.Invalid("Час роботи має бути невід'ємним")
        if (i.hours > 24) return Outcome.Invalid("Тривалість зміни не може перевищувати 24 год")
        if (i.distanceFrom <= 0 || i.distanceTo <= 0) return Outcome.Invalid("Відстань має бути більшою за 0")
        if (i.thicknessCm < 0) return Outcome.Invalid("Товщина екрана не може бути від'ємною")
        if (i.limitMicroSv <= 0) return Outcome.Invalid("Ліміт має бути додатним")
        val rate = byShield(byDistance(i.doseRate, i.distanceFrom, i.distanceTo), i.shield, i.thicknessCm)
        val dose = rate * i.hours
        val allowed = if (rate == 0.0) Double.POSITIVE_INFINITY else i.limitMicroSv / rate
        return Outcome.Ok(Result(rate, dose, allowed, dose / i.limitMicroSv, dose > i.limitMicroSv))
    }
}
