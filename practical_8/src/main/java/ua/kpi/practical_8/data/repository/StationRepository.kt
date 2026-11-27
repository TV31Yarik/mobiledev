package ua.kpi.practical_8.data.repository

import kotlinx.coroutines.flow.Flow
import ua.kpi.practical_8.data.local.StationDao
import ua.kpi.practical_8.data.local.Turbine
import ua.kpi.practical_8.data.local.TurbineStats
import ua.kpi.practical_8.data.local.TurbineWithMeasurements
import ua.kpi.practical_8.data.remote.RemoteStationApi

/** Звідки отримано дані під час оновлення. */
enum class DataSource(val title: String) { CACHE("локальний кеш"), REMOTE("сервер диспетчерської") }

/** Репозиторій станції: об'єднує локальне (Room) і віддалене (API) джерела. */
interface StationRepository {
    fun searchTurbines(query: String): Flow<List<Turbine>>
    fun observeWithMeasurements(): Flow<List<TurbineWithMeasurements>>
    fun observeStats(sector: String): Flow<List<TurbineStats>>
    fun observeSectors(): Flow<List<String>>
    suspend fun addTurbine(turbine: Turbine)
    suspend fun updateTurbine(turbine: Turbine)
    suspend fun deleteTurbine(turbine: Turbine)

    /**
     * Оновлення даних. Повертає використане джерело або помилку.
     * @param force ігнорувати кеш і завжди звертатися до сервера
     */
    suspend fun refresh(force: Boolean = false): Result<DataSource>
}

/**
 * Стратегія offline-first:
 * 1) UI завжди читає дані з Room (Flow), тож екран миттєво показує кеш;
 * 2) refresh() звертається до сервера, лише якщо кеш порожній, застарів (TTL) або force;
 * 3) свіжі дані атомарно записуються в Room — і Flow сам оновлює UI;
 * 4) якщо сервер недоступний — повертається помилка, а UI продовжує показувати кеш з Room.
 */
class OfflineFirstStationRepository(
    private val dao: StationDao,
    private val api: RemoteStationApi,
    private val clock: () -> Long = System::currentTimeMillis
) : StationRepository {

    companion object {
        const val CACHE_TTL_MS = 15 * 60 * 1000L // кеш вважається свіжим 15 хвилин
    }

    override fun searchTurbines(query: String) = dao.search(query.trim())
    override fun observeWithMeasurements() = dao.observeWithMeasurements()
    override fun observeStats(sector: String) = dao.observeStats(sector)
    override fun observeSectors() = dao.observeSectors()

    override suspend fun addTurbine(turbine: Turbine) { dao.insertTurbine(turbine.copy(updatedAt = clock())) }
    override suspend fun updateTurbine(turbine: Turbine) = dao.updateTurbine(turbine.copy(updatedAt = clock()))
    override suspend fun deleteTurbine(turbine: Turbine) = dao.deleteTurbine(turbine)

    override suspend fun refresh(force: Boolean): Result<DataSource> {
        val now = clock()
        val count = dao.count()
        val fresh = (dao.lastUpdate() ?: 0L) > now - CACHE_TTL_MS
        if (!force && count > 0 && fresh) return Result.success(DataSource.CACHE)
        return try {
            val snapshot = api.fetchStation(now)
            dao.replaceAll(snapshot.turbines, snapshot.measurements)
            Result.success(DataSource.REMOTE)
        } catch (e: Exception) {
            // Помилку повертаємо завжди; дані з кешу (якщо є) і далі показуються через Flow
            Result.failure(e)
        }
    }
}
