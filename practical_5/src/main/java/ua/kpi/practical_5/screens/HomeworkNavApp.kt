package ua.kpi.practical_5.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import ua.kpi.practical_5.components.InfoCard
import ua.kpi.practical_5.components.InfoRow
import ua.kpi.practical_5.components.MenuButton
import ua.kpi.practical_5.components.ScreenTitle
import ua.kpi.practical_5.data.AuthRules
import ua.kpi.practical_5.navigation.Routes

/**
 * Домашнє завдання: екрани авторизації та реєстрації оператора ВЕС,
 * пов'язані навігацією з головним меню. Після входу логін передається
 * в меню як аргумент маршруту home/{login}; вихід очищає стек екранів.
 */
@Composable
fun HomeworkNavApp(startDestination: String = Routes.LOGIN) {
    val navController = rememberNavController()

    NavHost(navController = navController, startDestination = startDestination) {
        composable(Routes.LOGIN) {
            AuthForm(
                title = "Вхід", subtitle = "Тестовий акаунт: operator / wind2024", actionText = "Увійти",
                switchText = "Немає акаунта? Зареєструватися",
                onSubmit = { login, password -> AuthRules.signIn(login, password) },
                onSuccess = { login ->
                    // Після входу екран входу видаляється зі стеку, щоб «Назад» не повертав на нього
                    navController.navigate(Routes.home(login)) { popUpTo(Routes.LOGIN) { inclusive = true } }
                },
                onSwitch = { navController.navigate(Routes.REGISTER) }
            )
        }
        composable(Routes.REGISTER) {
            AuthForm(
                title = "Реєстрація", subtitle = "Новий обліковий запис оператора", actionText = "Зареєструватися",
                switchText = "Вже є акаунт? Увійти",
                onSubmit = { login, password -> AuthRules.register(login, password) },
                onSuccess = { login -> navController.navigate(Routes.home(login)) { popUpTo(0) } },
                onSwitch = { navController.popBackStack() }
            )
        }
        composable(Routes.HOME, arguments = listOf(navArgument(Routes.ARG_LOGIN) { type = NavType.StringType; defaultValue = "operator" })) { entry ->
            val login = entry.arguments?.getString(Routes.ARG_LOGIN).orEmpty()
            Centered {
                ScreenTitle("Вітаємо, $login!", "Головне меню ВЕС «Вітер-4»")
                InfoCard {
                    InfoRow("Турбін у роботі", "18 / 20")
                    InfoRow("Поточна потужність", "31,6 МВт")
                }
                MenuButton("Моніторинг") { navController.navigate(Routes.MONITORING) }
                MenuButton("Вийти", secondary = true) {
                    navController.navigate(Routes.LOGIN) { popUpTo(0) }
                }
            }
        }
        composable(Routes.MONITORING) {
            Centered {
                ScreenTitle("Моніторинг")
                InfoCard {
                    InfoRow("Швидкість вітру", "9,4 м/с")
                    InfoRow("Стан", "Часткове навантаження")
                }
                MenuButton("Назад", secondary = true) { navController.popBackStack() }
            }
        }
    }
}

/** Центрована колонка з обмеженою шириною (адаптивність на широких екранах). */
@Composable
private fun Centered(content: @Composable () -> Unit) {
    Box(Modifier.fillMaxSize().padding(16.dp), contentAlignment = Alignment.TopCenter) {
        Column(Modifier.widthIn(max = 480.dp).fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(10.dp)) { content() }
    }
}

/**
 * Універсальна форма входу/реєстрації: заголовок, поля, кнопки, повідомлення.
 * @param onSubmit виконує дію і повертає текст помилки або null у разі успіху
 */
@Composable
private fun AuthForm(
    title: String,
    subtitle: String,
    actionText: String,
    switchText: String,
    onSubmit: (String, String) -> String?,
    onSuccess: (String) -> Unit,
    onSwitch: () -> Unit
) {
    var login by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var loginError by remember { mutableStateOf<String?>(null) }
    var passwordError by remember { mutableStateOf<String?>(null) }
    var message by remember { mutableStateOf<String?>(null) }

    Centered {
        ScreenTitle(title, subtitle)
        AuthField(login, { login = it; loginError = null }, "Логін", loginError, "щонайменше 3 символи")
        AuthField(password, { password = it; passwordError = null }, "Пароль", passwordError, "щонайменше 6 символів", isPassword = true)
        MenuButton(actionText) {
            loginError = AuthRules.loginError(login)
            passwordError = AuthRules.passwordError(password)
            if (loginError == null && passwordError == null) {
                message = onSubmit(login, password)
                if (message == null) onSuccess(login.trim())
            }
        }
        TextButton(onClick = onSwitch, modifier = Modifier.fillMaxWidth()) { Text(switchText) }
        message?.let { Text(it, color = MaterialTheme.colorScheme.error) }
    }
}

/** Поле вводу з підказкою або помилкою під ним. */
@Composable
private fun AuthField(
    value: String, onChange: (String) -> Unit, label: String, error: String?, hint: String, isPassword: Boolean = false
) {
    OutlinedTextField(
        value = value, onValueChange = onChange, label = { Text(label) }, singleLine = true,
        isError = error != null,
        supportingText = { Text(error ?: hint, color = if (error != null) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant) },
        visualTransformation = if (isPassword) PasswordVisualTransformation() else VisualTransformation.None,
        modifier = Modifier.fillMaxWidth()
    )
}
