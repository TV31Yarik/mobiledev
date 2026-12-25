package ua.kpi.rgr.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Upsert
import kotlinx.coroutines.flow.Flow

@Dao
interface PostDao {
    @Query("SELECT * FROM posts ORDER BY id")
    fun observeAll(): Flow<List<PostEntity>>

    @Query("SELECT COUNT(*) FROM posts")
    suspend fun count(): Int

    @Upsert
    suspend fun upsert(posts: List<PostEntity>)
}

@Dao
interface ReadingDao {
    /** Останній вимір кожного поста (підзапит з MAX за часом). */
    @Query("""
        SELECT r.* FROM readings r
        INNER JOIN (SELECT postId, MAX(timeMillis) AS t FROM readings GROUP BY postId) m
        ON r.postId = m.postId AND r.timeMillis = m.t
        ORDER BY r.postId
    """)
    fun observeLatest(): Flow<List<ReadingEntity>>

    @Query("SELECT * FROM readings WHERE postId = :postId AND timeMillis > :from ORDER BY timeMillis")
    fun observeForPost(postId: String, from: Long): Flow<List<ReadingEntity>>

    @Query("SELECT * FROM readings WHERE timeMillis > :from ORDER BY timeMillis")
    fun observeSince(from: Long): Flow<List<ReadingEntity>>

    @Query("SELECT * FROM readings WHERE timeMillis > :from ORDER BY timeMillis")
    suspend fun since(from: Long): List<ReadingEntity>

    @Query("SELECT * FROM readings WHERE postId = :postId ORDER BY timeMillis DESC LIMIT 1")
    suspend fun latestFor(postId: String): ReadingEntity?

    @Query("SELECT MAX(timeMillis) FROM readings WHERE source = 'AUTO'")
    suspend fun lastAutoTime(): Long?

    @Query("SELECT * FROM readings WHERE synced = 0")
    suspend fun unsynced(): List<ReadingEntity>

    /** IGNORE + унікальний індекс: вимір, що вже є в базі, повторно не додається. */
    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertAll(items: List<ReadingEntity>): List<Long>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(item: ReadingEntity): Long

    @Query("UPDATE readings SET synced = 1 WHERE id = :id")
    suspend fun markSynced(id: Long)

    @Query("DELETE FROM readings WHERE timeMillis < :before")
    suspend fun deleteOlderThan(before: Long): Int
}

@Dao
interface AlarmDao {
    @Query("SELECT * FROM alarms ORDER BY timeMillis DESC")
    fun observeAll(): Flow<List<AlarmEntity>>

    @Query("SELECT COUNT(*) FROM alarms WHERE acknowledged = 0")
    fun observeUnacknowledged(): Flow<Int>

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insert(a: AlarmEntity): Long

    @Query("UPDATE alarms SET acknowledged = 1 WHERE id = :id")
    suspend fun acknowledge(id: Long)

    @Query("UPDATE alarms SET acknowledged = 1")
    suspend fun acknowledgeAll()
}

@Dao
interface AttachmentDao {
    @Query("SELECT * FROM attachments WHERE postId = :postId ORDER BY addedAt DESC")
    fun observeForPost(postId: String): Flow<List<AttachmentEntity>>

    @Query("SELECT * FROM attachments ORDER BY addedAt DESC")
    fun observeAll(): Flow<List<AttachmentEntity>>

    @Insert
    suspend fun insert(a: AttachmentEntity): Long

    @Query("DELETE FROM attachments WHERE id = :id")
    suspend fun delete(id: Long)

    @Query("SELECT * FROM attachments WHERE id = :id")
    suspend fun byId(id: Long): AttachmentEntity?
}

@Dao
interface WeatherDao {
    @Query("SELECT * FROM weather_cache WHERE id = 0")
    suspend fun get(): WeatherEntity?

    @Upsert
    suspend fun put(w: WeatherEntity)
}
