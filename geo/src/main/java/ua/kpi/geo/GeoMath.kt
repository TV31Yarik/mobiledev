package ua.kpi.geo

import kotlin.math.asin
import kotlin.math.cos
import kotlin.math.pow
import kotlin.math.sin
import kotlin.math.sqrt

/** Відстань між двома точками за формулою гаверсинусів, км. */
fun distanceKm(a: GeoPos, b: GeoPos): Double {
    val r = 6371.0
    val dLat = Math.toRadians(b.lat - a.lat)
    val dLon = Math.toRadians(b.lon - a.lon)
    val h = sin(dLat / 2).pow(2) + cos(Math.toRadians(a.lat)) * cos(Math.toRadians(b.lat)) * sin(dLon / 2).pow(2)
    return 2 * r * asin(sqrt(h))
}

/** Спрощений контур України (довгота, широта) для офлайн-схеми мапи. */
internal val UKRAINE_OUTLINE: List<Pair<Double, Double>> = listOf(
    22.15 to 48.40, 22.70 to 49.05, 22.65 to 49.55, 23.50 to 50.40, 24.10 to 50.85, 23.65 to 51.50,
    24.40 to 51.90, 25.80 to 51.92, 27.20 to 51.65, 28.70 to 51.45, 30.20 to 51.50, 30.55 to 51.25,
    31.30 to 51.85, 32.20 to 52.10, 33.20 to 52.35, 34.10 to 51.70, 34.40 to 51.25, 35.40 to 50.60,
    36.10 to 50.40, 37.40 to 50.40, 38.05 to 49.90, 40.10 to 49.60, 39.80 to 48.90, 40.05 to 48.30,
    39.70 to 47.85, 38.20 to 47.10, 37.30 to 46.95, 36.70 to 46.70, 35.30 to 46.30, 34.95 to 46.10,
    35.45 to 45.80, 36.60 to 45.40, 35.40 to 45.05, 34.40 to 44.55, 33.60 to 44.50, 32.50 to 45.40,
    33.60 to 46.10, 32.00 to 46.50, 31.50 to 46.60, 30.80 to 46.45, 30.20 to 45.80, 29.70 to 45.30,
    28.25 to 45.50, 28.95 to 46.45, 30.10 to 46.40, 29.60 to 46.95, 29.60 to 47.40, 29.20 to 47.95,
    28.20 to 48.20, 27.60 to 48.50, 26.60 to 48.30, 25.00 to 47.90, 24.00 to 47.98, 22.90 to 47.95
)

/** Обласні центри — орієнтири на схемі. */
internal val CITIES: List<Pair<String, GeoPos>> = listOf(
    "Київ" to GeoPos(50.45, 30.52), "Львів" to GeoPos(49.84, 24.03), "Одеса" to GeoPos(46.48, 30.72),
    "Харків" to GeoPos(49.99, 36.23), "Дніпро" to GeoPos(48.46, 35.05), "Запоріжжя" to GeoPos(47.84, 35.14)
)
