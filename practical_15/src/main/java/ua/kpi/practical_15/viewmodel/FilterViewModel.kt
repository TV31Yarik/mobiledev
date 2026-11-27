package ua.kpi.practical_15.viewmodel

import androidx.lifecycle.ViewModel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.update
import ua.kpi.geo.EnergyObject
import ua.kpi.geo.EnergyObjects
import ua.kpi.geo.ObjectStatus
import ua.kpi.geo.ObjectType
import ua.kpi.practical_15.data.ListQuery
import ua.kpi.practical_15.data.SortKey
import ua.kpi.practical_15.data.applyQuery

/**
 * ViewModel пошуку/фільтрації/сортування. Стан запиту — один StateFlow<ListQuery>;
 * видимий список — combine(дані, запит): будь-яка зміна фільтра миттєво
 * перераховує список, і LazyColumn оновлюється.
 */
class FilterViewModel(objects: List<EnergyObject> = EnergyObjects.all, initial: ListQuery = ListQuery()) : ViewModel() {
    private val _objects = MutableStateFlow(objects)
    private val _query = MutableStateFlow(initial)
    val query: StateFlow<ListQuery> = _query.asStateFlow()

    /** Вибрані користувачем елементи (для просунутого рівня). */
    private val _selected = MutableStateFlow<Set<Int>>(emptySet())
    val selected: StateFlow<Set<Int>> = _selected.asStateFlow()

    val visible: Flow<List<EnergyObject>> = combine(_objects, _query) { list, q -> list.applyQuery(q) }
    val total: Int get() = _objects.value.size

    fun setSearch(s: String) = _query.update { it.copy(search = s) }
    fun setSingleType(t: ObjectType?) = _query.update { it.copy(types = setOfNotNull(t)) }
    fun toggleType(t: ObjectType) = _query.update { it.copy(types = if (t in it.types) it.types - t else it.types + t) }
    fun toggleStatus(s: ObjectStatus) = _query.update { it.copy(statuses = if (s in it.statuses) it.statuses - s else it.statuses + s) }
    fun setMinCapacity(v: Double) = _query.update { it.copy(minCapacityMw = v) }

    /** Повторне натискання на той самий ключ змінює напрямок сортування. */
    fun setPrimary(k: SortKey) = _query.update { if (it.primary == k) it.copy(primaryDesc = !it.primaryDesc) else it.copy(primary = k, primaryDesc = false) }
    fun setSecondary(k: SortKey?) = _query.update { if (it.secondary == k && k != null) it.copy(secondaryDesc = !it.secondaryDesc) else it.copy(secondary = k, secondaryDesc = false) }

    fun toggleSelected(id: Int) = _selected.update { if (id in it) it - id else it + id }
    fun clearSelection() { _selected.value = emptySet() }
    fun reset() { _query.value = ListQuery(); _selected.value = emptySet() }
    fun objectsById(ids: Set<Int>) = _objects.value.filter { it.id in ids }
}
