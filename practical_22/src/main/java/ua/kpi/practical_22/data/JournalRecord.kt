package ua.kpi.practical_22.data

import ua.kpi.npp.data.NppCatalog
import ua.kpi.npp.data.NppData
import ua.kpi.npp.data.NppTime
import ua.kpi.npp.data.RadiationLevel
import ua.kpi.npp.data.UnitStatus
import kotlin.random.Random

/**
 * Запис оперативного журналу енергоблока АЕС: потужність, власні потреби
 * (енергоспоживання самого блока), потужність дози на посту блока і стан.
 */
data class JournalRecord(
    val timeMillis: Long,
    val unit: Int,
    val powerMw: Double,
    val ownNeedsMw: Double,
    val doseRate: Double,
    val status: UnitStatus = UnitStatus.RUNNING,
    val note: String = ""
) {
    val level get() = RadiationLevel.of(doseRate)

    /** Перевірка логічної коректності (номер блока, діапазони значень). */
    fun problems(): List<String> = buildList {
        if (unit !in 1..NppCatalog.units.size) add("Немає енергоблока №$unit")
        if (powerMw !in 0.0..1100.0) add("Потужність поза межами 0–1100 МВт")
        if (ownNeedsMw !in 0.0..120.0) add("Власні потреби поза межами 0–120 МВт")
        if (doseRate !in 0.0..100.0) add("Потужність дози поза межами 0–100 мкЗв/год")
    }
}

/** Поля, за якими сортується список. */
enum class SortField(val title: String) { TIME("Дата"), UNIT("Блок"), POWER("Потужність"), DOSE("Доза") }

/** Період вибірки для аналітики. */
enum class Period(val title: String, val hours: Int?) { DAY("24 год", 24), WEEK("7 днів", 168), MONTH("30 днів", 720), ALL("Усі", null) }

object DemoJournal {
    /** Демонстраційний журнал: 30 діб, кожні 6 годин, 4 блоки (480 записів). */
    fun generate(days: Int = 30, stepHours: Int = 6, seed: Int = 4): List<JournalRecord> {
        val rnd = Random(seed)
        val states = NppData.unitStates(seed)
        val dose = NppData.readings(days * 24, seed = seed).groupBy { it.postId }
        return (0 until days * 24 step stepHours).flatMap { h ->
            states.map { st ->
                val power = NppData.unitPowerSeries(st, days * 24, seed)[h]
                val own = if (st.status == UnitStatus.OUTAGE) 18.0 + rnd.nextDouble(0.0, 3.0) else power * 0.055 + rnd.nextDouble(-1.5, 1.5)
                JournalRecord(
                    timeMillis = NppTime.DEMO_START + h * NppTime.HOUR,
                    unit = st.unit.number,
                    powerMw = power,
                    ownNeedsMw = NppData.round1(own),
                    doseRate = dose.getValue("P${st.unit.number}")[h].doseRate,
                    status = st.status,
                    note = if (st.status == UnitStatus.OUTAGE && h == 0) "Початок ППР" else ""
                )
            }
        }
    }
}
