package ua.kpi.practical_9.data

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import ua.kpi.practical_9.data.source.LocalTaskDataSource
import ua.kpi.practical_9.data.source.RemoteTaskDataSource

/** Звідки отримано дані. */
enum class Source(val title: String) { CACHE("локальний кеш"), NETWORK("сервер") }

/** Навантаження на одну турбіну (результат агрегації). */
data class TurbineLoad(val turbine: String, val openTasks: Int, val openHours: Double, val highPriority: Int)

/** Агреговані показники журналу ТО. */
data class TaskStats(
    val total: Int,
    val open: Int,
    val inProgress: Int,
    val done: Int,
    val openHours: Double,
    val completionPercent: Double,
    val byTurbine: List<TurbineLoad>
)

/**
 * Базовий репозиторій: одне локальне джерело, методи вставки та отримання.
 */
class BasicTaskRepository(private val local: LocalTaskDataSource) {
    val tasks: Flow<List<Task>> = local.tasks
    suspend fun add(task: Task) { local.upsert(task) }
}

/**
 * Репозиторій offline-first, що агрегує два джерела:
 * - читання завжди йде з локального джерела (швидко, працює без мережі);
 * - refresh() звертається до сервера лише коли кеш застарів (TTL) або force;
 * - запис іде спочатку на сервер (джерело істини), потім у локальний кеш;
 * - помилки повертаються як Result, щоб ViewModel показала їх користувачу;
 * - бізнес-логіка: пошук і агрегація статистики по турбінах.
 * Mutex запобігає одночасним оновленням кешу з кількох корутин.
 */
class TaskRepository(
    private val local: LocalTaskDataSource,
    private val remote: RemoteTaskDataSource,
    private val clock: () -> Long = System::currentTimeMillis
) {
    companion object { const val CACHE_TTL_MS = 5 * 60 * 1000L }

    private val mutex = Mutex()

    val tasks: Flow<List<Task>> = local.tasks

    fun search(query: String): Flow<List<Task>> = local.tasks.map { list ->
        val q = query.trim().lowercase()
        if (q.isEmpty()) list else list.filter { q in it.title.lowercase() || q in it.turbine.lowercase() }
    }

    /** Агрегація: підсумки за статусами і навантаження на турбіни (лише незавершені завдання). */
    val stats: Flow<TaskStats> = local.tasks.map { list ->
        val notDone = list.filter { it.status != TaskStatus.DONE }
        TaskStats(
            total = list.size,
            open = list.count { it.status == TaskStatus.OPEN },
            inProgress = list.count { it.status == TaskStatus.IN_PROGRESS },
            done = list.count { it.status == TaskStatus.DONE },
            openHours = notDone.sumOf { it.hours },
            completionPercent = if (list.isEmpty()) 0.0 else list.count { it.status == TaskStatus.DONE } * 100.0 / list.size,
            byTurbine = notDone.groupBy { it.turbine }.map { (turbine, ts) ->
                TurbineLoad(turbine, ts.size, ts.sumOf { it.hours }, ts.count { it.priority == 1 })
            }.sortedByDescending { it.openHours }
        )
    }

    /** Оновлення кешу з сервера (з урахуванням TTL). */
    suspend fun refresh(force: Boolean = false): Result<Source> = mutex.withLock {
        val now = clock()
        if (!force && local.tasks.value.isNotEmpty() && now - local.lastSync < CACHE_TTL_MS) {
            return Result.success(Source.CACHE)
        }
        runCatching {
            local.replaceAll(remote.fetchAll(), now)
            Source.NETWORK
        }
    }

    suspend fun add(task: Task): Result<Task> = runCatching { remote.create(task).also { local.upsert(it) } }
    suspend fun update(task: Task): Result<Task> = runCatching { remote.update(task).also { local.upsert(it) } }
    suspend fun delete(task: Task): Result<Unit> = runCatching { remote.delete(task.id); local.delete(task.id) }
}
