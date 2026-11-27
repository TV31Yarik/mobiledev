package ua.kpi.practical_10.data

import ua.kpi.core.data.WindTurbineModel
import ua.kpi.network.api.OpenMeteoResponse
import ua.kpi.network.api.StationDto

/** Одна година прогнозу. */
data class HourPoint(val time: String, val windSpeed: Double, val direction: Double?, val temperature: Double?) {
    /** «2026-11-27T14:00» → «27.11 14:00» */
    val label: String get() = runCatching { "${time.substring(8, 10)}.${time.substring(5, 7)} ${time.substring(11, 16)}" }.getOrDefault(time)
}

/** Прогноз для точки після перевірки даних. */
data class WindForecast(val latitude: Double, val longitude: Double, val timezone: String, val hours: List<HourPoint>, val rejectedPoints: Int)

/** Станція з API диспетчерської (вкладені об'єкти location і turbines). */
data class Station(
    val id: Int, val name: String, val region: String,
    val lat: Double, val lon: Double,
    val turbineCount: Int, val ratedPowerKw: Double, val hubHeight: Double, val model: String
) {
    val installedMw: Double get() = turbineCount * ratedPowerKw / 1000
}

/** Станція + прогноз + обчислені показники (бізнес-логіка на основі отриманих даних). */
data class StationForecast(val station: Station, val forecast: WindForecast) {
    private val next24: List<HourPoint> get() = forecast.hours.take(24)

    /** Потужність станції для години, МВт: робоча характеристика турбіни, масштабована до її номіналу. */
    fun stationPowerMw(h: HourPoint) =
        WindTurbineModel.powerKw(h.windSpeed) / WindTurbineModel.RATED_POWER_KW * station.ratedPowerKw * station.turbineCount / 1000

    val hourlyPowerMw: List<Double> get() = next24.map { stationPowerMw(it) }
    val energy24hMwh: Double get() = hourlyPowerMw.sum()
    val peakMw: Double get() = hourlyPowerMw.maxOrNull() ?: 0.0
    val avgWind: Double get() = next24.map { it.windSpeed }.average().takeIf { !it.isNaN() } ?: 0.0
    /** Коефіцієнт використання встановленої потужності за добу, %. */
    val capacityFactor: Double get() = if (station.installedMw == 0.0) 0.0 else energy24hMwh / (station.installedMw * 24) * 100
    val currentWind: Double get() = forecast.hours.firstOrNull()?.windSpeed ?: 0.0
}

/** Помилка некоректних даних від сервера. */
class InvalidDataException(message: String) : Exception(message)

/**
 * Перевірка і перетворення відповіді Open-Meteo: масиви мають бути присутні й однакової
 * довжини, швидкість вітру — у фізично можливих межах 0–75 м/с; некоректні точки відкидаються.
 */
fun OpenMeteoResponse.toForecast(): WindForecast {
    val h = hourly ?: throw InvalidDataException("У відповіді відсутній блок hourly")
    val times = h.time ?: throw InvalidDataException("У відповіді відсутній масив time")
    val speeds = h.windSpeed80m ?: throw InvalidDataException("У відповіді відсутній масив wind_speed_80m")
    if (times.size != speeds.size) throw InvalidDataException("Розміри масивів time і wind_speed_80m не збігаються")
    var rejected = 0
    val points = times.indices.mapNotNull { i ->
        val v = speeds[i]
        if (v == null || v < 0 || v > 75) { rejected++; null }
        else HourPoint(times[i], v, h.windDirection80m?.getOrNull(i), h.temperature2m?.getOrNull(i))
    }
    if (points.isEmpty()) throw InvalidDataException("Немає коректних значень прогнозу")
    return WindForecast(latitude ?: 0.0, longitude ?: 0.0, timezone ?: "UTC", points, rejected)
}

/** Перетворення DTO станції з перевіркою обов'язкових полів. */
fun StationDto.toStation(): Station? {
    val loc = location ?: return null
    val ts = turbines.orEmpty()
    val stationName = name // локальна копія: поле DTO з іншого модуля не підлягає smart cast
    if (stationName.isNullOrBlank() || ts.isEmpty()) return null
    return Station(id, stationName, region ?: "—", loc.lat, loc.lon, ts.size, ts.first().ratedPowerKw, ts.first().hubHeightM, ts.first().model ?: "—")
}

/** Напрямок вітру словами (румби). */
fun directionName(deg: Double?): String {
    if (deg == null) return "—"
    val names = listOf("Пн", "ПнСх", "Сх", "ПдСх", "Пд", "ПдЗх", "Зх", "ПнЗх")
    return names[(((deg % 360) + 22.5) / 45).toInt() % 8]
}
