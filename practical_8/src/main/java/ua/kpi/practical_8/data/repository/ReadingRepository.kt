package ua.kpi.practical_8.data.repository

import kotlinx.coroutines.flow.Flow
import ua.kpi.practical_8.data.local.ReadingDao
import ua.kpi.practical_8.data.local.WindReading

/**
 * Репозиторій показань: єдина точка доступу до даних для ViewModel.
 * ViewModel не знає, звідки дані (Room, мережа чи тестова заглушка).
 */
interface ReadingRepository {
    fun observeAll(): Flow<List<WindReading>>
    suspend fun add(reading: WindReading)
    suspend fun update(reading: WindReading)
    suspend fun delete(reading: WindReading)
}

/** Реалізація на Room. */
class RoomReadingRepository(private val dao: ReadingDao) : ReadingRepository {
    override fun observeAll() = dao.observeAll()
    override suspend fun add(reading: WindReading) { dao.insert(reading) }
    override suspend fun update(reading: WindReading) = dao.update(reading)
    override suspend fun delete(reading: WindReading) = dao.delete(reading)
}
