package ua.kpi.practical_24.report

import ua.kpi.npp.data.DoseReading
import ua.kpi.npp.data.MonitoringPost
import ua.kpi.npp.data.NppCatalog
import ua.kpi.npp.data.NppData
import ua.kpi.npp.data.NppTime
import ua.kpi.npp.data.RadiationAnalyzer
import ua.kpi.npp.data.UnitState

/** Розділи звіту, які користувач може ввімкнути (просунутий рівень). */
enum class Section(val title: String) {
    SUMMARY("Загальний стан станції"),
    UNITS("Стан енергоблоків"),
    RADIATION("Радіаційна обстановка"),
    CHARTS("Графіки та діаграми"),
    CONCLUSIONS("Висновки та рекомендації")
}

/** Вид звіту відповідно до рівня завдання. */
enum class ReportKind { BASIC, MEDIUM, ADVANCED, UNIT }

/** Параметри звіту, які вводить користувач. */
data class ReportSpec(
    val kind: ReportKind = ReportKind.ADVANCED,
    val title: String = "Звіт про стан АЕС і радіаційну обстановку",
    val author: String = "Черговий інженер Гребенюк Я.В.",
    val days: Int = 7,
    val units: Set<Int> = setOf(1, 2, 3, 4),
    val sections: Set<Section> = Section.entries.toSet(),
    val unitNumber: Int = 1,
    val comment: String = "",
    val createdAt: Long = NppTime.DEMO_START + 7 * NppTime.DAY + 9 * NppTime.HOUR
)

/** Статистика поста за період. */
data class PostStats(val post: MonitoringPost, val stats: RadiationAnalyzer.Stats, val trend: RadiationAnalyzer.Trend, val dose: Double)

/**
 * Дані для звіту, підготовлені з «сирих» вимірів: таблиці формуються автоматично
 * з цих списків, тож зі зміною періоду або набору блоків змінюється і зміст документа.
 */
class ReportData(spec: ReportSpec) {
    val hours = spec.days * 24
    val from = spec.createdAt - hours * NppTime.HOUR
    val units: List<UnitState> = NppData.unitStates().filter {
        if (spec.kind == ReportKind.UNIT) it.unit.number == spec.unitNumber else it.unit.number in spec.units
    }
    val powerSeries: Map<Int, List<Double>> = units.associate { it.unit.number to NppData.unitPowerSeries(it, hours) }
    val readings: List<DoseReading> = NppData.readings(hours, start = from)
    val posts: List<PostStats> = readings.groupBy { it.postId }.map { (id, list) ->
        val values = list.map { it.doseRate }
        PostStats(NppCatalog.post(id)!!, RadiationAnalyzer.stats(values)!!, RadiationAnalyzer.trend(values), RadiationAnalyzer.accumulatedDose(list))
    }
    val maxPost: PostStats? = posts.maxByOrNull { it.stats.max }
    val totalPowerMw = units.sumOf { it.powerMw }
    val energyGwh = powerSeries.values.sumOf { it.sum() } / 1000
    fun series(postId: String) = readings.filter { it.postId == postId }.map { it.doseRate }
}
