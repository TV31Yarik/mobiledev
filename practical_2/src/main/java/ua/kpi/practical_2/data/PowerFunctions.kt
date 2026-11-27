package ua.kpi.practical_2.data

import kotlin.math.PI
import kotlin.math.pow

/*
 * Прості функції розрахунку для базового та середнього рівнів.
 * Формула потужності вітрового потоку, яку «знімає» турбіна:
 *     P = 0,5 · ρ · A · v³ · Cp,
 * де ρ — густина повітря (кг/м³), A — площа, яку обмітає ротор (м²),
 *     v — швидкість вітру (м/с), Cp — коефіцієнт використання енергії вітру.
 */

const val AIR_DENSITY = 1.225       // кг/м³ при 15 °C на рівні моря
const val DEFAULT_ROTOR_DIAMETER = 90.0 // м
const val DEFAULT_CP = 0.40

/** Площа, яку обмітає ротор діаметром [diameter], м². */
fun sweptArea(diameter: Double): Double = PI * diameter.pow(2) / 4.0

/**
 * Базовий рівень: один параметр — швидкість вітру (рядок із поля вводу).
 * Діаметр ротора й Cp — типові значення. Результат у кВт.
 */
fun calculatePowerBasic(windSpeed: String): Double {
    val v = windSpeed.replace(',', '.').toDoubleOrNull() ?: 0.0
    return 0.5 * AIR_DENSITY * sweptArea(DEFAULT_ROTOR_DIAMETER) * v.pow(3) * DEFAULT_CP / 1000.0
}

/**
 * Середній рівень: декілька параметрів — швидкість вітру, діаметр ротора, Cp.
 * Результат у кВт.
 */
fun calculatePowerMedium(windSpeed: String, rotorDiameter: String, cp: String): Double {
    val v = windSpeed.replace(',', '.').toDoubleOrNull() ?: 0.0
    val d = rotorDiameter.replace(',', '.').toDoubleOrNull() ?: 0.0
    val c = cp.replace(',', '.').toDoubleOrNull() ?: 0.0
    return 0.5 * AIR_DENSITY * sweptArea(d) * v.pow(3) * c / 1000.0
}
