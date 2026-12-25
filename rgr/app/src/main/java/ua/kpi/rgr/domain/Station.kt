package ua.kpi.rgr.domain

import java.time.Instant
import java.time.LocalDateTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import kotlin.math.PI
import kotlin.math.cos

/** Довідник умовної станції: центр майданчика, пости ПРК, енергоблоки. */
object Station {
    const val NAME = "Умовна АЕС (варіант 4)"
    val CENTER = GeoPos(49.050, 31.400)
    /** Радіус санітарно-захисної зони і зони спостереження, км (умовні). */
    const val SPZ_KM = 2.5
    const val OBSERVATION_KM = 10.0

    /** Перетворення зміщення (км) від центру станції в географічні координати. */
    fun toGeo(xKm: Double, yKm: Double) = GeoPos(
        CENTER.lat + yKm / 111.32,
        CENTER.lon + xKm / (111.32 * cos(CENTER.lat * PI / 180))
    )

    private fun post(id: String, name: String, type: PostType, x: Double, y: Double) = Post(id, name, type, x, y, toGeo(x, y))

    val posts: List<Post> = listOf(
        post("P1", "ПРК-1 Енергоблок №1", PostType.UNIT, -0.35, 0.15),
        post("P2", "ПРК-2 Енергоблок №2", PostType.UNIT, -0.10, 0.25),
        post("P3", "ПРК-3 Енергоблок №3", PostType.UNIT, 0.15, 0.25),
        post("P4", "ПРК-4 Енергоблок №4", PostType.UNIT, 0.40, 0.15),
        post("S1", "ПРК-5 Сховище ВЯП", PostType.STORAGE, 0.9, -0.7),
        post("Z1", "ПРК-6 СЗЗ, північ", PostType.PERIMETER, 0.4, 2.4),
        post("Z2", "ПРК-7 СЗЗ, південний схід", PostType.PERIMETER, 1.9, -1.6),
        post("T1", "ПРК-8 Смт Світанок", PostType.SETTLEMENT, -6.2, 5.1)
    )

    fun post(id: String): Post? = posts.firstOrNull { it.id == id }

    val units = listOf(
        PowerUnit(1, UnitStatus.RUNNING, 992.0), PowerUnit(2, UnitStatus.RUNNING, 987.0),
        PowerUnit(3, UnitStatus.OUTAGE, 0.0), PowerUnit(4, UnitStatus.REDUCED, 745.0)
    )
}

/** Форматування часу (зона Europe/Kyiv). */
object Time {
    const val MINUTE = 60_000L
    const val HOUR = 60 * MINUTE
    const val DAY = 24 * HOUR
    val zone: ZoneId = ZoneId.of("Europe/Kyiv")
    private val dt = DateTimeFormatter.ofPattern("dd.MM.yyyy HH:mm")
    private val d = DateTimeFormatter.ofPattern("dd.MM")
    private val t = DateTimeFormatter.ofPattern("HH:mm")
    fun dateTime(ms: Long): String = dt.format(Instant.ofEpochMilli(ms).atZone(zone))
    fun date(ms: Long): String = d.format(Instant.ofEpochMilli(ms).atZone(zone))
    fun time(ms: Long): String = t.format(Instant.ofEpochMilli(ms).atZone(zone))
    fun parse(text: String): Long? = runCatching { LocalDateTime.parse(text.trim(), dt).atZone(zone).toInstant().toEpochMilli() }.getOrNull()
    fun of(y: Int, m: Int, d: Int, h: Int, min: Int = 0): Long = LocalDateTime.of(y, m, d, h, min).atZone(zone).toInstant().toEpochMilli()
    fun floorHour(ms: Long) = ms - Math.floorMod(ms, HOUR)
}
