package ua.kpi.rgr.data.remote

import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.POST
import retrofit2.http.Query
import ua.kpi.rgr.data.remote.dto.OpenMeteoResponse
import ua.kpi.rgr.data.remote.dto.PostDto
import ua.kpi.rgr.data.remote.dto.ReadingDto
import ua.kpi.rgr.data.remote.dto.ReadingsPage

/** REST API мережі постів радіаційного контролю. */
interface PrkApi {
    @GET("posts")
    suspend fun posts(): List<PostDto>

    /** Виміри, новіші за [since] (мс від епохи). */
    @GET("readings")
    suspend fun readings(@Query("since") since: Long): ReadingsPage

    /** Передача ручного виміру (переносним дозиметром) на сервер. */
    @POST("readings")
    suspend fun upload(@Body reading: ReadingDto): ReadingDto
}

/**
 * Публічне API Open-Meteo (без ключа). Приклад:
 * GET https://api.open-meteo.com/v1/forecast?latitude=49.05&longitude=31.4
 *     &hourly=temperature_2m,wind_speed_10m,wind_direction_10m,precipitation&timeformat=unixtime
 */
interface OpenMeteoApi {
    @GET("v1/forecast")
    suspend fun forecast(
        @Query("latitude") lat: Double,
        @Query("longitude") lon: Double,
        @Query("hourly") hourly: String = "temperature_2m,wind_speed_10m,wind_direction_10m,precipitation",
        @Query("wind_speed_unit") windUnit: String = "ms",
        @Query("timeformat") timeFormat: String = "unixtime",
        @Query("past_days") pastDays: Int = 1,
        @Query("forecast_days") days: Int = 1
    ): OpenMeteoResponse
}
