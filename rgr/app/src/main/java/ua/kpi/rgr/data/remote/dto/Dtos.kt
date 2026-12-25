package ua.kpi.rgr.data.remote.dto

import com.google.gson.annotations.SerializedName

/** DTO REST API мережі ПРК (формат JSON сервера). */
data class PostDto(
    @SerializedName("id") val id: String?,
    @SerializedName("name") val name: String?,
    @SerializedName("type") val type: String?,
    @SerializedName("x_km") val xKm: Double?,
    @SerializedName("y_km") val yKm: Double?,
    @SerializedName("lat") val lat: Double?,
    @SerializedName("lon") val lon: Double?
)

data class ReadingDto(
    @SerializedName("post_id") val postId: String?,
    @SerializedName("time") val timeMillis: Long?,
    @SerializedName("dose_usv_h") val doseRate: Double?,
    @SerializedName("source") val source: String? = "AUTO",
    @SerializedName("note") val note: String? = null
)

data class ReadingsPage(
    @SerializedName("server_time") val serverTime: Long?,
    @SerializedName("readings") val readings: List<ReadingDto>?
)

data class ErrorDto(@SerializedName("error") val error: String?, @SerializedName("message") val message: String?)

/** Відповідь Open-Meteo: погодинні масиви з однаковими індексами. */
data class OpenMeteoResponse(
    @SerializedName("hourly") val hourly: Hourly?
) {
    data class Hourly(
        @SerializedName("time") val time: List<Long>?,
        @SerializedName("temperature_2m") val temperature: List<Double?>?,
        @SerializedName("wind_speed_10m") val windSpeed: List<Double?>?,
        @SerializedName("wind_direction_10m") val windDirection: List<Double?>?,
        @SerializedName("precipitation") val precipitation: List<Double?>?
    )
}
