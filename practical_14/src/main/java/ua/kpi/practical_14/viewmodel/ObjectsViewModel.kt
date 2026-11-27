package ua.kpi.practical_14.viewmodel

import androidx.lifecycle.ViewModel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import ua.kpi.geo.EnergyObject
import ua.kpi.geo.EnergyObjects
import ua.kpi.geo.ObjectStatus
import ua.kpi.geo.ObjectType

/** Сортування для ДЗ. */
enum class ListSort(val title: String) { FORECAST("Прогноз ↓"), NAME("Назва"), REGION("Область") }

/**
 * ViewModel списку: колекція об'єктів (StateFlow), вибраний об'єкт
 * (спільний для списку і мапи), фільтр і сортування для ДЗ.
 */
class ObjectsViewModel(objects: List<EnergyObject> = EnergyObjects.all) : ViewModel() {
    private val _objects = MutableStateFlow(objects)
    val objects: StateFlow<List<EnergyObject>> = _objects.asStateFlow()

    /** Вибраний об'єкт — єдине джерело правди для синхронізації списку і мапи. */
    private val _selectedId = MutableStateFlow<Int?>(null)
    val selectedId: StateFlow<Int?> = _selectedId.asStateFlow()

    private val _typeFilter = MutableStateFlow<ObjectType?>(ObjectType.WIND_FARM)
    val typeFilter: StateFlow<ObjectType?> = _typeFilter.asStateFlow()
    private val _onlyRunning = MutableStateFlow(false)
    val onlyRunning: StateFlow<Boolean> = _onlyRunning.asStateFlow()
    private val _sort = MutableStateFlow(ListSort.FORECAST)
    val sort: StateFlow<ListSort> = _sort.asStateFlow()

    /** Список для ДЗ: фільтр за типом і станом + сортування; перераховується при будь-якій зміні. */
    val visible: Flow<List<EnergyObject>> = combine(_objects, _typeFilter, _onlyRunning, _sort) { list, type, running, sort ->
        list.filter { (type == null || it.type == type) && (!running || it.status == ObjectStatus.RUNNING) }
            .let { l ->
                when (sort) {
                    ListSort.FORECAST -> l.sortedByDescending { it.forecastMw }
                    ListSort.NAME -> l.sortedBy { it.name }
                    ListSort.REGION -> l.sortedBy { it.region }
                }
            }
    }

    fun select(id: Int?) { _selectedId.value = if (_selectedId.value == id) null else id }
    fun selectExact(id: Int?) { _selectedId.value = id }
    fun setType(t: ObjectType?) { _typeFilter.value = t }
    fun setOnlyRunning(v: Boolean) { _onlyRunning.value = v }
    fun setSort(s: ListSort) { _sort.value = s }
    fun find(id: Int): EnergyObject? = _objects.value.find { it.id == id }
}
