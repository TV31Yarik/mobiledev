package ua.kpi.practical_9.data

import ua.kpi.network.api.TaskDto

/** Статус завдання технічного обслуговування (ТО). */
enum class TaskStatus(val code: String, val title: String) {
    OPEN("open", "відкрите"), IN_PROGRESS("in_progress", "в роботі"), DONE("done", "виконане");
    companion object { fun of(code: String) = entries.find { it.code == code } ?: OPEN }
}

/** Доменна модель завдання ТО турбіни (те, з чим працюють ViewModel та UI). */
data class Task(
    val id: Long = 0,
    val turbine: String,
    val title: String,
    val priority: Int,          // 1 — високий, 2 — середній, 3 — низький
    val status: TaskStatus,
    val hours: Double,
    val updatedAt: Long = 0
)

/** Перетворення між DTO мережі та доменною моделлю (мапери). */
fun TaskDto.toDomain() = Task(id, turbine, title, priority, TaskStatus.of(status), hours, updatedAt)
fun Task.toDto() = TaskDto(id, turbine, title, priority, status.code, hours, updatedAt)

fun priorityTitle(p: Int) = when (p) { 1 -> "високий"; 2 -> "середній"; else -> "низький" }

/** Валідація введених даних (спільна для всіх рівнів). Повертає текст помилки або null. */
object TaskValidator {
    fun validate(turbine: String, title: String, hours: String): String? = when {
        !Regex("^Т-\\d{2}$").matches(turbine.trim()) -> "Турбіна у форматі Т-01…Т-99"
        title.trim().length < 3 -> "Опис завдання — щонайменше 3 символи"
        hours.replace(',', '.').toDoubleOrNull()?.let { it in 0.5..200.0 } != true -> "Трудовитрати: 0,5–200 год"
        else -> null
    }
}
