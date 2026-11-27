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

/**
 * Просунутий рівень: UI розділено на composable-функції (AuthHeader, AuthTextField,
 * AuthPrimaryButton, AuthMessage), валідація — у AuthValidator, стан завантаження
 * імітується LaunchedEffect + delay. Layout адаптивний: на широких екранах форма
 * обмежується шириною 480 dp і центрується.
 */
@Composable
fun AdvancedAuthScreen() {
    var email by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var emailError by remember { mutableStateOf<String?>(null) }
    var passwordError by remember { mutableStateOf<String?>(null) }
    var isLoading by remember { mutableStateOf(false) }
    var result by remember { mutableStateOf<AuthResult?>(null) }

    // Коли isLoading стає true — «відправляємо запит» (затримка 1,5 с) і показуємо результат
    LaunchedEffect(isLoading) {
        if (isLoading) {
            delay(1500)
            result = AuthResult.Success("Вхід виконано: ${email.trim()}")
            isLoading = false
        }
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        // На планшеті збільшуємо відступи, на телефоні — компактніше
        val horizontalPadding = if (maxWidth > 600.dp) 48.dp else 16.dp
        Box(Modifier.fillMaxSize().padding(horizontal = horizontalPadding), contentAlignment = Alignment.TopCenter) {
            Column(
                modifier = Modifier
                    .widthIn(max = 480.dp)
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(vertical = 16.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                AuthHeader("Вхід оператора", "Система моніторингу вітрової електростанції")
                AuthTextField(
                    value = email,
                    onValueChange = { email = it; emailError = null },
                    label = "Електронна пошта",
                    hint = "наприклад, operator@wind.ua",
                    error = emailError,
                    keyboardType = KeyboardType.Email,
                    enabled = !isLoading
                )
                AuthTextField(
                    value = password,
                    onValueChange = { password = it; passwordError = null },
                    label = "Пароль",
                    hint = "щонайменше ${AuthValidator.MIN_PASSWORD_LENGTH} символів і цифра",
                    error = passwordError,
                    isPassword = true,
                    enabled = !isLoading
                )
                AuthPrimaryButton(text = "Увійти", isLoading = isLoading, enabled = true) {
                    // Перевірка всіх полів; запит «відправляється» лише за відсутності помилок
                    emailError = AuthValidator.validateEmail(email)
                    passwordError = AuthValidator.validatePassword(password)
                    result = null
                    if (emailError == null && passwordError == null) isLoading = true
                }
                AuthMessage(result)
            }
        }
    }
}
