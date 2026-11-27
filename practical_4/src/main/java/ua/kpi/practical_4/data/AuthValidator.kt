package ua.kpi.practical_4.data

import android.util.Patterns

/**
 * Бізнес-логіка перевірки даних форм. Кожна функція повертає текст помилки
 * або null, якщо поле коректне. Так UI лише показує повідомлення,
 * а правила валідації зібрані в одному місці.
 */
object AuthValidator {
    const val MIN_PASSWORD_LENGTH = 6

    fun validateLogin(login: String): String? = when {
        login.isBlank() -> "Введіть логін"
        login.length < 3 -> "Логін має містити щонайменше 3 символи"
        !login.all { it.isLetterOrDigit() || it == '_' || it == '.' } -> "Логін може містити лише літери, цифри, «_» та «.»"
        else -> null
    }

    fun validatePassword(password: String): String? = when {
        password.isBlank() -> "Введіть пароль"
        password.length < MIN_PASSWORD_LENGTH -> "Пароль має містити щонайменше $MIN_PASSWORD_LENGTH символів"
        !password.any { it.isDigit() } -> "Пароль має містити хоча б одну цифру"
        else -> null
    }

    fun validateName(name: String): String? =
        if (name.isBlank()) "Введіть ім'я" else null

    fun validateEmail(email: String): String? = when {
        email.isBlank() -> "Введіть електронну пошту"
        !Patterns.EMAIL_ADDRESS.matcher(email.trim()).matches() -> "Некоректна адреса електронної пошти"
        else -> null
    }

    fun validateConfirm(password: String, confirm: String): String? =
        if (password != confirm) "Паролі не збігаються" else null
}
