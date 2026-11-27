package ua.kpi.practical_6.data

/**
 * Правила перевірки полів форм. Кожна функція повертає текст помилки
 * або null, якщо значення коректне. Функції «чисті» (без UI), тому
 * їх легко перевіряти unit-тестами й повторно використовувати.
 */
object Validators {
    private val EMAIL_REGEX = Regex("^[A-Za-z0-9._%+-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}$")
    const val MIN_PASSWORD = 8

    fun required(value: String, fieldName: String): String? =
        if (value.isBlank()) "Поле «$fieldName» не може бути порожнім" else null

    fun email(value: String): String? = when {
        value.isBlank() -> "Введіть електронну пошту"
        !EMAIL_REGEX.matches(value.trim()) -> "Невірний формат, приклад: name@wind.ua"
        else -> null
    }

    fun passwordLength(value: String): String? = when {
        value.isEmpty() -> "Введіть пароль"
        value.length < MIN_PASSWORD -> "Пароль закороткий: ${value.length} з $MIN_PASSWORD символів"
        else -> null
    }

    fun confirm(password: String, confirm: String): String? =
        if (confirm != password) "Паролі не збігаються" else null

    /** Номінальна потужність турбіни, кВт: число в межах 1..15000. */
    fun ratedPower(value: String): String? {
        if (value.isBlank()) return "Вкажіть потужність"
        val v = value.replace(',', '.').toDoubleOrNull() ?: return "Потрібне число"
        return if (v <= 0 || v > 15000) "Допустимо від 1 до 15 000 кВт" else null
    }

    /** Складність пароля: 0..4 бали (довжина, цифра, велика літера, спецсимвол). */
    fun passwordScore(value: String): Int = listOf(
        value.length >= MIN_PASSWORD,
        value.any { it.isDigit() },
        value.any { it.isUpperCase() },
        value.any { !it.isLetterOrDigit() }
    ).count { it }

    fun passwordStrengthLabel(score: Int): String = when (score) {
        0, 1 -> "слабкий"
        2 -> "середній"
        3 -> "добрий"
        else -> "надійний"
    }

    /** Комплексна перевірка: пароль має набрати щонайменше 3 бали. */
    fun passwordStrong(value: String): String? =
        passwordLength(value) ?: if (passwordScore(value) < 3) "Додайте цифру, велику літеру або спецсимвол" else null
}
