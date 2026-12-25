package ua.kpi.rgr.data.repo

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import ua.kpi.rgr.data.local.AlarmEntity
import ua.kpi.rgr.data.local.AppDatabase
import ua.kpi.rgr.data.local.PostEntity
import ua.kpi.rgr.data.local.ReadingEntity
import ua.kpi.rgr.data.remote.AppError
import ua.kpi.rgr.data.remote.PrkApi
import ua.kpi.rgr.data.remote.dto.ReadingDto
import ua.kpi.rgr.data.remote.withRetry
import ua.kpi.rgr.domain.Alarm
import ua.kpi.rgr.domain.Clock
import ua.kpi.rgr.domain.DoseReading
import ua.kpi.rgr.domain.GeoPos
import ua.kpi.rgr.domain.Post
import ua.kpi.rgr.domain.PostType
import ua.kpi.rgr.domain.RadiationAnalyzer
import ua.kpi.rgr.domain.ReadingSource
import ua.kpi.rgr.domain.Time

/** Стан останньої синхронізації — показується в шапці застосунку. */
data class SyncStatus(val lastSuccess: Long? = null, val lastAttempt: Long? = null, val error: AppError? = null, val running: Boolean = false)

data class SyncResult(val newReadings: Int, val newAlarms: List<Alarm>)

/**
 * Репозиторій моніторингу за принципом offline-first: інтерфейс завжди читає Room
 * (єдине джерело правди, Flow оновлюється автоматично), а [sync] дозавантажує з сервера
 * лише нові виміри і фіксує тривоги. Без мережі застосунок працює на збережених даних.
 */
class MonitoringRepository(private val db: AppDatabase, private val api: PrkApi, private val clock: Clock) {
    private val mutex = Mutex()
    private val _status = MutableStateFlow(SyncStatus())
    val status: StateFlow<SyncStatus> = _status.asStateFlow()

    val posts: Flow<List<Post>> = db.posts().observeAll().map { l -> l.map { it.toDomain() } }
    val latest: Flow<List<DoseReading>> = db.readings().observeLatest().map { l -> l.map { it.toDomain() } }
    val alarms: Flow<List<Alarm>> = db.alarms().observeAll().map { l -> l.map { it.toDomain() } }
    val unacknowledged: Flow<Int> = db.alarms().observeUnacknowledged()

    fun history(postId: String, hours: Int): Flow<List<DoseReading>> =
        db.readings().observeForPost(postId, clock.now() - hours * Time.HOUR).map { l -> l.map { it.toDomain() } }

    fun since(hours: Int): Flow<List<DoseReading>> =
        db.readings().observeSince(clock.now() - hours * Time.HOUR).map { l -> l.map { it.toDomain() } }

    /**
     * Синхронізація: 1) довідник постів, якщо порожній; 2) нові виміри з моменту останнього;
     * 3) пошук підвищення рівня в кожному пості → запис тривоги; 4) дозавантаження ручних вимірів.
     * Mutex не дає двом синхронізаціям виконуватися одночасно.
     */
    suspend fun sync(initialHours: Int = 48): Result<SyncResult> = mutex.withLock {
        val now = clock.now()
        _status.value = _status.value.copy(running = true, lastAttempt = now)
        val result = runCatching {
            if (db.posts().count() == 0) {
                val posts = withRetry { api.posts() }.getOrThrow().mapNotNull { d ->
                    if (d.id == null || d.name == null || d.type == null || d.lat == null || d.lon == null) null
                    else PostEntity(d.id, d.name, runCatching { PostType.valueOf(d.type) }.getOrDefault(PostType.PERIMETER).name, d.xKm ?: 0.0, d.yKm ?: 0.0, d.lat, d.lon)
                }
                db.posts().upsert(posts)
            }
            val since = db.readings().lastAutoTime() ?: (now - initialHours * Time.HOUR)
            val page = withRetry { api.readings(since) }.getOrThrow()
            val valid = page.readings.orEmpty().filter { it.postId != null && it.timeMillis != null && it.doseRate != null && it.doseRate in 0.0..100.0 }
                .sortedBy { it.timeMillis }
            val alarms = detectAlarms(valid)
            val inserted = db.readings().insertAll(valid.map { ReadingEntity(postId = it.postId!!, timeMillis = it.timeMillis!!, doseRate = it.doseRate!!) }).count { it != -1L }
            val newAlarms = alarms.mapNotNull { a -> db.alarms().insert(a).takeIf { it > 0 }?.let { a.copy(id = it).toDomain() } }
            uploadPending()
            SyncResult(inserted, newAlarms)
        }
        _status.value = result.fold(
            { _status.value.copy(running = false, lastSuccess = now, error = null) },
            { _status.value.copy(running = false, error = AppError.from(it)) })
        result
    }

    /** Тривога — коли новий вимір підняв пост на вищий рівень порівняно з попереднім виміром. */
    private suspend fun detectAlarms(fresh: List<ReadingDto>): List<AlarmEntity> {
        val out = mutableListOf<AlarmEntity>()
        fresh.groupBy { it.postId!! }.forEach { (postId, list) ->
            var prev = db.readings().latestFor(postId)?.doseRate
            list.forEach { r ->
                RadiationAnalyzer.escalation(prev, r.doseRate!!)?.let { lvl -> out += AlarmEntity(postId = postId, timeMillis = r.timeMillis!!, level = lvl.name, doseRate = r.doseRate) }
                prev = r.doseRate
            }
        }
        return out
    }

    /** Ручний вимір: спочатку зберігається локально (не втрачається без мережі), потім передається на сервер. */
    suspend fun addManual(postId: String, dose: Double, note: String): Boolean {
        val previous = db.readings().latestFor(postId)?.doseRate
        val id = db.readings().insert(ReadingEntity(postId = postId, timeMillis = clock.now(), doseRate = dose, source = ReadingSource.MANUAL.name, note = note, synced = false))
        RadiationAnalyzer.escalation(previous, dose)?.let {
            db.alarms().insert(AlarmEntity(postId = postId, timeMillis = clock.now(), level = it.name, doseRate = dose))
        }
        return runCatching { upload(id, postId, dose, note) }.isSuccess
    }

    private suspend fun upload(id: Long, postId: String, dose: Double, note: String) {
        api.upload(ReadingDto(postId, clock.now(), dose, ReadingSource.MANUAL.name, note))
        db.readings().markSynced(id)
    }

    private suspend fun uploadPending() = db.readings().unsynced().forEach { r -> runCatching { upload(r.id, r.postId, r.doseRate, r.note) } }

    suspend fun acknowledge(id: Long) = db.alarms().acknowledge(id)
    suspend fun acknowledgeAll() = db.alarms().acknowledgeAll()
    suspend fun importReadings(list: List<DoseReading>) = db.readings().insertAll(list.map { ReadingEntity.of(it) }).count { it != -1L }
    suspend fun readingsSince(hours: Int) = db.readings().since(clock.now() - hours * Time.HOUR).map { it.toDomain() }

    /** Допоміжне: позиції й останні значення для інтерполяції поля на мапі. */
    fun field(posts: List<Post>, latest: List<DoseReading>): List<Pair<GeoPos, Double>> =
        latest.mapNotNull { r -> posts.firstOrNull { it.id == r.postId }?.let { it.pos to r.doseRate } }
}
