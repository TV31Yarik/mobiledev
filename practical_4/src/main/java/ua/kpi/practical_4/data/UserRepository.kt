package ua.kpi.practical_4.data

/** Зареєстрований користувач системи моніторингу ВЕС. */
data class User(val login: String, val name: String, val email: String, val password: String)

/** Результат операції авторизації/реєстрації. */
sealed class AuthResult {
    data class Success(val message: String) : AuthResult()
    data class Error(val message: String) : AuthResult()
}

/**
 * Простий репозиторій користувачів у пам'яті (замість сервера/БД).
 * Містить тестового оператора: логін operator, пароль wind2024.
 * Інтерфейс методів дозволяє пізніше замінити реалізацію на мережеву.
 */
object UserRepository {
    private val users = mutableMapOf(
        "operator" to User("operator", "Черговий оператор", "operator@wind.ua", "wind2024")
    )

    fun login(login: String, password: String): AuthResult {
        val user = users[login.trim()] ?: return AuthResult.Error("Користувача «$login» не знайдено")
        return if (user.password == password) AuthResult.Success("Вітаємо, ${user.name}! Доступ до моніторингу ВЕС надано")
        else AuthResult.Error("Невірний пароль")
    }

    fun register(user: User): AuthResult {
        if (users.containsKey(user.login)) return AuthResult.Error("Логін «${user.login}» вже зайнятий")
        users[user.login] = user
        return AuthResult.Success("Користувача ${user.name} зареєстровано. Тепер можна увійти")
    }
}
