package ua.kpi.practical_18.notifications

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

/**
 * Категорії подій = канали сповіщень Android (NotificationChannel).
 * Для кожного каналу задаються важливість (пріоритет) і звук; користувач може
 * вимкнути канал у налаштуваннях системи, а застосунок — фільтрувати категорії.
 */
enum class Category(val channelId: String, val title: String, val description: String, val important: Boolean) {
    TEMPERATURE("temperature", "Температура обладнання", "Перегрів інвертора, батареї, гондоли", true),
    POWER("power", "Потужність ВЕС", "Зміна виробітку, перевищення прогнозу", false),
    MAINTENANCE("maintenance", "Нагадування ТО", "Планові роботи та огляди", false),
    PUSH("push", "Повідомлення диспетчера", "Повідомлення з сервера (push)", true)
}

/** Стан сповіщення — синхронізується між шторкою сповіщень і UI застосунку. */
enum class NotifStatus(val title: String) { SCHEDULED("заплановано"), SHOWN("показано"), CONFIRMED("підтверджено"), SNOOZED("відкладено"), OPENED("переглянуто") }

data class AppNotification(
    val id: Int,
    val category: Category,
    val title: String,
    val text: String,
    val status: NotifStatus,
    val timeMs: Long,
    val interactive: Boolean = false
)

/**
 * Спільне сховище сповіщень (єдине джерело правди). Його оновлюють і ViewModel,
 * і BroadcastReceiver кнопок у сповіщеннях, тому дія в шторці одразу видна в застосунку.
 */
object NotificationStore {
    private val _items = MutableStateFlow<List<AppNotification>>(emptyList())
    val items: StateFlow<List<AppNotification>> = _items.asStateFlow()
    private var nextId = 100

    fun newId(): Int = nextId++

    fun upsert(n: AppNotification) = _items.update { list -> listOf(n) + list.filter { it.id != n.id } }
    fun setStatus(id: Int, status: NotifStatus) = _items.update { list -> list.map { if (it.id == id) it.copy(status = status) else it } }
    fun find(id: Int) = _items.value.find { it.id == id }
    fun clear() { _items.value = emptyList() }
    fun replaceAll(list: List<AppNotification>) { _items.value = list }
}
