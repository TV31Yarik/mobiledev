package ua.kpi.practical_18.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import org.json.JSONObject
import ua.kpi.practical_18.notifications.AppNotification
import ua.kpi.practical_18.notifications.Category
import ua.kpi.practical_18.notifications.NotifStatus
import ua.kpi.practical_18.notifications.NotificationStore
import ua.kpi.practical_18.notifications.Notifier
import ua.kpi.sensors.SensorKind
import ua.kpi.sensors.SensorSource
import ua.kpi.sensors.SensorValidator

/** Стан екрана сповіщень. */
data class NotifUiState(
    val enabled: Boolean = true,                       // глобальний вимикач (ДЗ)
    val categories: Set<Category> = Category.entries.toSet(),
    val countdown: Int? = null,                        // секунд до спрацювання таймера
    val monitoring: Boolean = false,
    val temperature: Float? = null,                    // актуальне значення датчика
    val threshold: Float = 36f,
    val message: String? = null
)

/**
 * ViewModel сповіщень: таймер, планування (WorkManager через Notifier), категорії-канали,
 * інтерактивні сповіщення, сповіщення за подією сенсора та імітація push у форматі FCM.
 */
class NotificationsViewModel(
    private val notifier: Notifier,
    private val sensors: SensorSource,
    initial: NotifUiState = NotifUiState()
) : ViewModel() {
    private val _state = MutableStateFlow(initial)
    val state: StateFlow<NotifUiState> = _state.asStateFlow()
    /** Список сповіщень — спільне сховище, яке оновлює і шторка (кнопки дій). */
    val items: StateFlow<List<AppNotification>> = NotificationStore.items
    private var timerJob: Job? = null
    private var monitorJob: Job? = null

    private fun allowed(c: Category) = _state.value.enabled && c in _state.value.categories

    private fun build(c: Category, title: String, text: String, interactive: Boolean = false) =
        AppNotification(NotificationStore.newId(), c, title, text, NotifStatus.SHOWN, System.currentTimeMillis(), interactive)

    /** Миттєве сповіщення (базовий рівень). */
    fun notifyNow(c: Category = Category.POWER, title: String = "ВЕС «Вітер-4»", text: String = "Потужність станції зросла до 38,2 МВт") {
        if (!allowed(c)) { _state.update { it.copy(message = "Категорію «${c.title}» вимкнено") }; return }
        notifier.show(build(c, title, text))
    }

    /** Таймер: після завершення — сповіщення. */
    fun startTimer(seconds: Int, c: Category = Category.MAINTENANCE, text: String = "Час планового огляду турбіни Т-07") {
        timerJob?.cancel()
        timerJob = viewModelScope.launch {
            for (s in seconds downTo 1) { _state.update { it.copy(countdown = s) }; delay(1000) }
            _state.update { it.copy(countdown = null) }
            if (allowed(c)) notifier.show(build(c, "Таймер завершено", text))
        }
    }

    fun setCategory(c: Category, on: Boolean) = _state.update { it.copy(categories = if (on) it.categories + c else it.categories - c) }
    fun setEnabled(on: Boolean) = _state.update { it.copy(enabled = on) }
    fun setThreshold(v: Float) = _state.update { it.copy(threshold = v) }

    /** Середній рівень: кілька запланованих сповіщень різних категорій (WorkManager). */
    fun scheduleDemo() {
        val plan = listOf(
            Triple(Category.TEMPERATURE, "Температура інвертора 68 °C", 5_000L),
            Triple(Category.POWER, "Виробіток перевищив прогноз на 12 %", 10_000L),
            Triple(Category.MAINTENANCE, "Завтра о 09:00 — огляд лопатей Т-12", 15_000L)
        ).filter { allowed(it.first) }
        plan.forEach { (c, text, delayMs) -> notifier.schedule(build(c, c.title, text), delayMs) }
        _state.update { it.copy(message = "Заплановано сповіщень: ${plan.size} (через 5, 10, 15 с)") }
    }

    /** Запланувати на довільну кількість хвилин (ДЗ). */
    fun scheduleIn(minutesText: String, text: String) {
        val m = minutesText.replace(',', '.').toDoubleOrNull()
        if (m == null || m <= 0 || m > 24 * 60) { _state.update { it.copy(message = "Вкажіть час від 0,1 до 1440 хв") }; return }
        if (!_state.value.enabled) { _state.update { it.copy(message = "Сповіщення вимкнено") }; return }
        notifier.schedule(build(Category.MAINTENANCE, "Нагадування", text.ifBlank { "Перевірити показники ВЕС" }), (m * 60_000).toLong())
        _state.update { it.copy(message = "Нагадування заплановано через $minutesText хв") }
    }

    /** Просунутий рівень: кілька інтерактивних сповіщень одночасно (кнопки дій). */
    fun showInteractive() {
        val t = _state.value.temperature?.let { "%.1f °C".format(it) } ?: "—"
        listOf(
            build(Category.TEMPERATURE, "Перегрів батареї СНЕ", "Поточна температура: $t. Підтвердіть отримання або відкладіть.", true),
            build(Category.MAINTENANCE, "Підтвердіть заявку ТО", "Заміна масла в редукторі Т-03, 6 год робіт", true)
        ).filter { allowed(it.category) }.forEach(notifier::show)
    }

    /**
     * Моніторинг датчика температури: при перевищенні порогу — сповіщення.
     * Сповіщення надсилається лише в момент перетину порогу, а не на кожне значення.
     */
    fun startMonitoring() {
        monitorJob?.cancel()
        _state.update { it.copy(monitoring = true) }
        monitorJob = viewModelScope.launch {
            var above = false
            sensors.stream(SensorKind.BATTERY_TEMPERATURE).filter { SensorValidator.isValid(it) }.collect { s ->
                val v = s.magnitude
                _state.update { it.copy(temperature = v) }
                val nowAbove = v > _state.value.threshold
                if (nowAbove && !above && allowed(Category.TEMPERATURE)) {
                    notifier.show(build(Category.TEMPERATURE, "Перевищено поріг температури", "%.1f °C > %.1f °C".format(v, _state.value.threshold), true))
                }
                above = nowAbove
            }
        }
    }

    fun stopMonitoring() { monitorJob?.cancel(); _state.update { it.copy(monitoring = false) } }

    /** Дії з UI синхронізуються зі шторкою: статус змінюється в сховищі, сповіщення закривається. */
    fun confirm(id: Int) { notifier.cancel(id); NotificationStore.setStatus(id, NotifStatus.CONFIRMED) }
    fun snooze(id: Int) {
        notifier.cancel(id)
        NotificationStore.find(id)?.let { notifier.schedule(it, 60_000) }
        NotificationStore.setStatus(id, NotifStatus.SNOOZED)
    }
    fun opened(id: Int) = NotificationStore.setStatus(id, NotifStatus.OPENED)
    fun clearAll() = NotificationStore.clear()

    /**
     * Імітація push-повідомлення: JSON у форматі Firebase Cloud Messaging (notification + data).
     * Справжній FCM потребує Firebase-проєкту (google-services.json) і сервера; тут розбирається той самий формат.
     */
    fun receivePush(json: String = SAMPLE_PUSH) {
        runCatching {
            val o = JSONObject(json)
            val n = o.getJSONObject("notification")
            val data = o.optJSONObject("data")
            val c = Category.entries.find { it.channelId == data?.optString("category") } ?: Category.PUSH
            if (allowed(c)) notifier.show(build(c, n.getString("title"), n.getString("body"), interactive = true))
        }.onFailure { _state.update { it.copy(message = "Некоректне push-повідомлення: ${it.message}") } }
    }

    companion object {
        const val SAMPLE_PUSH = """{"to":"device-token","notification":{"title":"Диспетчер ВЕС","body":"Штормове попередження: вітер до 27 м/с, турбіни перейдуть у захисний режим"},"data":{"category":"push","wind":"27"}}"""
    }
}
