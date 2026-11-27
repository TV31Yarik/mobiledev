package ua.kpi.practical_13.data

import kotlin.math.sin
import kotlin.random.Random
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import ua.kpi.core.data.WindTurbineModel

/** Показання датчика вітру. */
data class SensorReading(val sensor: String, val tick: Int, val windSpeed: Double) {
    /** Фізично можливе значення (датчик іноді видає «сміття»). */
    val isValid: Boolean get() = windSpeed in 0.0..60.0
}

/** Точка після трансформації: швидкість + розрахована потужність турбіни. */
data class PowerPoint(val tick: Int, val windSpeed: Double, val powerKw: Double)

/** Збій датчика (обрив зв'язку). */
class SensorException(message: String) : Exception(message)

/**
 * Джерела потоків даних ВЕС. Усі функції повертають «холодні» Flow:
 * код усередині flow { } починає виконуватися лише тоді, коли потік збирають (collect),
 * і для кожного збирача — окремо.
 */
object WindStreams {

    /**
     * Анемометр: нове значення кожні [intervalMs] мс.
     * @param glitchEvery кожне N-те значення некоректне (для перевірки filter)
     * @param failAt на якому кроці імітувати обрив зв'язку (null — без збоїв)
     */
    fun anemometer(
        name: String = "Анемометр А",
        intervalMs: Long = 1000,
        base: Double = 9.0,
        glitchEvery: Int = 0,
        failAt: Int? = null,
        seed: Int = 1
    ): Flow<SensorReading> = flow {
        val random = Random(seed)
        var tick = 0
        while (true) {
            delay(intervalMs)
            tick++
            if (failAt != null && tick == failAt) throw SensorException("$name: втрачено зв'язок на кроці $tick")
            val speed = if (glitchEvery > 0 && tick % glitchEvery == 0) 99.9
            else (base + 3 * sin(tick / 6.0) + random.nextDouble(-1.2, 1.2)).coerceAtLeast(0.0)
            emit(SensorReading(name, tick, speed))
        }
    }

    /** Прогнозна модель: оновлює прогноз швидкості вітру рідше, ніж датчик. */
    fun forecastModel(intervalMs: Long = 2500, base: Double = 9.5): Flow<Double> = flow {
        var step = 0
        while (true) {
            emit(base + 2.5 * sin(step / 4.0))
            step++
            delay(intervalMs)
        }
    }

    /** Трансформація: показання → точка потужності (використовується в map). */
    fun toPower(r: SensorReading) = PowerPoint(r.tick, r.windSpeed, WindTurbineModel.powerKw(r.windSpeed))
}
