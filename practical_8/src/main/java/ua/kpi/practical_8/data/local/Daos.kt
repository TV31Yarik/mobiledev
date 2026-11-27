package ua.kpi.practical_8.data.local

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

/**
 * DAO показань вітру. Методи запису — suspend (виконуються у фоні),
 * читання повертає Flow: Room сам надсилає новий список після кожної зміни таблиці.
 */
@Dao
interface ReadingDao {
    @Insert
    suspend fun insert(reading: WindReading): Long

    @Update
    suspend fun update(reading: WindReading)

    @Delete
    suspend fun delete(reading: WindReading)

    @Query("SELECT * FROM wind_readings ORDER BY timestamp DESC")
    fun observeAll(): Flow<List<WindReading>>
}

/** DAO турбін і вимірювань (абстрактний клас — для методів-транзакцій з тілом). */
@Dao
abstract class StationDao {
    @Insert
    abstract suspend fun insertTurbine(turbine: Turbine): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    abstract suspend fun insertTurbines(turbines: List<Turbine>)

    @Insert
    abstract suspend fun insertMeasurements(measurements: List<Measurement>)

    @Update
    abstract suspend fun updateTurbine(turbine: Turbine)

    @Delete
    abstract suspend fun deleteTurbine(turbine: Turbine)

    @Query("DELETE FROM turbines")
    abstract suspend fun deleteAllTurbines()

    /** Пошук за назвою або сектором. */
    @Query("SELECT * FROM turbines WHERE name LIKE '%' || :query || '%' OR sector LIKE '%' || :query || '%' ORDER BY name")
    abstract fun search(query: String): Flow<List<Turbine>>

    @Query("SELECT COUNT(*) FROM turbines")
    abstract suspend fun count(): Int

    @Query("SELECT MAX(updatedAt) FROM turbines")
    abstract suspend fun lastUpdate(): Long?

    @Query("SELECT DISTINCT sector FROM turbines ORDER BY sector")
    abstract fun observeSectors(): Flow<List<String>>

    /** Турбіни з вимірюваннями: @Transaction гарантує узгоджене читання двох таблиць. */
    @Transaction
    @Query("SELECT * FROM turbines ORDER BY name")
    abstract fun observeWithMeasurements(): Flow<List<TurbineWithMeasurements>>

    /**
     * Агрегація в SQL: LEFT JOIN турбін і вимірювань, обчислювані поля.
     * Фільтр за сектором (порожній рядок — усі сектори).
     */
    @Query(
        """
        SELECT t.id AS turbineId, t.name AS name, t.sector AS sector, t.ratedPowerKw AS ratedPowerKw,
               COUNT(m.id) AS measurementCount,
               COALESCE(AVG(m.windSpeed), 0) AS avgWindSpeed,
               COALESCE(SUM(m.powerKw * m.hours), 0) / 1000.0 AS energyMwh,
               CASE WHEN SUM(m.hours) > 0
                    THEN SUM(m.powerKw * m.hours) * 100.0 / (t.ratedPowerKw * SUM(m.hours))
                    ELSE 0 END AS capacityFactor
        FROM turbines t
        LEFT JOIN measurements m ON m.turbineId = t.id
        WHERE (:sector = '' OR t.sector = :sector)
        GROUP BY t.id
        ORDER BY t.name
        """
    )
    abstract fun observeStats(sector: String): Flow<List<TurbineStats>>

    /** Повна заміна даних після синхронізації з сервером — атомарно, в одній транзакції. */
    @Transaction
    open suspend fun replaceAll(turbines: List<Turbine>, measurements: List<Measurement>) {
        deleteAllTurbines()
        insertTurbines(turbines)
        insertMeasurements(measurements)
    }
}
