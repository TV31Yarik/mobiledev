package ua.kpi.practical_8.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

/**
 * База даних Room: три таблиці (показання, турбіни, вимірювання).
 * Єдиний екземпляр на застосунок (singleton) — відкриття БД є дорогою операцією.
 */
@Database(
    entities = [WindReading::class, Turbine::class, Measurement::class],
    version = 1,
    exportSchema = false
)
abstract class WindDatabase : RoomDatabase() {
    abstract fun readingDao(): ReadingDao
    abstract fun stationDao(): StationDao

    companion object {
        @Volatile
        private var instance: WindDatabase? = null

        fun get(context: Context): WindDatabase = instance ?: synchronized(this) {
            instance ?: Room.databaseBuilder(context.applicationContext, WindDatabase::class.java, "wind_station.db")
                .build()
                .also { instance = it }
        }
    }
}
