package ua.kpi.sensors

import kotlin.math.sqrt

/**
 * Типи датчиків, з якими працює застосунок.
 * Апаратні сенсори телефону читаються через SensorManager, а температура,
 * напруга і струм — з контролера батареї (BatteryManager): це реальні
 * кіберфізичні показники «енергетичного об'єкта» — акумулятора телефону.
 * @property range діапазон фізично можливих значень (для перевірки коректності)
 */
enum class SensorKind(val title: String, val unit: String, val axes: Int, val range: ClosedFloatingPointRange<Float>, val description: String) {
    ACCELEROMETER("Акселерометр", "м/с²", 3, -80f..80f, "Прискорення по осях X, Y, Z (вібрація, нахил)"),
    GYROSCOPE("Гіроскоп", "рад/с", 3, -35f..35f, "Кутова швидкість обертання"),
    LIGHT("Освітленість", "лк", 1, 0f..150_000f, "Рівень освітлення (для СЕС — інсоляція)"),
    MAGNETOMETER("Магнітометр", "мкТл", 3, -2000f..2000f, "Магнітне поле Землі (компас)"),
    BATTERY_TEMPERATURE("Температура батареї", "°C", 1, -40f..100f, "Нагрів акумулятора, як нагрів обладнання"),
    BATTERY_VOLTAGE("Напруга батареї", "В", 1, 2.5f..5f, "Напруга на акумуляторі"),
    BATTERY_CURRENT("Струм батареї", "мА", 1, -10_000f..10_000f, "Струм заряду (+) / розряду (−)");

    val isBattery: Boolean get() = name.startsWith("BATTERY")
}

/** Одне вимірювання сенсора. */
data class SensorSample(val kind: SensorKind, val values: List<Float>, val timeMs: Long) {
    /** Модуль вектора (для 3-осьових) або саме значення. */
    val magnitude: Float get() = if (values.size == 1) values[0] else sqrt(values.fold(0f) { a, v -> a + v * v })
}

/** Перевірка коректності: значення скінченні та в межах фізично можливого діапазону. */
object SensorValidator {
    fun isValid(s: SensorSample): Boolean =
        s.values.size == s.kind.axes && s.values.all { it.isFinite() && it in s.kind.range }
}

/** Обмежений буфер історії вимірювань для графіків. */
fun <T> List<T>.appendLimited(item: T, max: Int = 60): List<T> = (this + item).takeLast(max)
