package ua.kpi.practical_5.data

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import ua.kpi.core.data.WindTurbineModel

/**
 * Бізнес-логіка просунутого рівня: стан користувача й налаштування станції.
 * Поля — Compose State, тому будь-який екран, що їх читає, оновлюється автоматично.
 * Один екземпляр створюється на рівні NavHost і передається екранам.
 */
class StationState {
    var operatorName by mutableStateOf("Черговий оператор")
    var isOnShift by mutableStateOf(true)
    var turbineCount by mutableIntStateOf(20)
    var showInMegawatts by mutableStateOf(true)
    var lastWindSpeed by mutableStateOf(9.0)

    /** Потужність станції у кВт для останньої відомої швидкості вітру. */
    val stationPowerKw: Double
        get() = WindTurbineModel.powerKw(lastWindSpeed) * turbineCount

    /** Потужність, відформатована відповідно до налаштувань одиниць. */
    fun formattedPower(): String =
        if (showInMegawatts) "%.2f МВт".format(stationPowerKw / 1000) else "%.0f кВт".format(stationPowerKw)
}

/** Прогноз потужності однієї турбіни, кВт (для екранів середнього рівня). */
fun forecastTurbineKw(speed: Float): Double = WindTurbineModel.powerKw(speed.toDouble())
