package ua.kpi.practical_7.domain

import kotlin.math.PI
import kotlin.math.pow
import ua.kpi.core.data.WindTurbineModel

/**
 * Бізнес-логіка (рівень Model): розрахунки, які не залежать ні від UI, ні від ViewModel.
 */
object WindCalculations {
    private const val AIR_DENSITY = 1.225

    /** Розбір числа з поля вводу (кома або крапка). */
    fun parse(text: String): Double? = text.trim().replace(',', '.').toDoubleOrNull()

    /** Перевірка швидкості вітру: текст помилки або null. */
    fun validateSpeed(text: String): String? {
        val v = parse(text) ?: return "Введіть число"
        return if (v < 0 || v > 60) "Швидкість має бути в межах 0–60 м/с" else null
    }

    fun validateDiameter(text: String): String? {
        val d = parse(text) ?: return "Введіть число"
        return if (d < 10 || d > 250) "Діаметр має бути в межах 10–250 м" else null
    }

    /** Теоретична потужність вітрового потоку P = 0,5·ρ·A·v³·Cp, кВт. */
    fun powerKw(speed: Double, diameter: Double, cp: Double = 0.4): Double =
        0.5 * AIR_DENSITY * (PI * diameter.pow(2) / 4) * speed.pow(3) * cp / 1000

    /** Потужність за робочою характеристикою турбіни (з урахуванням cut-in/cut-out). */
    fun turbinePowerKw(speed: Double): Double = WindTurbineModel.powerKw(speed)

    fun status(speed: Double): String = WindTurbineModel.status(speed)
}
