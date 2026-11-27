package ua.kpi.practical_10.data

import com.google.gson.Gson
import java.io.File
import java.io.IOException
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import retrofit2.HttpException
import ua.kpi.network.api.OpenMeteoApi
import ua.kpi.network.api.WindStationApi

/** Джерело прогнозу погоди (реалізація — Open-Meteo через Retrofit). */
interface WeatherSource { suspend fun forecast(lat: Double, lon: Double): WindForecast }

/** Джерело списку станцій (реалізація — API диспетчерської). */
interface StationsSource { suspend fun stations(): List<Station> }

/** Офлайн-сховище останніх успішних даних. */
interface OfflineStore {
    fun save(data: List<StationForecast>, time: Long)
    fun load(): Pair<List<StationForecast>, Long>?
}

class OpenMeteoSource(private val api: OpenMeteoApi) : WeatherSource {
    // Retrofit виконує GET-запит, Gson розбирає JSON у OpenMeteoResponse, далі — перевірка даних
    override suspend fun forecast(lat: Double, lon: Double) = api.forecast(lat, lon).toForecast()
}

class StationApiSource(private val api: WindStationApi) : StationsSource {
    override suspend fun stations() = api.stations().mapNotNull { it.toStation() }
}

/** Офлайн-кеш у JSON-файлі (Gson). */
class FileOfflineStore(private val file: File) : OfflineStore {
    private val gson = Gson()
    private data class Snapshot(val time: Long, val data: List<StationForecast>)
    override fun save(data: List<StationForecast>, time: Long) { runCatching { file.writeText(gson.toJson(Snapshot(time, data))) } }
    override fun load(): Pair<List<StationForecast>, Long>? = runCatching {
        val s = gson.fromJson(file.readText(), Snapshot::class.java)
        s.data to s.time
    }.getOrNull()
}

class MemoryOfflineStore : OfflineStore {
    private var value: Pair<List<StationForecast>, Long>? = null
    override fun save(data: List<StationForecast>, time: Long) { value = data to time }
    override fun load() = value
}

/** Результат із позначкою, звідки взято дані. */
data class Loaded<T>(val data: T, val fromCache: Boolean, val time: Long, val attempts: Int = 1)

/**
 * Репозиторій ПЗ10: поєднує два REST-джерела (станції + прогноз) і кеш.
 * - forecast(): один endpoint (базовий рівень, ДЗ);
 * - stationForecasts(): кілька endpoint-ів, кеш у пам'яті з TTL (середній рівень);
 * - stationForecastsResilient(): паралельні запити, повтори з експоненційною
 *   затримкою, офлайн-кеш у файлі (просунутий рівень).
 */
class WindRepository(
    private val stations: StationsSource,
    private val weather: WeatherSource,
    private val offline: OfflineStore,
    private val clock: () -> Long = System::currentTimeMillis,
    private val retryBaseDelayMs: Long = 1000
) {
    companion object { const val MEMORY_TTL_MS = 10 * 60 * 1000L }

    private var memoryCache: Loaded<List<StationForecast>>? = null

    suspend fun forecast(lat: Double, lon: Double): WindForecast = weather.forecast(lat, lon)

    /** Середній рівень: дані з кешу в пам'яті, якщо вони свіжі; інакше — запити до двох API. */
    suspend fun stationForecasts(force: Boolean): Loaded<List<StationForecast>> {
        val cached = memoryCache
        if (!force && cached != null && clock() - cached.time < MEMORY_TTL_MS) return cached.copy(fromCache = true)
        val list = stations.stations().map { s -> StationForecast(s, weather.forecast(s.lat, s.lon)) }
        return Loaded(list, false, clock()).also { memoryCache = it }
    }

    /** Просунутий рівень: паралельно (async/awaitAll), з повторами, з офлайн-резервом. */
    suspend fun stationForecastsResilient(): Loaded<List<StationForecast>> {
        var attempts = 0
        return try {
            val list = retry(onAttempt = { attempts = it }) {
                val st = stations.stations()
                coroutineScope { st.map { s -> async { StationForecast(s, weather.forecast(s.lat, s.lon)) } }.awaitAll() }
            }
            val now = clock()
            offline.save(list, now)
            Loaded(list, false, now, attempts)
        } catch (e: Exception) {
            // Мережа недоступна — повертаємо останні збережені дані, якщо вони є
            val saved = offline.load() ?: throw e
            Loaded(saved.first, true, saved.second, attempts)
        }
    }

    /** Повтор тимчасових помилок (мережа, 5xx, 429) з експоненційною затримкою 1 с, 2 с, 4 с. */
    private suspend fun <T> retry(times: Int = 3, onAttempt: (Int) -> Unit, block: suspend () -> T): T {
        var last: Exception? = null
        repeat(times) { i ->
            onAttempt(i + 1)
            try { return block() } catch (e: Exception) {
                last = e
                if (!isTransient(e) || i == times - 1) throw e
                delay(retryBaseDelayMs shl i)
            }
        }
        throw last ?: IllegalStateException()
    }

    private fun isTransient(e: Exception) = e is IOException || (e is HttpException && (e.code() >= 500 || e.code() == 429))
}

