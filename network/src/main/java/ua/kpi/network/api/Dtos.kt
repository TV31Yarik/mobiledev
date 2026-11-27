package ua.kpi.network.api

import com.google.gson.annotations.SerializedName

/*
 * DTO (Data Transfer Objects) — класи, у які Gson перетворює JSON-відповіді.
 * Імена полів збігаються з ключами JSON або задаються через @SerializedName.
 * Поля, які сервер може не надіслати, оголошено nullable: Gson не перевіряє
 * Kotlin-null-безпеку, тому дані додатково валідуються після отримання.
 */

// ---------- API станції (mock-сервер) ----------

/** Станція з вкладеними об'єктами: координати та масив турбін. */
data class StationDto(
    val id: Int,
    val name: String?,
    val region: String?,
    val location: LocationDto?,
    val turbines: List<TurbineDto>?
)

data class LocationDto(val lat: Double, val lon: Double)

data class TurbineDto(
    val id: Int,
    val model: String?,
    @SerializedName("rated_power_kw") val ratedPowerKw: Double,
    @SerializedName("hub_height_m") val hubHeightM: Double,
    val status: String?
)

/** Завдання технічного обслуговування турбіни (CRUD-ресурс /tasks). */
data class TaskDto(
    val id: Long = 0,
    val turbine: String,
    val title: String,
    val priority: Int,       // 1 — високий, 2 — середній, 3 — низький
    val status: String,      // open | in_progress | done
    val hours: Double,       // планові трудовитрати, год
    @SerializedName("updated_at") val updatedAt: Long = 0
)

// ---------- Автентифікація ----------

data class LoginRequest(
    val login: String,
    val password: String,
    /** Час життя токена, с (для демонстрації завершення терміну дії). */
    @SerializedName("ttl_seconds") val ttlSeconds: Long = 3600
)

data class LoginResponse(
    val token: String,
    val role: String,
    val name: String,
    @SerializedName("expires_at") val expiresAt: Long
)

/** Захищений ресурс: добовий звіт станції (лише з дійсним токеном). */
data class SecureReportDto(
    @SerializedName("generated_at") val generatedAt: Long,
    @SerializedName("station_name") val stationName: String,
    @SerializedName("energy_today_mwh") val energyTodayMwh: Double,
    @SerializedName("availability_percent") val availabilityPercent: Double,
    val alarms: List<String>,
    @SerializedName("requested_by") val requestedBy: String
)

/** Відповідь адміністративного ресурсу (лише роль admin). */
data class AdminActionDto(val message: String, val turbine: Int)

/** Тіло помилки, яке повертає сервер. */
data class ErrorDto(val error: String?, val message: String?)

// ---------- Open-Meteo (публічне API прогнозу погоди) ----------

/**
 * Відповідь https://api.open-meteo.com/v1/forecast — вкладений об'єкт hourly
 * з паралельними масивами: time[i] відповідає windSpeed80m[i] тощо.
 */
data class OpenMeteoResponse(
    val latitude: Double?,
    val longitude: Double?,
    val timezone: String?,
    @SerializedName("hourly_units") val hourlyUnits: Map<String, String>?,
    val hourly: HourlyDto?
)

data class HourlyDto(
    val time: List<String>?,
    @SerializedName("wind_speed_80m") val windSpeed80m: List<Double?>?,
    @SerializedName("wind_direction_80m") val windDirection80m: List<Double?>?,
    @SerializedName("temperature_2m") val temperature2m: List<Double?>?
)
