package ua.kpi.practical_12.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import ua.kpi.network.api.StationDto
import ua.kpi.network.mock.FailureMode
import ua.kpi.network.mock.MockServerConfig
import ua.kpi.practical_12.data.DemoNetworkMonitor
import ua.kpi.practical_12.data.StationDataRepository
import ua.kpi.practical_12.errors.AppError
import ua.kpi.practical_12.errors.toAppError

/** Повідомлення для Snackbar (з кнопкою «Повторити» для тимчасових помилок). */
data class UiMessage(val text: String, val canRetry: Boolean, val isError: Boolean = true)

/** Стан екрана ПЗ12. */
data class ErrorsUiState(
    val loading: Boolean = false,
    val attempt: Int = 0,
    val stations: List<StationDto> = emptyList(),
    val station: StationDto? = null,
    val inlineError: String? = null,     // помилка під полем / на екрані
    val snackbar: UiMessage? = null,     // некритичні помилки — Snackbar
    val dialog: AppError? = null,        // критичні (401/403) — діалог
    val failureMode: FailureMode = FailureMode.NONE,
    val offline: Boolean = false
)

/**
 * ViewModel для всіх рівнів ПЗ12. Отримує Result від репозиторію, де помилки
 * вже оброблені централізовано, і вирішує, ЯК показати їх користувачу.
 */
class ErrorsViewModel(
    private val repository: StationDataRepository,
    private val monitor: DemoNetworkMonitor,
    initial: ErrorsUiState = ErrorsUiState(),
    private val retryDelayMs: Long = 1000
) : ViewModel() {
    private val _state = MutableStateFlow(initial)
    val state: StateFlow<ErrorsUiState> = _state.asStateFlow()
    val journal: StateFlow<List<String>> = repository.errors.logger.entries

    fun setFailureMode(mode: FailureMode) {
        MockServerConfig.setMode(mode)
        _state.update { it.copy(failureMode = mode) }
    }

    fun setOffline(v: Boolean) {
        monitor.simulateOffline = v
        _state.update { it.copy(offline = v) }
    }

    /** Базовий рівень: перевірка введення і з'єднання, повідомлення на екрані. */
    fun loadStation(idText: String) = viewModelScope.launch {
        _state.update { it.copy(loading = true, inlineError = null, station = null) }
        repository.station(idText).fold(
            onSuccess = { s -> _state.update { it.copy(station = s) } },
            onFailure = { e -> _state.update { it.copy(inlineError = e.toAppError().userMessage) } }
        )
        _state.update { it.copy(loading = false) }
    }

    /** Середній/просунутий рівень: помилки — у Snackbar або діалозі; retry — для тимчасових. */
    fun loadStations(retry: Boolean) = viewModelScope.launch {
        _state.update { it.copy(loading = true, attempt = 0, snackbar = null) }
        repository.stations(retry, onAttempt = { n -> _state.update { it.copy(attempt = n) } }, baseDelayMs = retryDelayMs).fold(
            onSuccess = { list -> _state.update { it.copy(stations = list, snackbar = UiMessage("Завантажено станцій: ${list.size}", false, isError = false)) } },
            onFailure = { e ->
                val err = e.toAppError()
                _state.update {
                    if (err.critical) it.copy(dialog = err)
                    else it.copy(snackbar = UiMessage(err.userMessage, canRetry = err.transient || err is AppError.NoConnection))
                }
            }
        )
        _state.update { it.copy(loading = false) }
    }

    fun dismissSnackbar() = _state.update { it.copy(snackbar = null) }
    fun dismissDialog() = _state.update { it.copy(dialog = null) }
    fun clearJournal() = repository.errors.logger.clear()
}
