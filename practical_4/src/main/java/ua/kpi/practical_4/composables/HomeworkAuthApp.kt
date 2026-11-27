package ua.kpi.practical_4.composables

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay
import ua.kpi.practical_4.data.AuthResult
import ua.kpi.practical_4.data.AuthValidator
import ua.kpi.practical_4.data.User
import ua.kpi.practical_4.data.UserRepository

/** Екрани домашнього завдання. */
private enum class AuthScreen { LOGIN, REGISTER }

/**
 * Домашнє завдання: повноцінна пара екранів «Вхід» та «Реєстрація»
 * для операторів ВЕС. Стан форм зберігається через remember/mutableStateOf,
 * перевірка даних — у AuthValidator, перевірка облікових даних — у UserRepository.
 * Тестовий обліковий запис: operator / wind2024.
 *
 * @param startWithRegistration відкрити одразу екран реєстрації
 */
@Composable
fun HomeworkAuthApp(startWithRegistration: Boolean = false) {
    var screen by remember { mutableStateOf(if (startWithRegistration) AuthScreen.REGISTER else AuthScreen.LOGIN) }
    var result by remember { mutableStateOf<AuthResult?>(null) }

    BoxWithConstraints(Modifier.fillMaxSize()) {
        val sidePadding = if (maxWidth > 600.dp) 48.dp else 16.dp
        Box(Modifier.fillMaxSize().padding(horizontal = sidePadding), contentAlignment = Alignment.TopCenter) {
            Column(
                Modifier.widthIn(max = 480.dp).fillMaxWidth().verticalScroll(rememberScrollState()).padding(vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                when (screen) {
                    AuthScreen.LOGIN -> LoginForm(
                        initialResult = result,
                        onGoToRegister = { result = null; screen = AuthScreen.REGISTER }
                    )
                    AuthScreen.REGISTER -> RegisterForm(
                        onRegistered = { r -> result = r; screen = AuthScreen.LOGIN },
                        onGoToLogin = { result = null; screen = AuthScreen.LOGIN }
                    )
                }
            }
        }
    }
}

/** Форма входу. */
@Composable
private fun LoginForm(initialResult: AuthResult?, onGoToRegister: () -> Unit) {
    var login by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var loginError by remember { mutableStateOf<String?>(null) }
    var passwordError by remember { mutableStateOf<String?>(null) }
    var isLoading by remember { mutableStateOf(false) }
    var result by remember { mutableStateOf(initialResult) }

    // Імітація запиту до сервера під час входу
    LaunchedEffect(isLoading) {
        if (isLoading) {
            delay(1200)
            result = UserRepository.login(login, password)
            isLoading = false
        }
    }

    AuthHeader("Вхід", "Моніторинг ВЕС «Вітер-4»")
    AuthTextField(
        login, { login = it; loginError = null }, "Логін",
        hint = "тестовий логін: operator", error = loginError, enabled = !isLoading
    )
    AuthTextField(
        password, { password = it; passwordError = null }, "Пароль",
        hint = "тестовий пароль: wind2024", error = passwordError, isPassword = true, enabled = !isLoading
    )
    // Кнопка активна лише коли обидва поля заповнені
    AuthPrimaryButton("Увійти", isLoading, enabled = login.isNotBlank() && password.isNotBlank()) {
        loginError = AuthValidator.validateLogin(login)
        passwordError = AuthValidator.validatePassword(password)
        result = null
        if (loginError == null && passwordError == null) isLoading = true
    }
    AuthSwitchButton("Немає облікового запису? Зареєструватися", enabled = !isLoading, onClick = onGoToRegister)
    AuthMessage(result)
}

/** Форма реєстрації. */
@Composable
private fun RegisterForm(onRegistered: (AuthResult) -> Unit, onGoToLogin: () -> Unit) {
    var name by remember { mutableStateOf("") }
    var login by remember { mutableStateOf("") }
    var email by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var confirm by remember { mutableStateOf("") }
    // Помилки полів зберігаються в одній мапі «назва поля → текст помилки»
    var errors by remember { mutableStateOf<Map<String, String?>>(emptyMap()) }
    var isLoading by remember { mutableStateOf(false) }
    var result by remember { mutableStateOf<AuthResult?>(null) }

    LaunchedEffect(isLoading) {
        if (isLoading) {
            delay(1200)
            val r = UserRepository.register(User(login.trim(), name.trim(), email.trim(), password))
            isLoading = false
            if (r is AuthResult.Success) onRegistered(r) else result = r
        }
    }

    AuthHeader("Реєстрація", "Створіть обліковий запис оператора")
    AuthTextField(name, { name = it }, "Ім'я", error = errors["name"], enabled = !isLoading)
    AuthTextField(login, { login = it }, "Логін", hint = "латиниця, цифри, «_» або «.»", error = errors["login"], enabled = !isLoading)
    AuthTextField(email, { email = it }, "Електронна пошта", error = errors["email"], keyboardType = KeyboardType.Email, enabled = !isLoading)
    AuthTextField(
        password, { password = it }, "Пароль",
        hint = "щонайменше ${AuthValidator.MIN_PASSWORD_LENGTH} символів і цифра",
        error = errors["password"], isPassword = true, enabled = !isLoading
    )
    AuthTextField(confirm, { confirm = it }, "Підтвердження пароля", error = errors["confirm"], isPassword = true, enabled = !isLoading)

    AuthPrimaryButton("Зареєструватися", isLoading, enabled = true) {
        errors = mapOf(
            "name" to AuthValidator.validateName(name),
            "login" to AuthValidator.validateLogin(login),
            "email" to AuthValidator.validateEmail(email),
            "password" to AuthValidator.validatePassword(password),
            "confirm" to AuthValidator.validateConfirm(password, confirm)
        )
        result = null
        if (errors.values.all { it == null }) isLoading = true
    }
    AuthSwitchButton("Вже маєте обліковий запис? Увійти", enabled = !isLoading, onClick = onGoToLogin)
    AuthMessage(result)
    Text(
        "Після реєстрації ви повернетеся на екран входу",
        style = MaterialTheme.typography.bodySmall,
        modifier = Modifier.fillMaxWidth().padding(top = 8.dp)
    )
}
