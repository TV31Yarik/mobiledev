package ua.kpi.practical_12.errors

/**
 * Типізовані помилки застосунку. Кожна має зрозуміле повідомлення для
 * користувача і ознаку «тимчасова» (можна автоматично повторити запит).
 */
sealed class AppError(val userMessage: String, val transient: Boolean, val technical: String) {
    object NoConnection : AppError("Немає підключення до Інтернету. Перевірте Wi-Fi або мобільні дані", false, "offline")
    class Timeout(t: String) : AppError("Сервер не відповідає. Спробуйте пізніше", true, t)
    class Network(t: String) : AppError("Помилка мережі під час передачі даних", true, t)
    class BadRequest(m: String?) : AppError("Некоректний запит${m?.let { ": $it" } ?: ""}", false, "HTTP 400")
    class Unauthorized(m: String?) : AppError("Сесія недійсна — увійдіть повторно${m?.let { " ($it)" } ?: ""}", false, "HTTP 401")
    class Forbidden(m: String?) : AppError("Недостатньо прав для цієї дії", false, "HTTP 403 ${m.orEmpty()}")
    class NotFound(m: String?) : AppError("Дані не знайдено на сервері", false, "HTTP 404 ${m.orEmpty()}")
    class TooManyRequests : AppError("Забагато запитів. Зачекайте кілька секунд", true, "HTTP 429")
    class Server(code: Int) : AppError("Сервер тимчасово недоступний (код $code)", true, "HTTP $code")
    class BadResponse(t: String) : AppError("Сервер повернув некоректні дані", false, t)
    class InvalidInput(m: String) : AppError(m, false, "validation")
    class Unknown(t: String) : AppError("Сталася непередбачена помилка", false, t)

    /** Обгортка для передачі AppError через Result.failure. */
    class ErrorWrapper(val error: AppError) : Exception(error.userMessage)

    /** Критичні помилки показуються діалогом, решта — Snackbar. */
    val critical: Boolean get() = this is Unauthorized || this is Forbidden
}
