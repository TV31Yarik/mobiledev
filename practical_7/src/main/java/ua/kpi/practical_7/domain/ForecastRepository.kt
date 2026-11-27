package ua.kpi.practical_7.domain

import kotlinx.coroutines.delay

/** Прогноз виробітку на одну годину. */
data class HourForecast(val hour: Int, val windSpeed: Double, val powerMw: Double)

/** Результат прогнозу на період. */
data class Forecast(val hours: List<HourForecast>, val energyMwh: Double, val peakMw: Double)

/**
 * Джерело даних прогнозу (імітація метеосервісу). Асинхронне: suspend + delay.
 * Інтерфейс дозволяє підмінити реалізацію (наприклад, на мережеву) без змін у ViewModel.
 */
interface ForecastRepository {
    suspend fun loadForecast(baseSpeed: Double, hours: Int, turbines: Int): Forecast
}

class FakeForecastRepository(
    /** Імітація збою мережі для демонстрації стану помилки. */
    var networkAvailable: Boolean = true
) : ForecastRepository {

    override suspend fun loadForecast(baseSpeed: Double, hours: Int, turbines: Int): Forecast {
        delay(1500) // «запит до сервера»
        if (!networkAvailable) throw IllegalStateException("Метеосервіс недоступний. Перевірте з'єднання")
        if (hours > 72) throw IllegalArgumentException("Прогноз доступний максимум на 72 години")
        val list = (0 until hours).map { h ->
            // Добові коливання вітру: синусоїда навколо базової швидкості
            val speed = (baseSpeed + 2.5 * kotlin.math.sin(h / 24.0 * 2 * kotlin.math.PI)).coerceAtLeast(0.0)
            HourForecast(h, speed, WindCalculations.turbinePowerKw(speed) * turbines / 1000)
        }
        return Forecast(list, list.sumOf { it.powerMw }, list.maxOf { it.powerMw })
    }
}
