package ua.kpi.network.api

import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.DELETE
import retrofit2.http.GET
import retrofit2.http.POST
import retrofit2.http.PUT
import retrofit2.http.Path

/**
 * Опис REST API диспетчерської ВЕС для Retrofit. Retrofit генерує реалізацію
 * інтерфейсу: кожен метод — HTTP-запит, відповідь перетворюється Gson у DTO.
 * suspend-функції виконуються в корутинах; при коді відповіді не 2xx
 * Retrofit кидає HttpException (його обробляє код, що викликає).
 */
interface WindStationApi {
    @GET("stations")
    suspend fun stations(): List<StationDto>

    @GET("stations/{id}")
    suspend fun station(@Path("id") id: Int): StationDto

    @GET("tasks")
    suspend fun tasks(): List<TaskDto>

    @POST("tasks")
    suspend fun createTask(@Body task: TaskDto): TaskDto

    @PUT("tasks/{id}")
    suspend fun updateTask(@Path("id") id: Long, @Body task: TaskDto): TaskDto

    @DELETE("tasks/{id}")
    suspend fun deleteTask(@Path("id") id: Long): Response<Void>

    @POST("auth/login")
    suspend fun login(@Body request: LoginRequest): LoginResponse

    /** Захищений ресурс: потрібен заголовок Authorization: Bearer <token>. */
    @GET("secure/report")
    suspend fun secureReport(): SecureReportDto

    /** Адміністративна дія: потрібна роль admin у токені. */
    @POST("admin/turbines/{id}/stop")
    suspend fun stopTurbine(@Path("id") id: Int): AdminActionDto
}
