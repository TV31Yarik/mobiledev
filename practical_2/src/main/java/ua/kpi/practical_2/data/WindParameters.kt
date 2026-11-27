package ua.kpi.practical_2.data

/**
 * Вхідні параметри розрахунку ВЕС (просунутий рівень і ДЗ).
 * Окремий data-клас дозволяє легко додавати нові параметри,
 * не змінюючи сигнатури функцій розрахунку.
 */
data class WindParameters(
    val windSpeed: Double,        // м/с
    val rotorDiameter: Double,    // м
    val powerCoefficient: Double, // Cp, 0..0,593
    val airDensity: Double = AIR_DENSITY, // кг/м³
    val turbineCount: Int = 1,    // шт.
    val hours: Double = 24.0      // тривалість роботи, год
)

/** Результати розрахунку. */
data class WindResult(
    val sweptAreaM2: Double,
    val turbinePowerKw: Double,
    val stationPowerMw: Double,
    val energyMwh: Double,
    val households: Int
)
