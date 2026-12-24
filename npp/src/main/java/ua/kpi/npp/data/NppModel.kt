package ua.kpi.npp.data

import java.time.Instant
import java.time.LocalDateTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter

/**
 * Модель даних варіанту 4 — «Атомна електростанція з радіаційним моніторингом».
 * Станція умовна: 4 енергоблоки ВВЕР-1000 і мережа постів радіаційного контролю (ПРК),
 * які вимірюють потужність еквівалентної дози гамма-випромінювання (мкЗв/год).
 */

/** Рівень радіаційного фону за потужністю дози. Пороги — умовні, для демонстрації застосунку. */
enum class RadiationLevel(val title: String) {
    NORMAL("Норма"), ELEVATED("Підвищений"), ALARM("Небезпечний");

    companion object {
        fun of(doseRate: Double): RadiationLevel = when {
            doseRate >= RadiationNorms.ALARM_FROM -> ALARM
            doseRate >= RadiationNorms.ELEVATED_FROM -> ELEVATED
            else -> NORMAL
        }
    }
}

object RadiationNorms {
    /** Типовий природний фон, мкЗв/год. */
    const val BACKGROUND = 0.12
    /** З цього значення фон вважається підвищеним. */
    const val ELEVATED_FROM = 0.30
    /** З цього значення — небезпечний рівень (тривога). */
    const val ALARM_FROM = 1.20
    /** Фізично можливий діапазон показів дозиметра ПРК, мкЗв/год. */
    const val SENSOR_MAX = 100.0
}

enum class PostType(val title: String) {
    UNIT("Енергоблок"), STORAGE("Сховище ВЯП"), PERIMETER("Периметр СЗЗ"), SETTLEMENT("Зона спостереження")
}

/** Пост радіаційного контролю. */
data class MonitoringPost(val id: String, val name: String, val type: PostType, val distanceKm: Double)

enum class UnitStatus(val title: String) { RUNNING("В роботі"), REDUCED("Знижена потужність"), OUTAGE("Планово-попереджувальний ремонт") }

/** Енергоблок станції. */
data class PowerUnit(val number: Int, val nominalMw: Int = 1000) {
    val name get() = "Енергоблок №$number"
}

/** Поточний стан енергоблока (технологічні показники). */
data class UnitState(
    val unit: PowerUnit,
    val powerMw: Double,
    val coolantTempC: Double,
    val pressureMpa: Double,
    val status: UnitStatus
) {
    val loadPercent get() = powerMw / unit.nominalMw * 100
}

/** Одне вимірювання поста ПРК. */
data class DoseReading(val timeMillis: Long, val postId: String, val doseRate: Double) {
    val level get() = RadiationLevel.of(doseRate)
}

/** Довідник об'єктів станції. */
object NppCatalog {
    val units = (1..4).map { PowerUnit(it) }
    val posts = listOf(
        MonitoringPost("P1", "ПРК-1 Енергоблок №1", PostType.UNIT, 0.2),
        MonitoringPost("P2", "ПРК-2 Енергоблок №2", PostType.UNIT, 0.3),
        MonitoringPost("P3", "ПРК-3 Енергоблок №3", PostType.UNIT, 0.4),
        MonitoringPost("P4", "ПРК-4 Енергоблок №4", PostType.UNIT, 0.5),
        MonitoringPost("S1", "ПРК-5 Сховище ВЯП", PostType.STORAGE, 1.1),
        MonitoringPost("Z1", "ПРК-6 СЗЗ, північ", PostType.PERIMETER, 2.5),
        MonitoringPost("Z2", "ПРК-7 СЗЗ, південь", PostType.PERIMETER, 2.8),
        MonitoringPost("T1", "ПРК-8 Зона спостереження", PostType.SETTLEMENT, 9.0)
    )
    fun post(id: String) = posts.firstOrNull { it.id == id }
}

/** Часова зона і форматування дат, спільні для всіх модулів. */
object NppTime {
    val zone: ZoneId = ZoneId.of("Europe/Kyiv")
    /** Початок демонстраційного періоду (фіксований, щоб скриншоти й тести були відтворюваними). */
    val DEMO_START: Long = LocalDateTime.of(2026, 12, 1, 0, 0).atZone(zone).toInstant().toEpochMilli()
    const val HOUR = 3_600_000L
    const val DAY = 24 * HOUR
    private val dt = DateTimeFormatter.ofPattern("dd.MM.yyyy HH:mm")
    private val d = DateTimeFormatter.ofPattern("dd.MM")
    private val t = DateTimeFormatter.ofPattern("HH:mm")
    fun dateTime(ms: Long): String = dt.format(Instant.ofEpochMilli(ms).atZone(zone))
    fun date(ms: Long): String = d.format(Instant.ofEpochMilli(ms).atZone(zone))
    fun time(ms: Long): String = t.format(Instant.ofEpochMilli(ms).atZone(zone))
    fun parse(text: String): Long? = runCatching {
        LocalDateTime.parse(text.trim(), dt).atZone(zone).toInstant().toEpochMilli()
    }.getOrNull()
}
