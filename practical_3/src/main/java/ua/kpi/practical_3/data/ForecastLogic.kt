package ua.kpi.practical_3.data

import ua.kpi.core.data.WindTurbineModel

/** Результат прогнозу для домашнього завдання. */
data class Forecast(
    val windSpeed: Double,
    val powerMw: Double,
    val energyMwh: Double,
    val status: String
)

/**
 * Бізнес-логіка домашнього завдання, винесена з UI.
 * Перевіряє введені дані та розраховує прогноз виробітку ВЕС.
 *
 * @return прогноз або null, якщо дані некоректні
 */
fun makeForecast(windSpeedText: String, turbinesText: String, hoursText: String): Forecast? {
    val speed = windSpeedText.trim().replace(',', '.').toDoubleOrNull() ?: return null
    val turbines = turbinesText.trim().toIntOrNull() ?: return null
    val hours = hoursText.trim().replace(',', '.').toDoubleOrNull() ?: return null
    if (speed < 0 || turbines <= 0 || hours <= 0) return null

    val powerMw = WindTurbineModel.powerKw(speed) * turbines / 1000.0
    return Forecast(speed, powerMw, powerMw * hours, WindTurbineModel.status(speed))
}

/** Збільшує/зменшує ціле значення в текстовому полі на [delta], не нижче 1. */
fun stepValue(text: String, delta: Int): String =
    ((text.trim().toIntOrNull() ?: 0) + delta).coerceAtLeast(1).toString()
