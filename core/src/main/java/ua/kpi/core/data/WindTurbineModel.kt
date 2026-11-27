package ua.kpi.core.data

import kotlin.math.pow

/**
 * Спрощена модель вітрової турбіни (робоча характеристика P(v)).
 * Використовується в кількох практичних заняттях, тому винесена у спільний модуль.
 *
 * - нижче швидкості ввімкнення (cut-in) турбіна не генерує;
 * - між cut-in і номінальною швидкістю потужність зростає ~ v³;
 * - між номінальною швидкістю і швидкістю вимкнення (cut-out) — номінальна потужність;
 * - вище cut-out турбіна зупиняється для захисту від пошкоджень.
 */
object WindTurbineModel {
    const val CUT_IN_SPEED = 3.0      // м/с
    const val RATED_SPEED = 12.0      // м/с
    const val CUT_OUT_SPEED = 25.0    // м/с
    const val RATED_POWER_KW = 2500.0 // кВт (турбіна 2,5 МВт)

    /** Потужність однієї турбіни, кВт, для швидкості вітру [windSpeed] (м/с). */
    fun powerKw(windSpeed: Double): Double = when {
        windSpeed < CUT_IN_SPEED -> 0.0
        windSpeed < RATED_SPEED -> {
            val ratio = (windSpeed - CUT_IN_SPEED) / (RATED_SPEED - CUT_IN_SPEED)
            RATED_POWER_KW * ratio.pow(3)
        }
        windSpeed <= CUT_OUT_SPEED -> RATED_POWER_KW
        else -> 0.0
    }

    /** Коефіцієнт використання встановленої потужності, % (0..100). */
    fun loadPercent(powerKw: Double): Double = powerKw / RATED_POWER_KW * 100.0

    /** Текстовий стан турбіни для заданої швидкості вітру. */
    fun status(windSpeed: Double): String = when {
        windSpeed < CUT_IN_SPEED -> "Штиль — турбіна не працює"
        windSpeed < RATED_SPEED -> "Часткове навантаження"
        windSpeed <= CUT_OUT_SPEED -> "Номінальна потужність"
        else -> "Шторм — аварійна зупинка"
    }
}
