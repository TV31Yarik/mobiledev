package ua.kpi.rgr.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

/** База даних застосунку (SQLite через Room). Схема версії 1 експортується в app/schemas. */
@Database(
    entities = [PostEntity::class, ReadingEntity::class, AlarmEntity::class, AttachmentEntity::class, WeatherEntity::class],
    version = 1,
    exportSchema = true
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun posts(): PostDao
    abstract fun readings(): ReadingDao
    abstract fun alarms(): AlarmDao
    abstract fun attachments(): AttachmentDao
    abstract fun weather(): WeatherDao

    companion object {
        fun create(context: Context) = Room.databaseBuilder(context, AppDatabase::class.java, "npp_monitor.db").build()
        /** База в пам'яті — для тестів. */
        fun inMemory(context: Context) = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java).allowMainThreadQueries().build()
    }
}
