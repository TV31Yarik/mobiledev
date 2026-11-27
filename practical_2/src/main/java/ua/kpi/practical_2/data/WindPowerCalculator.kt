package ua.kpi.practical_2.data

import kotlin.math.pow

/**
 * Клас бізнес-логіки ВЕС. Не залежить від UI, тому його можна
 * повторно використовувати та покривати unit-тестами.
 */
class WindPowerCalculator {

    companion object {
        const val BETZ_LIMIT = 0.593            // теоретичний максимум Cp (межа Беца)
        const val HOUSEHOLD_DAILY_KWH = 8.0     // середнє добове споживання домогосподарства
    }

    /**
     * Перетворює рядки з полів вводу у [WindParameters] і перевіряє їх.
     * @return параметри або null разом із текстом помилки
     */
    fun parse(
        windSpeed: String,
        rotorDiameter: String,
        cp: String,
        turbineCount: String = "1",
        hours: String = "24"
    ): Pair<WindParameters?, String?> {
        val v = windSpeed.toNumber() ?: return null to "Некоректна швидкість вітру"
        val d = rotorDiameter.toNumber() ?: return null to "Некоректний діаметр ротора"
        val c = cp.toNumber() ?: return null to "Некоректний коефіцієнт Cp"
        val n = turbineCount.trim().toIntOrNull() ?: return null to "Некоректна кількість турбін"
        val t = hours.toNumber() ?: return null to "Некоректна тривалість"
        return when {
            v < 0 || v > 40 -> null to "Швидкість вітру має бути в межах 0–40 м/с"
            d <= 0 || d > 250 -> null to "Діаметр ротора має бути в межах 1–250 м"
            c <= 0 || c > BETZ_LIMIT -> null to "Cp має бути в межах 0–0,593 (межа Беца)"
            n <= 0 -> null to "Кількість турбін має бути більше 0"
            t <= 0 || t > 8760 -> null to "Тривалість має бути в межах 1–8760 год"
            else -> WindParameters(v, d, c, turbineCount = n, hours = t) to null
        }
    }

    /** Повний розрахунок: потужність турбіни, станції, енергія та кількість домогосподарств. */
    fun calculate(p: WindParameters): WindResult {
        val area = sweptArea(p.rotorDiameter)
        val turbineKw = 0.5 * p.airDensity * area * p.windSpeed.pow(3) * p.powerCoefficient / 1000.0
        val stationMw = turbineKw * p.turbineCount / 1000.0
        val energyMwh = stationMw * p.hours
        val households = (energyMwh * 1000.0 / (HOUSEHOLD_DAILY_KWH * p.hours / 24.0)).toInt()
        return WindResult(area, turbineKw, stationMw, energyMwh, households)
    }

    /** Точки графіка P(v) для швидкостей 0..maxSpeed — для візуалізації. */
    fun powerCurve(p: WindParameters, maxSpeed: Int = 20): List<Pair<Float, Float>> =
        (0..maxSpeed).map { v -> v.toFloat() to calculate(p.copy(windSpeed = v.toDouble())).turbinePowerKw.toFloat() }

    private fun String.toNumber(): Double? = trim().replace(',', '.').toDoubleOrNull()
}
