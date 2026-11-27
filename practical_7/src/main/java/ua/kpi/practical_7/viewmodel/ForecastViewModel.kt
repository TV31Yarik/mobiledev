package ua.kpi.practical_7.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import ua.kpi.practical_7.domain.FakeForecastRepository
import ua.kpi.practical_7.domain.Forecast
import ua.kpi.practical_7.domain.WindCalculations

/**
 * Стан екрана прогнозу. sealed-клас гарантує, що UI обробить усі варіанти:
 * очікування, завантаження, успіх, помилка.
 */
sealed interface ForecastUiState {
    data object Idle : ForecastUiState
    data object Loading : ForecastUiState
    data class Success(val forecast: Forecast) : ForecastUiState
    data class Error(val message: String) : ForecastUiState
}

/** Введені користувачем параметри прогнозу. */
data class ForecastInput(val speed: String = "9", val hours: String = "24", val turbines: String = "20")

/**
 * Просунута ViewModel: асинхронне завантаження прогнозу через корутини
 * (viewModelScope скасовує запит, якщо екран закрито), єдиний потік стану UI
 * (unidirectional data flow): UI → подія → ViewModel → новий стан → UI.
 */
class ForecastViewModel(
    private val repository: FakeForecastRepository = FakeForecastRepository(),
    initialState: ForecastUiState = ForecastUiState.Idle
) : ViewModel() {

    private val _input = MutableStateFlow(ForecastInput())
    val input: StateFlow<ForecastInput> = _input.asStateFlow()

    private val _state = MutableStateFlow(initialState)
    val state: StateFlow<ForecastUiState> = _state.asStateFlow()

    private val _networkAvailable = MutableStateFlow(true)
    val networkAvailable: StateFlow<Boolean> = _networkAvailable.asStateFlow()

    private var job: Job? = null

    fun onInputChange(newInput: ForecastInput) { _input.value = newInput }

    fun onNetworkToggle(available: Boolean) {
        _networkAvailable.value = available
        repository.networkAvailable = available
    }

    /** Запуск завантаження прогнозу; попередній незавершений запит скасовується. */
    fun loadForecast() {
        val speed = WindCalculations.parse(_input.value.speed)
        val hours = _input.value.hours.trim().toIntOrNull()
        val turbines = _input.value.turbines.trim().toIntOrNull()
        if (speed == null || hours == null || turbines == null || hours <= 0 || turbines <= 0) {
            _state.value = ForecastUiState.Error("Перевірте введені дані: потрібні додатні числа")
            return
        }
        job?.cancel()
        job = viewModelScope.launch {
            _state.value = ForecastUiState.Loading
            _state.value = try {
                ForecastUiState.Success(repository.loadForecast(speed, hours, turbines))
            } catch (e: Exception) {
                ForecastUiState.Error(e.message ?: "Невідома помилка")
            }
        }
    }
}
