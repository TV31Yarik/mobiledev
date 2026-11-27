package ua.kpi.practical_8

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map
import ua.kpi.core.data.WindTurbineModel
import ua.kpi.practical_8.data.local.Turbine
import ua.kpi.practical_8.data.local.TurbineStats
import ua.kpi.practical_8.data.local.TurbineWithMeasurements
import ua.kpi.practical_8.data.local.WindReading
import ua.kpi.practical_8.data.remote.RemoteStationApi
import ua.kpi.practical_8.data.repository.DataSource
import ua.kpi.practical_8.data.repository.ReadingRepository
import ua.kpi.practical_8.data.repository.StationRepository

/*
 * Репозиторії-заглушки для тестів: та сама поведінка, що й у Room-реалізацій,
 * але дані в пам'яті (Room потребує Android-середовища з SQLite).
 */

class FakeReadingRepository : ReadingRepository {
    private val data = MutableStateFlow(
        listOf(4.2 to "ранок, штиль", 9.8 to "денний пік", 13.5 to "номінальний режим", 7.1 to "вечір").mapIndexed { i, (v, note) ->
            WindReading(id = i + 1L, windSpeed = v, powerKw = WindTurbineModel.powerKw(v), note = note, timestamp = 1_764_230_400_000L + i * 3_600_000L)
        }.reversed()
    )
    override fun observeAll(): Flow<List<WindReading>> = data
    override suspend fun add(reading: WindReading) { data.value = listOf(reading.copy(id = data.value.size + 1L)) + data.value }
    override suspend fun update(reading: WindReading) { data.value = data.value.map { if (it.id == reading.id) reading else it } }
    override suspend fun delete(reading: WindReading) { data.value = data.value.filter { it.id != reading.id } }
}

class FakeStationRepository : StationRepository {
    // Ті самі дані, що генерує «сервер», — для правдоподібних знімків
    private val snapshot = RemoteStationApi.generateSnapshot(1_764_230_400_000L)
    private val turbines = MutableStateFlow(snapshot.turbines)

    override fun searchTurbines(query: String) = turbines.map { l -> l.filter { query in it.name || query in it.sector } }
    override fun observeWithMeasurements() = turbines.map { l ->
        l.map { t -> TurbineWithMeasurements(t, snapshot.measurements.filter { it.turbineId == t.id }) }
    }
    override fun observeStats(sector: String) = turbines.map { l ->
        l.filter { sector.isEmpty() || it.sector == sector }.map { t ->
            val ms = snapshot.measurements.filter { it.turbineId == t.id }
            val energyKwh = ms.sumOf { it.powerKw * it.hours }
            TurbineStats(t.id, t.name, t.sector, t.ratedPowerKw, ms.size, ms.map { it.windSpeed }.average(),
                energyKwh / 1000, energyKwh * 100 / (t.ratedPowerKw * ms.sumOf { it.hours }))
        }
    }
    override fun observeSectors() = turbines.map { l -> l.map { it.sector }.distinct().sorted() }
    override suspend fun addTurbine(turbine: Turbine) { turbines.value = turbines.value + turbine }
    override suspend fun updateTurbine(turbine: Turbine) { turbines.value = turbines.value.map { if (it.id == turbine.id) turbine else it } }
    override suspend fun deleteTurbine(turbine: Turbine) { turbines.value = turbines.value.filter { it.id != turbine.id } }
    override suspend fun refresh(force: Boolean) = Result.success(DataSource.REMOTE)
}
