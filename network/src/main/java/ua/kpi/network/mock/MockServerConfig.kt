package ua.kpi.network.mock

/** Режими імітації збоїв mock-сервера (для демонстрації обробки помилок). */
enum class FailureMode(val title: String) {
    NONE("Без збоїв"),
    OFFLINE("Немає з'єднання"),
    TIMEOUT("Тайм-аут"),
    HTTP_400("400 Bad Request"),
    HTTP_401("401 Unauthorized"),
    HTTP_403("403 Forbidden"),
    HTTP_404("404 Not Found"),
    HTTP_429("429 Too Many Requests"),
    HTTP_500("500 Server Error"),
    HTTP_503("503 Unavailable"),
    MALFORMED_JSON("Некоректний JSON"),
    FLAKY("Тимчасовий збій (2×503)")
}

/** Налаштування mock-сервера; змінюються з UI під час демонстрації. */
object MockServerConfig {
    @Volatile var latencyMs: Long = 500
    @Volatile var failureMode: FailureMode = FailureMode.NONE

    /** Скільки ще запитів у режимі FLAKY завершаться помилкою 503. */
    @Volatile var flakyFailuresLeft: Int = 2

    fun setMode(mode: FailureMode) {
        failureMode = mode
        flakyFailuresLeft = 2
    }
}
