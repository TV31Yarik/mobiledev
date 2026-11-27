package ua.kpi.network.api

import retrofit2.http.GET
import retrofit2.http.Query

/**
 * Публічне API Open-Meteo (без ключа): погодинний прогноз швидкості вітру
 * на висоті 80 м (≈ висота маточини турбіни), напрямку вітру й температури.
 * Приклад: GET https://api.open-meteo.com/v1/forecast?latitude=46.6&longitude=32.6
 *          &hourly=wind_speed_80m,wind_direction_80m,temperature_2m&wind_speed_unit=ms
 */
interface OpenMeteoApi {
    @GET("v1/forecast")
    suspend fun forecast(
        @Query("latitude") latitude: Double,
        @Query("longitude") longitude: Double,
        @Query("hourly") hourly: String = "wind_speed_80m,wind_direction_80m,temperature_2m",
        @Query("wind_speed_unit") windSpeedUnit: String = "ms",
        @Query("forecast_days") days: Int = 2,
        @Query("timezone") timezone: String = "auto"
    ): OpenMeteoResponse
}
