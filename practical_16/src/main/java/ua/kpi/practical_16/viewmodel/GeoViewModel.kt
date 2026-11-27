package ua.kpi.practical_16.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import ua.kpi.geo.EnergyObject
import ua.kpi.geo.EnergyObjects
import ua.kpi.geo.GeoPos
import ua.kpi.geo.ObjectStatus
import ua.kpi.geo.ObjectType
import ua.kpi.geo.distanceKm

/** Стан геолокації. */
data class LocationState(
    val position: GeoPos? = null,
    val permissionDenied: Boolean = false,
    val error: String? = null,
    val updates: Int = 0
)

/** Об'єкт разом з відстанню до користувача. */
data class ObjectWithDistance(val obj: EnergyObject, val distanceKm: Double?)

enum class GeoSort(val title: String) { DISTANCE("Відстань"), CAPACITY("Потужність"), FORECAST("Прогноз"), NAME("Назва") }

/** Фільтри просунутого рівня. */
data class GeoFilter(
    val types: Set<ObjectType> = emptySet(),
    val statuses: Set<ObjectStatus> = emptySet(),
    val minCapacity: Double = 0.0,
    val sort: GeoSort = GeoSort.DISTANCE
)

/**
 * ViewModel мапи та GPS: збирає Flow геолокації, зберігає вибраний об'єкт
 * (синхронізація маркерів і карток), рахує відстані, фільтрує та сортує.
 */
class GeoViewModel(
    objects: List<EnergyObject> = EnergyObjects.all,
    initialLocation: LocationState = LocationState(),
    initialSelected: Int? = null,
    initialFilter: GeoFilter = GeoFilter()
) : ViewModel() {
    private val _objects = MutableStateFlow(objects)
    private val _location = MutableStateFlow(initialLocation)
    val location: StateFlow<LocationState> = _location.asStateFlow()
    private val _selectedId = MutableStateFlow(initialSelected)
    val selectedId: StateFlow<Int?> = _selectedId.asStateFlow()
    private val _filter = MutableStateFlow(initialFilter)
    val filter: StateFlow<GeoFilter> = _filter.asStateFlow()
    private var locationJob: Job? = null

    /** Список з відстанями (оновлюється при кожній новій позиції), відфільтрований і відсортований. */
    val visible: Flow<List<ObjectWithDistance>> = combine(_objects, _location, _filter) { list, loc, f ->
        list.filter { o ->
            (f.types.isEmpty() || o.type in f.types) && (f.statuses.isEmpty() || o.status in f.statuses) && o.capacityMw >= f.minCapacity
        }.map { ObjectWithDistance(it, loc.position?.let { p -> distanceKm(p, it.pos) }) }
            .let { l ->
                when (f.sort) {
                    GeoSort.DISTANCE -> l.sortedBy { it.distanceKm ?: Double.MAX_VALUE }
                    GeoSort.CAPACITY -> l.sortedByDescending { it.obj.capacityMw }
                    GeoSort.FORECAST -> l.sortedByDescending { it.obj.forecastMw }
                    GeoSort.NAME -> l.sortedBy { it.obj.name }
                }
            }
    }

    /** Початок отримання координат (потік з LocationManager). Помилки потоку не «валять» застосунок. */
    fun startUpdates(updates: Flow<GeoPos>) {
        if (locationJob?.isActive == true) return
        _location.update { it.copy(permissionDenied = false, error = null) }
        locationJob = viewModelScope.launch {
            updates.catch { e -> _location.update { it.copy(error = e.message ?: "Не вдалося визначити позицію") } }
                .collect { p -> _location.update { it.copy(position = p, updates = it.updates + 1) } }
        }
    }

    fun onPermissionDenied() = _location.update { it.copy(permissionDenied = true) }

    fun select(id: Int?) { _selectedId.value = id }
    fun toggleType(t: ObjectType) = _filter.update { it.copy(types = if (t in it.types) it.types - t else it.types + t) }
    fun toggleStatus(s: ObjectStatus) = _filter.update { it.copy(statuses = if (s in it.statuses) it.statuses - s else it.statuses + s) }
    fun setMinCapacity(v: Double) = _filter.update { it.copy(minCapacity = v) }
    fun setSort(s: GeoSort) = _filter.update { it.copy(sort = s) }
    fun all(): List<EnergyObject> = _objects.value
}
