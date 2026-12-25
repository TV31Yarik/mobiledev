package ua.kpi.rgr.data.repo

import ua.kpi.rgr.data.local.WeatherDao
import ua.kpi.rgr.data.local.WeatherEntity
import ua.kpi.rgr.data.remote.OpenMeteoApi
import ua.kpi.rgr.domain.Clock
import ua.kpi.rgr.domain.Station
import ua.kpi.rgr.domain.Time
import ua.kpi.rgr.domain.Weather
import kotlin.math.abs

/** Джерело погоди (інтерфейс — щоб у тестах і на скриншотах підставити фіксовані дані). */
fun interface WeatherSource { suspend fun current(force: Boolean): Result<Weather> }

/**
 * Погода з Open-Meteo з кешем у Room: якщо кеш молодший за [ttlMs], мережевий запит
 * не надсилається; при помилці мережі повертається кеш (з позначкою fromCache).
 */
class WeatherRepository(private val api: OpenMeteoApi, private val dao: WeatherDao, private val clock: Clock, private val ttlMs: Long = 30 * Time.MINUTE) : WeatherSource {
    override suspend fun current(force: Boolean): Result<Weather> {
        val now = clock.now()
        val cached = dao.get()
        if (!force && cached != null && now - cached.fetchedAt < ttlMs) return Result.success(cached.toDomain(true))
        return runCatching {
            val h = api.forecast(Station.CENTER.lat, Station.CENTER.lon).hourly ?: error("Немає погодинних даних")
            val times = h.time.orEmpty()
            require(times.isNotEmpty()) { "Порожня відповідь" }
            val i = times.indices.minBy { abs(times[it] * 1000 - now) }     // найближча до поточної година
            val w = Weather(times[i] * 1000, h.temperature?.getOrNull(i) ?: 0.0, h.windSpeed?.getOrNull(i) ?: 0.0,
                h.windDirection?.getOrNull(i) ?: 0.0, h.precipitation?.getOrNull(i) ?: 0.0, now)
            dao.put(WeatherEntity.of(w)); w
        }.recoverCatching { e -> cached?.toDomain(true) ?: throw e }
    }
}
