package ua.kpi.rgr.domain

/**
 * Предметна область (варіант 4 — АЕС з радіаційним моніторингом).
 * Умовна АЕС: 4 енергоблоки ВВЕР-1000 і мережа постів радіаційного контролю (ПРК),
 * які щогодини вимірюють потужність еквівалентної дози гамма-випромінювання, мкЗв/год.
 */

/** Рівень радіаційного фону. Пороги умовні (налаштування застосунку), не нормативні. */
enum class RadiationLevel(val title: String) {
    NORMAL("Норма"), ELEVATED("Підвищений"), ALARM("Небезпечний");

    companion object {
        fun of(dose: Double): RadiationLevel = when {
            dose >= RadiationNorms.ALARM_FROM -> ALARM
            dose >= RadiationNorms.ELEVATED_FROM -> ELEVATED
            else -> NORMAL
        }
    }
}

object RadiationNorms {
    const val BACKGROUND = 0.12      // типовий природний фон, мкЗв/год
    const val ELEVATED_FROM = 0.30   // підвищений рівень
    const val ALARM_FROM = 1.20      // небезпечний рівень (тривога)
    const val SENSOR_MAX = 100.0     // верхня межа шкали дозиметра поста
}

enum class PostType(val title: String) {
    UNIT("Енергоблок"), STORAGE("Сховище ВЯП"), PERIMETER("Периметр СЗЗ"), SETTLEMENT("Зона спостереження")
}

/** Пост радіаційного контролю. Координати — у км від центру станції (x — схід, y — північ) і географічні. */
data class Post(
    val id: String,
    val name: String,
    val type: PostType,
    val xKm: Double,
    val yKm: Double,
    val pos: GeoPos
) {
    val distanceKm: Double get() = kotlin.math.hypot(xKm, yKm)
}

data class GeoPos(val lat: Double, val lon: Double)

enum class ReadingSource { AUTO, MANUAL }

/** Одне вимірювання. */
data class DoseReading(
    val postId: String,
    val timeMillis: Long,
    val doseRate: Double,
    val source: ReadingSource = ReadingSource.AUTO,
    val note: String = "",
    val synced: Boolean = true
) {
    val level: RadiationLevel get() = RadiationLevel.of(doseRate)
}

/** Подія тривоги — фіксується при переході поста на вищий рівень. */
data class Alarm(
    val id: Long,
    val postId: String,
    val timeMillis: Long,
    val level: RadiationLevel,
    val doseRate: Double,
    val acknowledged: Boolean
)

enum class UnitStatus(val title: String) { RUNNING("В роботі"), REDUCED("Знижена потужність"), OUTAGE("ППР") }

data class PowerUnit(val number: Int, val status: UnitStatus, val powerMw: Double) {
    val name get() = "Енергоблок №$number"
}

/** Погода на майданчику станції (Open-Meteo). Напрямок вітру — звідки дме, градуси. */
data class Weather(
    val timeMillis: Long,
    val temperatureC: Double,
    val windSpeedMs: Double,
    val windFromDeg: Double,
    val precipitationMm: Double,
    val fetchedAt: Long,
    val fromCache: Boolean = false
)

enum class AttachmentType(val title: String, val ext: String, val mime: String) {
    PHOTO("Фото", "jpg", "image/jpeg"),
    PDF("PDF", "pdf", "application/pdf"),
    DOCX("DOCX", "docx", "application/vnd.openxmlformats-officedocument.wordprocessingml.document")
}

data class Attachment(
    val id: Long,
    val postId: String,
    val title: String,
    val fileName: String,
    val type: AttachmentType,
    val addedAt: Long,
    val sizeBytes: Long
)

/** Джерело часу: у застосунку — системний годинник, у тестах — фіксований. */
fun interface Clock { fun now(): Long }
