package ua.kpi.rgr.domain

import kotlin.math.PI
import kotlin.math.max
import kotlin.math.sin

/**
 * Модель показів мережі ПРК, яку використовує тестовий сервер. Потужність дози поста
 * залежить лише від посту й години, тому сервер, тести та скриншоти отримують однакові дані.
 * Складові: природний фон за типом поста, добовий цикл (радон), детермінований шум і
 * короткочасне «підвищення» на сховищі ВЯП раз на 3 доби (для демонстрації тривог).
 */
object ReadingGenerator {
    private val base = mapOf(PostType.UNIT to 0.16, PostType.STORAGE to 0.21, PostType.PERIMETER to 0.13, PostType.SETTLEMENT to 0.11)

    /** Детермінований «шум» у межах ±1 для пари (пост, година). */
    private fun noise(postId: String, hour: Long): Double {
        var h = (postId.hashCode().toLong() * 31 + hour) * 2654435761L
        h = h xor (h ushr 29)
        return ((h and 0xFFFF).toDouble() / 0xFFFF) * 2 - 1
    }

    fun dose(post: Post, hourStart: Long): Double {
        val hour = Math.floorDiv(hourStart, Time.HOUR)
        val localHour = java.time.Instant.ofEpochMilli(hourStart).atZone(Time.zone).hour
        var v = base.getValue(post.type) + 0.015 * sin(2 * PI * ((localHour + 6) % 24) / 24.0) + 0.012 * noise(post.id, hour)
        if (post.type == PostType.STORAGE) {
            val dayIndex = Math.floorDiv(hourStart + 2 * Time.HOUR, Time.DAY)   // доба за київським часом (зимовий UTC+2)
            if (Math.floorMod(dayIndex, 3L) == 1L && localHour in 14..18) v += 1.1 * sin(PI * (localHour - 14 + 0.5) / 5)
        }
        return Math.round(max(0.05, v) * 1000) / 1000.0
    }

    /** Усі погодинні виміри в інтервалі (from, to]. */
    fun readings(fromExclusive: Long, toInclusive: Long, posts: List<Post> = Station.posts): List<DoseReading> {
        val out = mutableListOf<DoseReading>()
        var t = Time.floorHour(fromExclusive) + Time.HOUR
        while (t <= toInclusive) {
            posts.forEach { p -> out += DoseReading(p.id, t, dose(p, t)) }
            t += Time.HOUR
        }
        return out
    }
}
