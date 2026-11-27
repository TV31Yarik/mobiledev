package ua.kpi.practical_12.data

import ua.kpi.network.api.StationDto
import ua.kpi.network.api.WindStationApi
import ua.kpi.practical_12.errors.AppError
import ua.kpi.practical_12.errors.ErrorHandler
import ua.kpi.practical_12.errors.asThrowable

/**
 * Репозиторій ПЗ12: перед кожним запитом перевіряє підключення і вхідні дані,
 * а всі виклики API виконує через централізований ErrorHandler.
 */
class StationDataRepository(
    private val api: WindStationApi,
    private val monitor: NetworkMonitor,
    val errors: ErrorHandler
) {
    /** Перевірка введеного номера станції (некоректне введення — теж помилка для користувача). */
    fun validateId(text: String): AppError? {
        val id = text.trim().toIntOrNull() ?: return AppError.InvalidInput("Номер станції має бути цілим числом")
        return if (id !in 1..99) AppError.InvalidInput("Номер станції — від 1 до 99") else null
    }

    private fun offline(source: String): Result<Nothing>? =
        if (!monitor.isOnline()) {
            errors.logger.log(source, AppError.NoConnection)
            Result.failure(AppError.NoConnection.asThrowable())
        } else null

    /** Одна станція за номером (базовий рівень). */
    suspend fun station(idText: String): Result<StationDto> {
        validateId(idText)?.let { errors.logger.log("введення", it); return Result.failure(it.asThrowable()) }
        offline("GET /stations/$idText")?.let { return it }
        return errors.call("GET /stations/$idText") { api.station(idText.trim().toInt()) }
    }

    /** Усі станції; з повторами для тимчасових помилок (просунутий рівень, ДЗ). */
    suspend fun stations(retry: Boolean, onAttempt: (Int) -> Unit = {}, baseDelayMs: Long = 1000): Result<List<StationDto>> {
        offline("GET /stations")?.let { return it }
        return errors.call("GET /stations", maxAttempts = if (retry) 3 else 1, baseDelayMs = baseDelayMs, onAttempt = onAttempt) { api.stations() }
    }
}
