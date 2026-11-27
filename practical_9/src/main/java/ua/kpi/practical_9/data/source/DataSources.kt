package ua.kpi.practical_9.data.source

import com.google.gson.Gson
import java.io.File
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext
import ua.kpi.network.api.WindStationApi
import ua.kpi.practical_9.data.Task
import ua.kpi.practical_9.data.toDomain
import ua.kpi.practical_9.data.toDto

/*
 * Data Source — найнижчий рівень доступу до даних. Кожне джерело знає лише,
 * ЯК читати/писати дані (файл, мережа), але не містить бізнес-логіки.
 */

/** Локальне джерело: спостережуваний список + методи запису. */
interface LocalTaskDataSource {
    val tasks: StateFlow<List<Task>>
    val lastSync: Long
    suspend fun upsert(task: Task): Task
    suspend fun delete(id: Long)
    suspend fun replaceAll(list: List<Task>, syncTime: Long)
}

/** Віддалене джерело (REST API). */
interface RemoteTaskDataSource {
    suspend fun fetchAll(): List<Task>
    suspend fun create(task: Task): Task
    suspend fun update(task: Task): Task
    suspend fun delete(id: Long)
}

/**
 * Локальне сховище у JSON-файлі (Gson). Дані переживають перезапуск застосунку;
 * зміни миттєво публікуються через StateFlow, тож UI оновлюється реактивно.
 */
class JsonFileTaskDataSource(private val file: File) : LocalTaskDataSource {
    private val gson = Gson()
    private data class Stored(val lastSync: Long, val tasks: List<Task>)

    private val initial: Stored = runCatching {
        gson.fromJson(file.readText(), Stored::class.java)
    }.getOrNull() ?: Stored(0, emptyList())

    private val _tasks = MutableStateFlow(initial.tasks)
    override val tasks: StateFlow<List<Task>> = _tasks.asStateFlow()
    override var lastSync: Long = initial.lastSync
        private set

    private var nextLocalId = -1L // тимчасові id для записів, ще не відправлених на сервер

    override suspend fun upsert(task: Task): Task {
        val saved = if (task.id == 0L) task.copy(id = nextLocalId--) else task
        _tasks.value = _tasks.value.filter { it.id != saved.id } + saved
        persist()
        return saved
    }

    override suspend fun delete(id: Long) { _tasks.value = _tasks.value.filter { it.id != id }; persist() }

    override suspend fun replaceAll(list: List<Task>, syncTime: Long) {
        _tasks.value = list
        lastSync = syncTime
        persist()
    }

    private suspend fun persist() = withContext(Dispatchers.IO) {
        runCatching { file.writeText(gson.toJson(Stored(lastSync, _tasks.value))) }
    }
}

/** Локальне джерело в пам'яті (для тестів і знімків екранів). */
class InMemoryTaskDataSource(initial: List<Task> = emptyList(), override var lastSync: Long = 0) : LocalTaskDataSource {
    private val _tasks = MutableStateFlow(initial)
    override val tasks: StateFlow<List<Task>> = _tasks.asStateFlow()
    private var nextId = (initial.maxOfOrNull { it.id } ?: 0) + 100
    override suspend fun upsert(task: Task): Task {
        val saved = if (task.id == 0L) task.copy(id = nextId++) else task
        _tasks.value = _tasks.value.filter { it.id != saved.id } + saved
        return saved
    }
    override suspend fun delete(id: Long) { _tasks.value = _tasks.value.filter { it.id != id } }
    override suspend fun replaceAll(list: List<Task>, syncTime: Long) { _tasks.value = list; lastSync = syncTime }
}

/** Віддалене джерело на Retrofit: HTTP-запити до API диспетчерської, JSON → DTO → доменна модель. */
class RetrofitTaskDataSource(private val api: WindStationApi) : RemoteTaskDataSource {
    override suspend fun fetchAll() = api.tasks().map { it.toDomain() }
    override suspend fun create(task: Task) = api.createTask(task.copy(id = 0).toDto()).toDomain()
    override suspend fun update(task: Task) = api.updateTask(task.id, task.toDto()).toDomain()
    override suspend fun delete(id: Long) {
        val response = api.deleteTask(id)
        if (!response.isSuccessful) throw retrofit2.HttpException(response)
    }
}
