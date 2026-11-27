package ua.kpi.practical_1.data

import kotlin.random.Random
import ua.kpi.core.data.WindTurbineModel

/** Один «знімок» показників ВЕС. */
data class WindReading(
    val windSpeed: Double,   // швидкість вітру, м/с
    val turbinePowerKw: Double, // потужність однієї турбіни, кВт
    val stationPowerMw: Double, // сумарна потужність станції, МВт
    val activeTurbines: Int     // кількість турбін у роботі
)

/**
 * Симулятор даних ВЕС: генерує випадкову швидкість вітру
 * і розраховує на її основі потужність станції.
 */
object WindSimulator {
    const val TURBINES_TOTAL = 20

    /** Випадкова швидкість вітру 0..20 м/с з точністю до 0,1. */
    fun randomWindSpeed(): Double = (Random.nextDouble(0.0, 20.0) * 10).toInt() / 10.0

    /** Новий знімок показників станції. */
    fun nextReading(): WindReading {
        val speed = randomWindSpeed()
        val turbinePower = WindTurbineModel.powerKw(speed)
        // Частина турбін може бути на обслуговуванні
        val active = if (turbinePower > 0) Random.nextInt(TURBINES_TOTAL - 3, TURBINES_TOTAL + 1) else 0
        return WindReading(
            windSpeed = speed,
            turbinePowerKw = turbinePower,
            stationPowerMw = turbinePower * active / 1000.0,
            activeTurbines = active
        )
    }
}
