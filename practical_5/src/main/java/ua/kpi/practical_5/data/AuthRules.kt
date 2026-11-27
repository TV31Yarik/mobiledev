package ua.kpi.practical_5.data

/**
 * Перевірка даних форм входу/реєстрації (домашнє завдання).
 * Повертає текст помилки або null, якщо поле коректне.
 */
object AuthRules {
    // Зареєстровані користувачі (у пам'яті); тестовий: operator / wind2024
    private val users = mutableMapOf("operator" to "wind2024")

    fun loginError(login: String): String? = when {
        login.isBlank() -> "Введіть логін"
        login.length < 3 -> "Щонайменше 3 символи"
        else -> null
    }

    fun passwordError(password: String): String? = when {
        password.isBlank() -> "Введіть пароль"
        password.length < 6 -> "Щонайменше 6 символів"
        else -> null
    }

    /** Кнопка дії активна лише тоді, коли обидва поля заповнені. */
    fun canSubmit(login: String, password: String) = login.isNotBlank() && password.isNotBlank()

    fun signIn(login: String, password: String): String? = when {
        users[login.trim()] == null -> "Користувача не знайдено"
        users[login.trim()] != password -> "Невірний пароль"
        else -> null
    }

    fun register(login: String, password: String): String? {
        if (users.containsKey(login.trim())) return "Логін уже зайнятий"
        users[login.trim()] = password
        return null
    }
}
