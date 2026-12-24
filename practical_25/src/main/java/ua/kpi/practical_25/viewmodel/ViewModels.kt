package ua.kpi.practical_25.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import ua.kpi.npp.data.DoseReading
import ua.kpi.npp.data.RadiationAnalyzer
import ua.kpi.npp.data.RadiationLevel
import ua.kpi.practical_25.data.ReadingsRepository
import ua.kpi.practical_25.logic.DoseCalculator
import ua.kpi.practical_25.logic.Formatters
import ua.kpi.practical_25.logic.Shield

// ---------------------------------------------------------------------------
// Калькулятор дози (ключовий екран домашнього завдання)
// ---------------------------------------------------------------------------

data class CalcForm(
    val rate: String = "", val hours: String = "", val distanceFrom: String = "1", val distanceTo: String = "1",
    val shield: Shield = Shield.NONE, val thickness: String = "0",
    val result: DoseCalculator.Result? = null, val error: String? = null
)

/** Перетворює текст форми на вхідні дані, викликає DoseCalculator і зберігає результат або помилку. */
class CalculatorViewModel : ViewModel() {
    private val _form = MutableStateFlow(CalcForm())
    val form: StateFlow<CalcForm> = _form.asStateFlow()

    fun edit(change: (CalcForm) -> CalcForm) = _form.update { change(it).copy(result = null, error = null) }

    fun calculate() {
        val f = _form.value
        val nums = listOf(f.rate, f.hours, f.distanceFrom, f.distanceTo, f.thickness).map(Formatters::parseDecimal)
        if (nums.any { it == null }) { _form.update { it.copy(error = "Заповніть усі поля числами") }; return }
        val (rate, hours, from, to, thick) = nums.map { it!! }
        when (val o = DoseCalculator.calculate(DoseCalculator.Input(rate, hours, from, to, f.shield, thick))) {
            is DoseCalculator.Outcome.Ok -> _form.update { it.copy(result = o.result) }
            is DoseCalculator.Outcome.Invalid -> _form.update { it.copy(error = o.message) }
        }
    }
}

// ---------------------------------------------------------------------------
// Журнал вимірів (кілька екранів з навігацією)
// ---------------------------------------------------------------------------

data class JournalState(val items: List<DoseReading> = emptyList(), val loading: Boolean = false, val error: String? = null, val saved: Boolean = false)

class JournalViewModel(private val repo: ReadingsRepository, private val clock: () -> Long = System::currentTimeMillis) : ViewModel() {
    private val _state = MutableStateFlow(JournalState())
    val state: StateFlow<JournalState> = _state.asStateFlow()

    init { load() }

    fun load() = viewModelScope.launch {
        _state.update { it.copy(loading = true) }
        val items = runCatching { repo.all() }
        _state.update { s -> items.fold({ s.copy(items = it.sortedByDescending { r -> r.timeMillis }, loading = false) }, { s.copy(loading = false, error = "Не вдалося завантажити: ${it.message}") }) }
    }

    /** Додати вимір; повертає false і встановлює error, якщо значення некоректне. */
    fun add(postId: String, doseText: String): Boolean {
        val v = RadiationAnalyzer.validateDose(doseText)
        if (v is RadiationAnalyzer.Validation.Error) { _state.update { it.copy(error = v.message) }; return false }
        val r = DoseReading(clock(), postId, (v as RadiationAnalyzer.Validation.Ok).value)
        viewModelScope.launch { repo.add(r); _state.update { it.copy(error = null, saved = true) }; load() }
        return true
    }

    fun clearError() = _state.update { it.copy(error = null, saved = false) }
}

// ---------------------------------------------------------------------------
// Моніторинг з періодичним опитуванням (асинхронні процеси)
// ---------------------------------------------------------------------------

data class AlarmEvent(val reading: DoseReading, val level: RadiationLevel)

data class MonitorState(
    val running: Boolean = false,
    val polls: Int = 0,
    val latest: Map<String, DoseReading> = emptyMap(),
    val alarms: List<AlarmEvent> = emptyList(),
    val error: String? = null
) {
    val maxLevel: RadiationLevel get() = latest.values.maxOfOrNull { it.doseRate }?.let { RadiationLevel.of(it) } ?: RadiationLevel.NORMAL
}

/**
 * Кожні [intervalMs] опитує репозиторій; для кожного поста бере останній вимір і фіксує
 * подію тривоги, коли рівень стає не «Норма» (лише при переході, без дублювання).
 * Помилка джерела не зупиняє моніторинг — показується повідомлення, опитування триває.
 */
class MonitoringViewModel(private val repo: ReadingsRepository, private val intervalMs: Long = 5_000) : ViewModel() {
    private val _state = MutableStateFlow(MonitorState())
    val state: StateFlow<MonitorState> = _state.asStateFlow()
    private var job: Job? = null

    fun start() {
        if (job?.isActive == true) return
        _state.update { it.copy(running = true) }
        job = viewModelScope.launch {
            while (isActive) {
                poll()
                delay(intervalMs)
            }
        }
    }

    fun stop() { job?.cancel(); job = null; _state.update { it.copy(running = false) } }

    suspend fun poll() {
        val all = runCatching { repo.all() }.getOrElse { e -> _state.update { it.copy(polls = it.polls + 1, error = "Джерело недоступне: ${e.message}") }; return }
        val latest = all.groupBy { it.postId }.mapValues { (_, v) -> v.maxBy { it.timeMillis } }
        _state.update { s ->
            val newAlarms = latest.values.filter { r ->
                val was = s.latest[r.postId]?.level ?: RadiationLevel.NORMAL
                r.level != RadiationLevel.NORMAL && r.level != was
            }.map { AlarmEvent(it, it.level) }
            s.copy(polls = s.polls + 1, latest = latest, alarms = (newAlarms + s.alarms).take(20), error = null)
        }
    }
}
