package ua.kpi.practical_15.data

import ua.kpi.geo.EnergyObject
import ua.kpi.geo.ObjectStatus
import ua.kpi.geo.ObjectType

/** Ключі сортування. */
enum class SortKey(val title: String) {
    NAME("Назва"), TYPE("Тип"), CAPACITY("Потужність"), FORECAST("Прогноз"), LOAD("Завантаження"), UPDATED("Дата")
}

/** Умови вибірки: пошук, багаторівнева фільтрація, двоступеневе сортування. */
data class ListQuery(
    val search: String = "",
    val types: Set<ObjectType> = emptySet(),        // порожньо — усі типи
    val statuses: Set<ObjectStatus> = emptySet(),  // порожньо — усі стани
    val minCapacityMw: Double = 0.0,
    val primary: SortKey = SortKey.NAME,
    val primaryDesc: Boolean = false,
    val secondary: SortKey? = null,
    val secondaryDesc: Boolean = false
)

private fun comparatorFor(key: SortKey): Comparator<EnergyObject> = when (key) {
    SortKey.NAME -> compareBy { it.name }
    SortKey.TYPE -> compareBy { it.type.ordinal }
    SortKey.CAPACITY -> compareBy { it.capacityMw }
    SortKey.FORECAST -> compareBy { it.forecastMw }
    SortKey.LOAD -> compareBy { it.loadPercent }
    SortKey.UPDATED -> compareBy { it.updatedAt }
}

/**
 * Застосування запиту до колекції (чиста функція — легко тестується):
 * 1) пошук за назвою (без урахування регістру); 2) фільтри за типом, станом, потужністю;
 * 3) сортування за основним ключем, а за рівних значень — за додатковим.
 */
fun List<EnergyObject>.applyQuery(q: ListQuery): List<EnergyObject> {
    val text = q.search.trim().lowercase()
    val filtered = filter { o ->
        (text.isEmpty() || text in o.name.lowercase()) &&
            (q.types.isEmpty() || o.type in q.types) &&
            (q.statuses.isEmpty() || o.status in q.statuses) &&
            o.capacityMw >= q.minCapacityMw
    }
    var cmp = comparatorFor(q.primary).let { if (q.primaryDesc) it.reversed() else it }
    q.secondary?.let { s -> cmp = cmp.then(comparatorFor(s).let { if (q.secondaryDesc) it.reversed() else it }) }
    return filtered.sortedWith(cmp)
}
