package ua.kpi.network.mock

import ua.kpi.network.api.LocationDto
import ua.kpi.network.api.StationDto
import ua.kpi.network.api.TaskDto
import ua.kpi.network.api.TurbineDto

/** Дані «сервера»: станції (з реальними координатами) і завдання ТО. */
object MockData {
    /** Облікові записи: логін → (пароль, роль, ім'я). */
    val users = mapOf(
        "admin" to Triple("admin123", "admin", "Головний інженер"),
        "operator" to Triple("wind2024", "operator", "Черговий оператор"),
        "viewer" to Triple("view2024", "viewer", "Спостерігач")
    )

    private fun turbines(count: Int, model: String, power: Double, height: Double) =
        (1..count).map { TurbineDto(it, model, power, height, if (it % 7 == 0) "maintenance" else "running") }

    val stations = listOf(
        StationDto(1, "ВЕС «Вітер-4»", "Херсонська обл.", LocationDto(46.63, 32.62), turbines(20, "Vestas V90", 2500.0, 80.0)),
        StationDto(2, "Ботієвська ВЕС", "Запорізька обл.", LocationDto(46.69, 35.95), turbines(65, "Vestas V112", 3075.0, 84.0)),
        StationDto(3, "Тилігульська ВЕС", "Миколаївська обл.", LocationDto(46.92, 30.93), turbines(19, "Vestas V126", 4500.0, 117.0)),
        StationDto(4, "Сиваська ВЕС", "Херсонська обл.", LocationDto(46.13, 34.30), turbines(18, "Nordex N149", 4800.0, 105.0)),
        StationDto(5, "Овідіопольська ВЕС", "Одеська обл.", LocationDto(46.25, 30.43), turbines(8, "GE 2.75", 2750.0, 98.0))
    )

    private var nextTaskId = 6L
    val tasks = mutableListOf(
        TaskDto(1, "Т-03", "Заміна масла в редукторі", 1, "open", 6.0, 1_764_200_000_000),
        TaskDto(2, "Т-07", "Планове ТО (6 міс.)", 2, "in_progress", 12.0, 1_764_100_000_000),
        TaskDto(3, "Т-12", "Огляд лопатей після шторму", 1, "open", 4.0, 1_764_150_000_000),
        TaskDto(4, "Т-03", "Калібрування анемометра", 3, "done", 1.5, 1_764_000_000_000),
        TaskDto(5, "Т-15", "Перевірка системи pitch", 2, "open", 3.0, 1_764_120_000_000)
    )

    @Synchronized fun createTask(t: TaskDto): TaskDto =
        t.copy(id = nextTaskId++, updatedAt = System.currentTimeMillis()).also { tasks.add(it) }

    @Synchronized fun updateTask(id: Long, t: TaskDto): TaskDto? {
        val i = tasks.indexOfFirst { it.id == id }
        if (i < 0) return null
        return t.copy(id = id, updatedAt = System.currentTimeMillis()).also { tasks[i] = it }
    }

    @Synchronized fun deleteTask(id: Long): Boolean = tasks.removeAll { it.id == id }
}
