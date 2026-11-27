package ua.kpi.practical_10.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import java.io.IOException
import java.net.UnknownHostException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.launch
import retrofit2.HttpException
import ua.kpi.practical_10.data.InvalidDataException
import ua.kpi.practical_10.data.Loaded
import ua.kpi.practical_10.data.StationForecast
import ua.kpi.practical_10.data.WindForecast
import ua.kpi.practical_10.data.WindRepository

/** Узагальнений стан завантаження для екранів. */
sealed interface UiState<out T> {
    data object Idle : UiState<Nothing>
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

/** Зрозуміле користувачу повідомлення для мережевих і HTTP-помилок. */
fun Throwable.userMessage(): String = when (this) {
    is UnknownHostException -> "Немає підключення до Інтернету"
    is IOException -> "Помилка мережі: ${message ?: "з'єднання перервано"}"
    is HttpException -> "Помилка сервера HTTP ${code()}"
    is InvalidDataException -> "Некоректні дані: $message"
    else -> message ?: "Невідома помилка"
}

/** Координати ВЕС «Вітер-4» (Херсонська обл.). */
const val HOME_LAT = 46.63
const val HOME_LON = 32.62

/**
 * Базовий рівень і ДЗ: один REST-запит до Open-Meteo. ViewModel запускає корутину,
 * Retrofit виконує HTTP-запит, Gson розбирає JSON, StateFlow передає стан у UI.
 * ДЗ додатково: фільтр «лише робочі години» та сортування.
 */
class ForecastViewModel(private val repository: WindRepository, initial: UiState<WindForecast> = UiState.Idle) : ViewModel() {
    private val _state = MutableStateFlow(initial)
    val state: StateFlow<UiState<WindForecast>> = _state.asStateFlow()

    private val _onlyWorking = MutableStateFlow(false)
    val onlyWorking: StateFlow<Boolean> = _onlyWorking.asStateFlow()
    private val _sortBySpeed = MutableStateFlow(false)
    val sortBySpeed: StateFlow<Boolean> = _sortBySpeed.asStateFlow()

    fun setOnlyWorking(v: Boolean) { _onlyWorking.value = v }
    fun setSortBySpeed(v: Boolean) { _sortBySpeed.value = v }

    fun load(lat: Double = HOME_LAT, lon: Double = HOME_LON) {
        viewModelScope.launch {
            _state.value = UiState.Loading
            _state.value = runCatching { repository.forecast(lat, lon) }
                .fold({ UiState.Success(it) }, { UiState.Error(it.userMessage()) })
        }
    }
}

/** Сортування станцій. */
enum class StationSort(val title: String) { ENERGY("Виробіток"), WIND("Вітер"), CAPACITY("Потужність"), NAME("Назва") }

/**
 * Середній і просунутий рівні: кілька endpoint-ів (станції + прогноз для кожної),
 * поєднані у ViewModel; фільтр за регіоном і сортування — реактивно через combine.
 */
class StationsViewModel(
    private val repository: WindRepository,
    private val resilient: Boolean,
    initial: UiState<Loaded<List<StationForecast>>> = UiState.Idle
) : ViewModel() {
    private val _state = MutableStateFlow(initial)
    val state: StateFlow<UiState<Loaded<List<StationForecast>>>> = _state.asStateFlow()

    private val _region = MutableStateFlow("")
    val region: StateFlow<String> = _region.asStateFlow()
    private val _sort = MutableStateFlow(StationSort.ENERGY)
    val sort: StateFlow<StationSort> = _sort.asStateFlow()

    /** Відфільтрований і відсортований список (оновлюється при зміні даних, фільтра чи сортування). */
    val visible: Flow<List<StationForecast>> = combine(_state, _region, _sort) { st, region, sort ->
        val list = (st as? UiState.Success<Loaded<List<StationForecast>>>)?.data?.data.orEmpty().filter { region.isEmpty() || it.station.region == region }
        when (sort) {
            StationSort.ENERGY -> list.sortedByDescending { it.energy24hMwh }
            StationSort.WIND -> list.sortedByDescending { it.avgWind }
            StationSort.CAPACITY -> list.sortedByDescending { it.station.installedMw }
            StationSort.NAME -> list.sortedBy { it.station.name }
        }
    }

    fun setRegion(r: String) { _region.value = r }
    fun setSort(s: StationSort) { _sort.value = s }

    fun load(force: Boolean = false) {
        viewModelScope.launch {
            _state.value = UiState.Loading
            _state.value = runCatching {
                if (resilient) repository.stationForecastsResilient() else repository.stationForecasts(force)
            }.fold({ UiState.Success(it) }, { UiState.Error(it.userMessage()) })
        }
    }
}
