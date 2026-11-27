package ua.kpi.practical_9.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.launch
import ua.kpi.practical_9.data.BasicTaskRepository
import ua.kpi.practical_9.data.Task
import ua.kpi.practical_9.data.TaskRepository
import ua.kpi.practical_9.data.TaskStats
import ua.kpi.practical_9.data.TaskStatus
import ua.kpi.practical_9.data.TaskValidator

/** Стан форми завдання; editing != null — редагування наявного. */
data class TaskForm(
    val turbine: String = "Т-",
    val title: String = "",
    val priority: Int = 2,
    val hours: String = "",
    val editing: Task? = null
) {
    fun toTask(): Task = Task(
        id = editing?.id ?: 0, turbine = turbine.trim(), title = title.trim(), priority = priority,
        status = editing?.status ?: TaskStatus.OPEN, hours = hours.replace(',', '.').toDouble()
    )
}

/** Базова ViewModel: додавання та отримання через BasicTaskRepository. */
class BasicTaskViewModel(private val repository: BasicTaskRepository) : ViewModel() {
    val tasks: Flow<List<Task>> = repository.tasks
    private val _form = MutableStateFlow(TaskForm())
    val form: StateFlow<TaskForm> = _form.asStateFlow()
    private val _error = MutableStateFlow<String?>(null)
    val error: StateFlow<String?> = _error.asStateFlow()

    fun onFormChange(f: TaskForm) { _form.value = f; _error.value = null }

    fun add() {
        val f = _form.value
        TaskValidator.validate(f.turbine, f.title, f.hours)?.let { _error.value = it; return }
        viewModelScope.launch { repository.add(f.toTask()); _form.value = TaskForm() }
    }
}

/**
 * ViewModel середнього рівня і ДЗ: CRUD через TaskRepository (сервер + кеш),
 * пошук, синхронізація, повідомлення про результат операцій.
 */
@OptIn(ExperimentalCoroutinesApi::class)
class TasksViewModel(private val repository: TaskRepository) : ViewModel() {
    private val _query = MutableStateFlow("")
    val query: StateFlow<String> = _query.asStateFlow()
    val tasks: Flow<List<Task>> = _query.flatMapLatest { repository.search(it) }

    private val _form = MutableStateFlow(TaskForm())
    val form: StateFlow<TaskForm> = _form.asStateFlow()

    private val _message = MutableStateFlow<String?>(null)
    val message: StateFlow<String?> = _message.asStateFlow()

    private val _loading = MutableStateFlow(false)
    val loading: StateFlow<Boolean> = _loading.asStateFlow()

    fun onQueryChange(q: String) { _query.value = q }
    fun onFormChange(f: TaskForm) { _form.value = f }
    fun edit(t: Task) { _form.value = TaskForm(t.turbine, t.title, t.priority, t.hours.toString(), t) }
    fun cancelEdit() { _form.value = TaskForm() }

    /** Виконання операції з індикатором завантаження і повідомленням. */
    private fun execute(success: String, block: suspend () -> Result<*>) {
        viewModelScope.launch {
            _loading.value = true
            _message.value = block().fold({ success }, { "Помилка: ${it.message}" })
            _loading.value = false
        }
    }

    fun refresh(force: Boolean) = execute("Дані синхронізовано") {
        repository.refresh(force).onSuccess { _message.value = "Джерело: ${it.title}" }
    }

    fun save() {
        val f = _form.value
        TaskValidator.validate(f.turbine, f.title, f.hours)?.let { _message.value = it; return }
        val task = f.toTask()
        if (f.editing == null) execute("Завдання додано") { repository.add(task).onSuccess { _form.value = TaskForm() } }
        else execute("Зміни збережено") { repository.update(task).onSuccess { _form.value = TaskForm() } }
    }

    fun delete(t: Task) = execute("Завдання «${t.title}» видалено") { repository.delete(t) }

    /** Перехід статусу: відкрите → в роботі → виконане → відкрите. */
    fun advanceStatus(t: Task) {
        val next = TaskStatus.entries[(t.status.ordinal + 1) % TaskStatus.entries.size]
        execute("Статус: ${next.title}") { repository.update(t.copy(status = next)) }
    }
}

/** Сортування для аналітики. */
enum class TaskSort(val title: String) { PRIORITY("Пріоритет"), HOURS("Години"), TURBINE("Турбіна"), RECENT("Нові") }

/**
 * ViewModel просунутого рівня: агрегована статистика з репозиторію,
 * фільтр за статусом і сортування в різних компонентах UI.
 */
class TaskAnalyticsViewModel(private val repository: TaskRepository) : ViewModel() {
    private val _status = MutableStateFlow<TaskStatus?>(null)
    val status: StateFlow<TaskStatus?> = _status.asStateFlow()
    private val _sort = MutableStateFlow(TaskSort.PRIORITY)
    val sort: StateFlow<TaskSort> = _sort.asStateFlow()
    private val _message = MutableStateFlow<String?>(null)
    val message: StateFlow<String?> = _message.asStateFlow()
    private val _loading = MutableStateFlow(false)
    val loading: StateFlow<Boolean> = _loading.asStateFlow()

    val stats: Flow<TaskStats> = repository.stats

    val tasks: Flow<List<Task>> = combine(repository.tasks, _status, _sort) { list, st, sort ->
        val filtered = if (st == null) list else list.filter { it.status == st }
        when (sort) {
            TaskSort.PRIORITY -> filtered.sortedWith(compareBy({ it.priority }, { -it.hours }))
            TaskSort.HOURS -> filtered.sortedByDescending { it.hours }
            TaskSort.TURBINE -> filtered.sortedBy { it.turbine }
            TaskSort.RECENT -> filtered.sortedByDescending { it.updatedAt }
        }
    }

    fun onStatusFilter(s: TaskStatus?) { _status.value = s }
    fun onSort(s: TaskSort) { _sort.value = s }

    fun refresh() {
        viewModelScope.launch {
            _loading.value = true
            _message.value = repository.refresh(force = true).fold({ "Оновлено: ${it.title}" }, { "Помилка: ${it.message}. Показано кеш" })
            _loading.value = false
        }
    }
}
