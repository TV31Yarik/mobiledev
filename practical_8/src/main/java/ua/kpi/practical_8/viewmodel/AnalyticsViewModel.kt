package ua.kpi.practical_8.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import ua.kpi.practical_8.data.local.TurbineStats
import ua.kpi.practical_8.data.repository.DataSource
import ua.kpi.practical_8.data.repository.StationRepository

/** Порядок сортування статистики. */
enum class SortOrder(val title: String) { ENERGY("Виробіток"), WIND("Вітер"), FACTOR("КВВП"), NAME("Назва") }

/** Стан оновлення даних. */
sealed interface RefreshState {
    data object Idle : RefreshState
    data object Loading : RefreshState
    data class Done(val source: DataSource) : RefreshState
    data class Error(val message: String) : RefreshState
}

/** Підсумки по відфільтрованих турбінах. */
data class StationTotals(val turbines: Int, val energyMwh: Double, val avgFactor: Double)

/**
 * ViewModel просунутого рівня: аналітика з агрегованих SQL-запитів,
 * фільтрація за сектором (у запиті Room) і сортування (бізнес-логіка у ViewModel),
 * погодинні дані з @Relation, асинхронне оновлення зі станами завантаження/помилки.
 */
@OptIn(ExperimentalCoroutinesApi::class)
class AnalyticsViewModel(
    private val repository: StationRepository,
    initialRefresh: RefreshState = RefreshState.Idle
) : ViewModel() {

    private val _sector = MutableStateFlow("")
    val sector: StateFlow<String> = _sector.asStateFlow()

    private val _sort = MutableStateFlow(SortOrder.ENERGY)
    val sort: StateFlow<SortOrder> = _sort.asStateFlow()

    private val _refresh = MutableStateFlow(initialRefresh)
    val refreshState: StateFlow<RefreshState> = _refresh.asStateFlow()

    val sectors: Flow<List<String>> = repository.observeSectors()

    /** Статистика: зміна сектору → новий SQL-запит; зміна сортування → пересортування. */
    val stats: Flow<List<TurbineStats>> = combine(_sector.flatMapLatest { repository.observeStats(it) }, _sort) { list, order ->
        when (order) {
            SortOrder.ENERGY -> list.sortedByDescending { it.energyMwh }
            SortOrder.WIND -> list.sortedByDescending { it.avgWindSpeed }
            SortOrder.FACTOR -> list.sortedByDescending { it.capacityFactor }
            SortOrder.NAME -> list.sortedBy { it.name }
        }
    }

    val totals: Flow<StationTotals> = stats.map { list ->
        StationTotals(
            turbines = list.size,
            energyMwh = list.sumOf { it.energyMwh },
            avgFactor = if (list.isEmpty()) 0.0 else list.sumOf { it.capacityFactor } / list.size
        )
    }

    /** Погодинна потужність кожної турбіни (дані зі зв'язку «турбіна — вимірювання»). */
    val hourlyPower: Flow<Map<Long, List<Double>>> = repository.observeWithMeasurements().map { list ->
        list.associate { tw -> tw.turbine.id to tw.measurements.sortedBy { it.timestamp }.map { it.powerKw } }
    }

    fun onSectorChange(value: String) { _sector.value = value }
    fun onSortChange(value: SortOrder) { _sort.value = value }

    fun refresh(force: Boolean = true) {
        viewModelScope.launch {
            _refresh.value = RefreshState.Loading
            _refresh.value = repository.refresh(force).fold(
                onSuccess = { RefreshState.Done(it) },
                onFailure = { RefreshState.Error(it.message ?: "Невідома помилка") }
            )
        }
    }
}
