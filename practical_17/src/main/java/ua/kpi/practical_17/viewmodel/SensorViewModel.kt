package ua.kpi.practical_17.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import ua.kpi.sensors.SensorKind
import ua.kpi.sensors.SensorSample
import ua.kpi.sensors.SensorSource
import ua.kpi.sensors.SensorValidator
import ua.kpi.sensors.appendLimited

/** Перевищення порогу (тривога). */
data class SensorAlert(val kind: SensorKind, val value: Float, val threshold: Float, val timeMs: Long)

/** Групи датчиків для фільтрації на панелі моніторингу. */
enum class SensorGroup(val title: String, val kinds: Set<SensorKind>) {
    ALL("Усі", SensorKind.entries.toSet()),
    MOTION("Рух", setOf(SensorKind.ACCELEROMETER, SensorKind.GYROSCOPE, SensorKind.MAGNETOMETER)),
    ENVIRONMENT("Середовище", setOf(SensorKind.LIGHT)),
    ENERGY("Енергія", setOf(SensorKind.BATTERY_TEMPERATURE, SensorKind.BATTERY_VOLTAGE, SensorKind.BATTERY_CURRENT))
}

enum class TableSort(val title: String) { NAME("Назва"), VALUE("Значення"), RANGE("% діапазону") }

/** Стан моніторингу сенсорів. */
data class SensorState(
    val running: Boolean = false,
    val active: Set<SensorKind> = emptySet(),
    val history: Map<SensorKind, List<SensorSample>> = emptyMap(),
    val invalid: Map<SensorKind, Int> = emptyMap(),
    val thresholds: Map<SensorKind, Float> = emptyMap(),
    val alerts: List<SensorAlert> = emptyList(),
    val group: SensorGroup = SensorGroup.ALL,
    val sort: TableSort = TableSort.NAME
) {
    fun latest(kind: SensorKind): SensorSample? = history[kind]?.lastOrNull()
}

/**
 * ViewModel сенсорів: для кожного обраного датчика запускається окрема корутина,
 * яка збирає Flow з SensorSource. Кожне значення перевіряється (SensorValidator):
 * некоректні рахуються, але не потрапляють в історію. Результат — StateFlow,
 * тож UI оновлюється «реактивно» в реальному часі.
 */
class SensorViewModel(
    private val source: SensorSource,
    initial: SensorState = SensorState()
) : ViewModel() {
    private val _state = MutableStateFlow(initial)
    val state: StateFlow<SensorState> = _state.asStateFlow()
    private val jobs = mutableMapOf<SensorKind, Job>()

    fun available(): Set<SensorKind> = source.available()

    /** Запуск збору даних з набору датчиків. */
    fun start(kinds: Set<SensorKind>) {
        stop()
        _state.update { it.copy(running = true, active = kinds) }
        kinds.forEach { kind ->
            jobs[kind] = viewModelScope.launch {
                source.stream(kind).collect { sample -> onSample(sample) }
            }
        }
    }

    fun stop() {
        jobs.values.forEach { it.cancel() }
        jobs.clear()
        _state.update { it.copy(running = false) }
    }

    /** Увімкнення/вимкнення окремого датчика на панелі (просунутий рівень). */
    fun toggle(kind: SensorKind) {
        val now = _state.value.active
        val next = if (kind in now) now - kind else now + kind
        if (_state.value.running) start(next) else _state.update { it.copy(active = next) }
    }

    fun setThreshold(kind: SensorKind, value: Float) = _state.update { it.copy(thresholds = it.thresholds + (kind to value)) }
    fun setGroup(g: SensorGroup) = _state.update { it.copy(group = g) }
    fun setSort(s: TableSort) = _state.update { it.copy(sort = s) }
    fun clearAlerts() = _state.update { it.copy(alerts = emptyList()) }

    /** Обробка одного вимірювання: перевірка, історія, перевірка порогу. */
    private fun onSample(s: SensorSample) {
        _state.update { st ->
            if (!SensorValidator.isValid(s)) {
                return@update st.copy(invalid = st.invalid + (s.kind to (st.invalid[s.kind] ?: 0) + 1))
            }
            val history = st.history + (s.kind to (st.history[s.kind].orEmpty()).appendLimited(s))
            val threshold = st.thresholds[s.kind]
            val prev = st.history[s.kind]?.lastOrNull()?.magnitude
            // Тривога — у момент перетину порогу знизу вгору (а не на кожному значенні вище порогу)
            val crossed = threshold != null && s.magnitude > threshold && (prev == null || prev <= threshold)
            val alerts = if (crossed) (listOf(SensorAlert(s.kind, s.magnitude, threshold!!, s.timeMs)) + st.alerts).take(20) else st.alerts
            st.copy(history = history, alerts = alerts)
        }
    }

    override fun onCleared() { stop() }
}
