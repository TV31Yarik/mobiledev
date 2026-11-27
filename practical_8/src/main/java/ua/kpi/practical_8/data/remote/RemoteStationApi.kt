package ua.kpi.practical_8.data.remote

import kotlinx.coroutines.delay
import kotlin.math.sin
import ua.kpi.core.data.WindTurbineModel
import ua.kpi.practical_8.data.local.Measurement
import ua.kpi.practical_8.data.local.Turbine

/** Дані, які повертає «сервер» диспетчерської. */
data class StationSnapshot(val turbines: List<Turbine>, val measurements: List<Measurement>)

/**
 * Віддалене джерело даних (імітація REST API диспетчерської ВЕС).
 * Затримка імітує мережу, прапорець online — збій з'єднання.
 */
class RemoteStationApi(var online: Boolean = true) {

    suspend fun fetchStation(now: Long): StationSnapshot {
        delay(1200)
        if (!online) throw java.io.IOException("Сервер диспетчерської недоступний")
        return generateSnapshot(now)
    }

    companion object {
        /** Детерміновані дані станції: 9 турбін у 3 секторах, по 24 погодинних вимірювання. */
        fun generateSnapshot(now: Long): StationSnapshot {
        val sectors = listOf("А", "Б", "В")
        val turbines = (1..9).map { i ->
            Turbine(id = i.toLong(), name = "Турбіна №$i", sector = sectors[(i - 1) / 3], ratedPowerKw = 2500.0, updatedAt = now)
        }
        // 24 погодинні вимірювання на турбіну; сектори мають різну «вітровість»
        val measurements = turbines.flatMap { t ->
            val base = when (t.sector) { "А" -> 10.5; "Б" -> 8.0; else -> 6.5 }
            (0 until 24).map { h ->
                val v = (base + 3 * sin((h + t.id) / 24.0 * 2 * Math.PI)).coerceAtLeast(0.0)
                Measurement(turbineId = t.id, windSpeed = v, powerKw = WindTurbineModel.powerKw(v), hours = 1.0,
                    timestamp = now - (24 - h) * 3_600_000L)
            }
        }
        return StationSnapshot(turbines, measurements)
    }
}
}
