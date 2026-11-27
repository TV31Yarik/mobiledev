package ua.kpi.practical_3.data

import ua.kpi.core.data.WindTurbineModel

/**
 * Режими погодних умов для ВЕС. Кожен режим має типову швидкість вітру
 * та коментар для оператора.
 */
enum class WindMode(val title: String, val windSpeed: Double, val comment: String) {
    CALM("Штиль", 2.0, "Вітру недостатньо, турбіни зупинені"),
    MODERATE("Помірний", 8.0, "Турбіни працюють із частковим навантаженням"),
    STRONG("Сильний", 14.0, "Номінальна потужність, оптимальний режим"),
    STORM("Шторм", 27.0, "Перевищено швидкість вимкнення — аварійна зупинка")
}

/** Потужність станції (МВт) для режиму [mode] і кількості турбін [turbines]. */
fun forecastPowerMw(mode: WindMode, turbines: Int): Double =
    WindTurbineModel.powerKw(mode.windSpeed) * turbines / 1000.0
