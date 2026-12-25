package ua.kpi.rgr.data.local

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import ua.kpi.rgr.domain.Alarm
import ua.kpi.rgr.domain.Attachment
import ua.kpi.rgr.domain.AttachmentType
import ua.kpi.rgr.domain.DoseReading
import ua.kpi.rgr.domain.GeoPos
import ua.kpi.rgr.domain.Post
import ua.kpi.rgr.domain.PostType
import ua.kpi.rgr.domain.RadiationLevel
import ua.kpi.rgr.domain.ReadingSource
import ua.kpi.rgr.domain.Weather

/** Таблиця постів ПРК (довідник, синхронізується з сервера). */
@Entity(tableName = "posts")
data class PostEntity(
    @PrimaryKey val id: String,
    val name: String,
    val type: String,
    val xKm: Double,
    val yKm: Double,
    val lat: Double,
    val lon: Double
) {
    fun toDomain() = Post(id, name, PostType.valueOf(type), xKm, yKm, GeoPos(lat, lon))
    companion object { fun of(p: Post) = PostEntity(p.id, p.name, p.type.name, p.xKm, p.yKm, p.pos.lat, p.pos.lon) }
}

/**
 * Виміри. Унікальний індекс (postId, timeMillis) не дає задублювати вимір при повторній
 * синхронізації; зовнішній ключ на posts з CASCADE видаляє виміри разом із постом.
 */
@Entity(
    tableName = "readings",
    foreignKeys = [ForeignKey(entity = PostEntity::class, parentColumns = ["id"], childColumns = ["postId"], onDelete = ForeignKey.CASCADE)],
    indices = [Index(value = ["postId", "timeMillis"], unique = true)]
)
data class ReadingEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val postId: String,
    val timeMillis: Long,
    val doseRate: Double,
    val source: String = ReadingSource.AUTO.name,
    val note: String = "",
    val synced: Boolean = true
) {
    fun toDomain() = DoseReading(postId, timeMillis, doseRate, ReadingSource.valueOf(source), note, synced)
    companion object { fun of(r: DoseReading) = ReadingEntity(postId = r.postId, timeMillis = r.timeMillis, doseRate = r.doseRate, source = r.source.name, note = r.note, synced = r.synced) }
}

@Entity(
    tableName = "alarms",
    foreignKeys = [ForeignKey(entity = PostEntity::class, parentColumns = ["id"], childColumns = ["postId"], onDelete = ForeignKey.CASCADE)],
    indices = [Index("postId"), Index(value = ["postId", "timeMillis", "level"], unique = true)]
)
data class AlarmEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val postId: String,
    val timeMillis: Long,
    val level: String,
    val doseRate: Double,
    val acknowledged: Boolean = false
) {
    fun toDomain() = Alarm(id, postId, timeMillis, RadiationLevel.valueOf(level), doseRate, acknowledged)
}

@Entity(
    tableName = "attachments",
    foreignKeys = [ForeignKey(entity = PostEntity::class, parentColumns = ["id"], childColumns = ["postId"], onDelete = ForeignKey.CASCADE)],
    indices = [Index("postId")]
)
data class AttachmentEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val postId: String,
    val title: String,
    val fileName: String,
    val type: String,
    val addedAt: Long,
    val sizeBytes: Long
) {
    fun toDomain() = Attachment(id, postId, title, fileName, AttachmentType.valueOf(type), addedAt, sizeBytes)
}

/** Кеш останньої відповіді Open-Meteo (один рядок). */
@Entity(tableName = "weather_cache")
data class WeatherEntity(
    @PrimaryKey val id: Int = 0,
    val timeMillis: Long,
    val temperatureC: Double,
    val windSpeedMs: Double,
    val windFromDeg: Double,
    val precipitationMm: Double,
    val fetchedAt: Long
) {
    fun toDomain(fromCache: Boolean) = Weather(timeMillis, temperatureC, windSpeedMs, windFromDeg, precipitationMm, fetchedAt, fromCache)
    companion object { fun of(w: Weather) = WeatherEntity(0, w.timeMillis, w.temperatureC, w.windSpeedMs, w.windFromDeg, w.precipitationMm, w.fetchedAt) }
}
