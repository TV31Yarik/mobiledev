package ua.kpi.practical_4.composables

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import ua.kpi.practical_4.data.AuthResult

/*
 * Перевикористовувані composable-функції екранів авторизації/реєстрації.
 * Завдяки їм нові поля чи кнопки додаються одним викликом.
 */

/** Заголовок екрана: логотип ВЕС, назва та підзаголовок. */
@Composable
fun AuthHeader(title: String, subtitle: String) {
    Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth()) {
        Image(
            painter = painterResource(id = ua.kpi.core.R.drawable.ic_wind_turbine),
            contentDescription = "Логотип ВЕС",
            modifier = Modifier.size(72.dp)
        )
        Text(title, style = MaterialTheme.typography.headlineSmall, color = MaterialTheme.colorScheme.primary)
        Text(subtitle, style = MaterialTheme.typography.bodyMedium, textAlign = TextAlign.Center)
    }
}

/**
 * Поле вводу з підписом, підказкою та повідомленням про помилку під полем.
 * @param error текст помилки; якщо не null — поле підсвічується червоним
 * @param isPassword приховує символи пароля
 */
@Composable
fun AuthTextField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    hint: String? = null,
    error: String? = null,
    isPassword: Boolean = false,
    keyboardType: KeyboardType = KeyboardType.Text,
    enabled: Boolean = true
) {
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        label = { Text(label) },
        singleLine = true,
        enabled = enabled,
        isError = error != null,
        supportingText = {
            // Під полем — або помилка, або підказка
            when {
                error != null -> Text(error, color = MaterialTheme.colorScheme.error)
                hint != null -> Text(hint)
            }
        },
        visualTransformation = if (isPassword) PasswordVisualTransformation() else VisualTransformation.None,
        keyboardOptions = KeyboardOptions(keyboardType = if (isPassword) KeyboardType.Password else keyboardType),
        modifier = Modifier.fillMaxWidth()
    )
}

/**
 * Основна кнопка дії; під час завантаження замість тексту — індикатор прогресу.
 */
@Composable
fun AuthPrimaryButton(text: String, isLoading: Boolean, enabled: Boolean, onClick: () -> Unit) {
    Button(onClick = onClick, enabled = enabled && !isLoading, modifier = Modifier.fillMaxWidth()) {
        if (isLoading) {
            CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
            Spacer(Modifier.width(8.dp))
            Text("Обробка…")
        } else {
            Text(text)
        }
    }
}

/** Текстова кнопка для переходу між формами. */
@Composable
fun AuthSwitchButton(text: String, enabled: Boolean = true, onClick: () -> Unit) {
    TextButton(onClick = onClick, enabled = enabled, modifier = Modifier.fillMaxWidth()) { Text(text) }
}

/** Повідомлення про результат: зелене з галочкою — успіх, червоне з попередженням — помилка. */
@Composable
fun AuthMessage(result: AuthResult?) {
    if (result == null) return
    val (icon: ImageVector, text, color) = when (result) {
        is AuthResult.Success -> Triple(Icons.Filled.CheckCircle, result.message, MaterialTheme.colorScheme.secondary)
        is AuthResult.Error -> Triple(Icons.Filled.Warning, result.message, MaterialTheme.colorScheme.error)
    }
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Icon(icon, contentDescription = null, tint = color)
        Text(text, color = color, fontWeight = FontWeight.Medium)
    }
}
