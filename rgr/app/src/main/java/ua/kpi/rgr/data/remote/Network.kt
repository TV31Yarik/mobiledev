package ua.kpi.rgr.data.remote

import com.google.gson.JsonParseException
import java.io.IOException
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.delay
import okhttp3.Interceptor
import okhttp3.OkHttpClient
import retrofit2.HttpException
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory

/** Помилки мережевого шару, зрозумілі користувачу. */
sealed class AppError(val message: String) {
    object Offline : AppError("Немає з'єднання з сервером — показано збережені дані")
    class Http(val code: Int) : AppError(when (code) {
        in 500..599 -> "Сервер тимчасово недоступний ($code)"
        404 -> "Ресурс не знайдено (404)"
        422 -> "Сервер відхилив дані (422)"
        else -> "Помилка запиту ($code)"
    })
    object Parse : AppError("Сервер повернув некоректні дані")
    class Unknown(cause: Throwable) : AppError("Невідома помилка: ${cause.javaClass.simpleName}")

    companion object {
        fun from(e: Throwable): AppError = when (e) {
            is HttpException -> Http(e.code())
            is JsonParseException -> Parse
            is IllegalStateException -> if (e.cause is JsonParseException || e.message?.contains("JSON", true) == true) Parse else Unknown(e)
            is IOException -> if (e.message?.contains("JSON", true) == true || e is java.io.EOFException) Parse else Offline
            else -> Unknown(e)
        }
    }
}

/**
 * Виконання мережевого виклику з повтором для тимчасових збоїв (503, обрив мережі):
 * до [attempts] спроб з експоненційною паузою 0,5 → 1 → 2 с.
 */
suspend fun <T> withRetry(attempts: Int = 3, initialDelayMs: Long = 500, block: suspend () -> T): Result<T> {
    var wait = initialDelayMs
    repeat(attempts) { i ->
        val r = runCatching { block() }
        if (r.isSuccess) return r
        val e = r.exceptionOrNull()!!
        val transient = (e is HttpException && e.code() == 503)
        if (!transient || i == attempts - 1) return Result.failure(e)
        delay(wait); wait *= 2
    }
    error("unreachable")
}

object ApiFactory {
    const val PRK_BASE_URL = "https://prk.npp-test.local/api/"
    const val OPEN_METEO_BASE_URL = "https://api.open-meteo.com/"

    fun prkApi(baseUrl: String = PRK_BASE_URL, server: Interceptor? = null): PrkApi {
        val client = OkHttpClient.Builder().apply { server?.let(::addInterceptor) }
            .connectTimeout(10, TimeUnit.SECONDS).readTimeout(15, TimeUnit.SECONDS).build()
        return Retrofit.Builder().baseUrl(baseUrl).client(client).addConverterFactory(GsonConverterFactory.create()).build().create(PrkApi::class.java)
    }

    fun openMeteo(baseUrl: String = OPEN_METEO_BASE_URL): OpenMeteoApi {
        val client = OkHttpClient.Builder().connectTimeout(10, TimeUnit.SECONDS).readTimeout(15, TimeUnit.SECONDS).build()
        return Retrofit.Builder().baseUrl(baseUrl).client(client).addConverterFactory(GsonConverterFactory.create()).build().create(OpenMeteoApi::class.java)
    }
}
