package ua.kpi.practical_13.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.mapNotNull
import kotlinx.coroutines.flow.merge
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.retryWhen
import kotlinx.coroutines.flow.shareIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import ua.kpi.core.data.WindTurbineModel
import ua.kpi.practical_13.data.PowerPoint
import ua.kpi.practical_13.data.SensorException
import ua.kpi.practical_13.data.SensorReading
import ua.kpi.practical_13.data.WindStreams

/** Базовий стан: останні показання та прапорець роботи. */
data class BasicFlowState(val running: Boolean = false, val readings: List<SensorReading> = emptyList())

/**
 * Базовий рівень: «холодний» потік датчика збирається в корутині viewModelScope;
 * кожне значення додається у StateFlow, і Compose оновлює екран у реальному часі.
 */
class BasicFlowViewModel(initial: BasicFlowState = BasicFlowState()) : ViewModel() {
    private val _state = MutableStateFlow(initial)
    val state: StateFlow<BasicFlowState> = _state.asStateFlow()
    private var job: Job? = null

    fun start() {
        if (job?.isActive == true) return
        _state.update { it.copy(running = true) }
        job = viewModelScope.launch {
            // collect запускає потік; цикл всередині flow { } працює, поки корутина активна
            WindStreams.anemometer().collect { r -> _state.update { it.copy(readings = (it.readings + r).takeLast(20)) } }
        }
    }

    fun stop() { job?.cancel(); _state.update { it.copy(running = false) } }
}

/** Стан середнього рівня. */
data class MediumFlowState(
    val running: Boolean = false,
    val points: List<PowerPoint> = emptyList(),
    val rejected: Int = 0,
    val threshold: Double = 5.0,
    val error: String? = null
)

/**
 * Середній рівень: трансформації (filter, map, onEach), debounce для поля порогу
 * та обробка помилок оператором catch. Дані зберігаються у ViewModel.
 */
@OptIn(FlowPreview::class)
class MediumFlowViewModel(initial: MediumFlowState = MediumFlowState(), thresholdInput: String = "5") : ViewModel() {
    private val _state = MutableStateFlow(initial)
    val state: StateFlow<MediumFlowState> = _state.asStateFlow()
    private val _thresholdText = MutableStateFlow(thresholdInput)
    val thresholdText: StateFlow<String> = _thresholdText.asStateFlow()
    private var job: Job? = null
    private var thresholdJob: Job? = null

    /** Введення порогу: debounce(500) — значення застосовується, коли користувач припинив друкувати. */
    fun onThresholdChange(text: String) {
        _thresholdText.value = text
        if (thresholdJob == null) {
            thresholdJob = viewModelScope.launch {
                _thresholdText.debounce(500).mapNotNull { it.replace(',', '.').toDoubleOrNull() }
                    .collect { t -> _state.update { it.copy(threshold = t) } }
            }
        }
    }

    fun start(failAt: Int? = 15) {
        job?.cancel()
        _state.update { it.copy(running = true, error = null, points = emptyList(), rejected = 0) }
        job = viewModelScope.launch {
            WindStreams.anemometer(glitchEvery = 7, failAt = failAt)
                .onEach { r -> if (!r.isValid) _state.update { it.copy(rejected = it.rejected + 1) } } // побічна дія: лічильник
                .filter { it.isValid }                         // відкидаємо некоректні показання
                .map(WindStreams::toPower)                     // показання → потужність
                .filter { it.windSpeed >= _state.value.threshold } // поріг, заданий користувачем
                .catch { e -> _state.update { it.copy(error = e.message, running = false) } } // збій датчика
                .collect { p -> _state.update { it.copy(points = (it.points + p).takeLast(20)) } }
        }
    }

    fun stop() { job?.cancel(); _state.update { it.copy(running = false) } }
}

/** Об'єднаний стан просунутого рівня. */
data class CombinedPoint(val measuredA: Double, val measuredB: Double, val forecast: Double) {
    val average get() = (measuredA + measuredB) / 2
    val deviation get() = average - forecast
}

data class AdvancedFlowState(
    val running: Boolean = false,
    val history: List<CombinedPoint> = emptyList(),
    val retries: Int = 0,
    val lastError: String? = null,
    val hotSubscribers: Int = 0,
    val hotValue: Double? = null
)

/**
 * Просунутий рівень:
 * - combine об'єднує два датчики і прогнозну модель (нове значення при оновленні будь-якого);
 * - retryWhen автоматично перезапускає потік після збою з затримкою;
 * - shareIn робить потік «гарячим»: одне джерело для кількох підписників.
 */
class AdvancedFlowViewModel(initial: AdvancedFlowState = AdvancedFlowState(), private val retryDelayMs: Long = 1500) : ViewModel() {
    private val _state = MutableStateFlow(initial)
    val state: StateFlow<AdvancedFlowState> = _state.asStateFlow()
    private var job: Job? = null

    /** Гарячий потік: генерація триває незалежно від кількості збирачів (поки є хоча б один + 5 с). */
    val hotWind: SharedFlow<SensorReading> by lazy {
        WindStreams.anemometer("Гарячий датчик", intervalMs = 700, seed = 7)
            .shareIn(viewModelScope, SharingStarted.WhileSubscribed(5000), replay = 1)
    }

    fun start() {
        job?.cancel()
        _state.update { it.copy(running = true, retries = 0, lastError = null) }
        val sensorA = WindStreams.anemometer("Датчик А", base = 9.0, failAt = 12, seed = 2)
            .retryWhen { cause, attempt ->
                // Перезапуск лише при збої датчика і не більше 3 разів
                val retry = cause is SensorException && attempt < 3
                if (retry) {
                    _state.update { it.copy(retries = it.retries + 1, lastError = cause.message) }
                    delay(retryDelayMs)
                }
                retry
            }
        val sensorB = WindStreams.anemometer("Датчик Б", intervalMs = 1300, base = 8.5, seed = 3)
        job = viewModelScope.launch {
            launch {
                combine(sensorA, sensorB, WindStreams.forecastModel()) { a, b, f -> CombinedPoint(a.windSpeed, b.windSpeed, f) }
                    .catch { e -> _state.update { it.copy(lastError = "Остаточна помилка: ${e.message}", running = false) } }
                    .collect { p -> _state.update { it.copy(history = (it.history + p).takeLast(30)) } }
            }
            // Два незалежні підписники гарячого потоку отримують ті самі значення
            launch { hotWind.collect { r -> _state.update { it.copy(hotValue = r.windSpeed) } } }
            launch { hotWind.collect { _state.update { s -> s.copy(hotSubscribers = 2) } } }
        }
    }

    fun stop() { job?.cancel(); _state.update { it.copy(running = false) } }
}

/** Стан домашнього завдання: потужність кожної турбіни і станції. */
data class StationFlowState(
    val running: Boolean = false,
    val turbines: Map<String, PowerPoint> = emptyMap(),
    val stationMw: Double = 0.0,
    val forecastMw: Double = 0.0,
    val history: List<Double> = emptyList(),
    val errors: List<String> = emptyList()
)

/**
 * Домашнє завдання: моніторинг ВЕС з трьох турбін.
 * merge зливає потоки турбін в один; кожен потік має власний catch (збій однієї
 * турбіни не зупиняє інші); combine поєднує фактичну потужність з прогнозом.
 */
class StationFlowViewModel(initial: StationFlowState = StationFlowState()) : ViewModel() {
    private val _state = MutableStateFlow(initial)
    val state: StateFlow<StationFlowState> = _state.asStateFlow()
    private var job: Job? = null

    fun start() {
        job?.cancel()
        _state.update { StationFlowState(running = true) }
        val turbines = listOf(
            WindStreams.anemometer("Т-01", intervalMs = 900, base = 9.0, seed = 11),
            WindStreams.anemometer("Т-02", intervalMs = 1100, base = 10.0, seed = 12, failAt = 20),
            WindStreams.anemometer("Т-03", intervalMs = 1000, base = 8.0, glitchEvery = 9, seed = 13)
        ).map { f ->
            f.filter { it.isValid }
                .catch { e -> _state.update { s -> s.copy(errors = (s.errors + (e.message ?: "збій")).takeLast(3)) } }
        }
        val actual = merge(*turbines.toTypedArray()).map { r ->
            _state.update { s -> s.copy(turbines = s.turbines + (r.sensor to WindStreams.toPower(r))) }
            _state.value.turbines.values.sumOf { it.powerKw } / 1000
        }
        val forecast = WindStreams.forecastModel(intervalMs = 3000).map { WindTurbineModel.powerKw(it) * 3 / 1000 }
        job = viewModelScope.launch {
            combine(actual, forecast) { a, f -> a to f }.collect { (a, f) ->
                _state.update { it.copy(stationMw = a, forecastMw = f, history = (it.history + a).takeLast(30)) }
            }
        }
    }

    fun stop() { job?.cancel(); _state.update { it.copy(running = false) } }
}
