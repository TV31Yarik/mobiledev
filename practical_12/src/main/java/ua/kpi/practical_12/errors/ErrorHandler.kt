package ua.kpi.practical_12.errors

import com.google.gson.Gson
import com.google.gson.JsonParseException
import java.io.EOFException
import java.io.IOException
import java.net.SocketTimeoutException
import java.net.UnknownHostException
import kotlinx.coroutines.delay
import okhttp3.Interceptor
import okhttp3.Response
import retrofit2.HttpException
import ua.kpi.network.api.ErrorDto

/**
 * Централізований обробник помилок: усі виклики API проходять через [call],
 * помилки перетворюються на AppError, записуються в журнал і повертаються
 * у ViewModel як Result для показу користувачу.
 */
class ErrorHandler(val logger: ErrorLogger) {
    private val gson = Gson()

    /** Перетворення будь-якого винятку на AppError (різні повідомлення для різних HTTP-кодів). */
    fun map(t: Throwable): AppError = when (t) {
        is AppError.ErrorWrapper -> t.error
        is UnknownHostException -> AppError.NoConnection
        is SocketTimeoutException -> AppError.Timeout(t.toString())
        is JsonParseException, is EOFException, is IllegalStateException -> AppError.BadResponse(t.toString())
        is IOException -> AppError.Network(t.toString())
        is HttpException -> {
            val serverMessage = runCatching { gson.fromJson(t.response()?.errorBody()?.string(), ErrorDto::class.java)?.message }.getOrNull()
            when (t.code()) {
                400 -> AppError.BadRequest(serverMessage)
                401 -> AppError.Unauthorized(serverMessage)
                403 -> AppError.Forbidden(serverMessage)
                404 -> AppError.NotFound(serverMessage)
                429 -> AppError.TooManyRequests()
                in 500..599 -> AppError.Server(t.code())
                else -> AppError.Unknown("HTTP ${t.code()}")
            }
        }
        else -> AppError.Unknown(t.toString())
    }

    /**
     * Виконання запиту з обробкою помилок і (за потреби) повторами:
     * тимчасові помилки повторюються до [maxAttempts] разів із затримкою 1 с, 2 с, 4 с…
     */
    suspend fun <T> call(
        source: String,
        maxAttempts: Int = 1,
        baseDelayMs: Long = 1000,
        onAttempt: (Int) -> Unit = {},
        block: suspend () -> T
    ): Result<T> {
        var attempt = 0
        while (true) {
            attempt++
            onAttempt(attempt)
            try {
                return Result.success(block())
            } catch (t: Throwable) {
                if (t is kotlinx.coroutines.CancellationException) throw t
                val error = map(t)
                logger.log(if (attempt > 1) "$source (спроба $attempt)" else source, error)
                if (!error.transient || attempt >= maxAttempts) return Result.failure(error.asThrowable())
                delay(baseDelayMs shl (attempt - 1))
            }
        }
    }
}

/** AppError як виняток для передачі через Result. */
fun AppError.asThrowable(): Throwable = AppError.ErrorWrapper(this)

/** Отримати AppError з Result.failure. */
fun Throwable.toAppError(): AppError = (this as? AppError.ErrorWrapper)?.error ?: AppError.Unknown(toString())

/**
 * OkHttp Interceptor, що перехоплює ВСІ HTTP-відповіді з кодом помилки
 * і реєструє їх у журналі ще до того, як їх обробить Retrofit.
 */
class HttpErrorLoggingInterceptor(private val logger: ErrorLogger) : Interceptor {
    override fun intercept(chain: Interceptor.Chain): Response {
        val response = chain.proceed(chain.request())
        if (response.code >= 400) {
            logger.log("HTTP ${chain.request().method} ${chain.request().url.encodedPath}",
                AppError.Unknown("HTTP ${response.code} ${response.message}"))
        }
        return response
    }
}
