package ua.kpi.practical_6.data

import kotlinx.coroutines.delay

/**
 * Імітація серверного реєстру операторів ВЕС.
 * Перевірка унікальності email та реєстрація виконуються асинхронно
 * (suspend + delay), як запит до сервера.
 */
object OperatorRegistry {
    private val emails = mutableSetOf("operator@wind.ua", "admin@wind.ua")

    /** true, якщо email ще не використовується. */
    suspend fun isEmailFree(email: String): Boolean {
        delay(600)
        return email.trim().lowercase() !in emails
    }

    suspend fun register(email: String): Boolean {
        delay(1200)
        return emails.add(email.trim().lowercase())
    }
}
