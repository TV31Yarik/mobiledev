package ua.kpi.practical_6.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import ua.kpi.core.ui.theme.EnergyGreen
import ua.kpi.core.ui.theme.ErrorRed
import ua.kpi.core.ui.theme.WarningAmber
import ua.kpi.practical_6.data.Validators

/** Заголовок форми з поясненням. */
@Composable
fun FormHeader(title: String, description: String) {
    Column(Modifier.fillMaxWidth().padding(bottom = 4.dp)) {
        Text(title, style = MaterialTheme.typography.headlineSmall, color = MaterialTheme.colorScheme.primary)
        Text(description, style = MaterialTheme.typography.bodyMedium)
    }
}

/**
 * Текстове поле з валідацією: під полем показується помилка (червоним)
 * або підказка (helper text), якщо помилки немає.
 */
@Composable
fun ValidatedField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    error: String?,
    helper: String? = null,
    modifier: Modifier = Modifier.fillMaxWidth(),
    keyboardType: KeyboardType = KeyboardType.Text,
    isPassword: Boolean = false,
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
            when {
                error != null -> Text(error, color = MaterialTheme.colorScheme.error)
                helper != null -> Text(helper)
            }
        },
        visualTransformation = if (isPassword) PasswordVisualTransformation() else VisualTransformation.None,
        keyboardOptions = KeyboardOptions(keyboardType = if (isPassword) KeyboardType.Password else keyboardType),
        modifier = modifier
    )
}

/** Індикатор складності пароля: смужка і текстова оцінка. */
@Composable
fun PasswordStrength(password: String) {
    val score = Validators.passwordScore(password)
    val color: Color = when (score) {
        0, 1 -> ErrorRed
        2 -> WarningAmber
        else -> EnergyGreen
    }
    Column(Modifier.fillMaxWidth()) {
        LinearProgressIndicator(progress = { score / 4f }, color = color, modifier = Modifier.fillMaxWidth())
        Text("Складність пароля: ${Validators.passwordStrengthLabel(score)}", color = color, style = MaterialTheme.typography.bodySmall)
    }
}

/** Кнопка підтвердження; під час обробки показує індикатор завантаження. */
@Composable
fun SubmitButton(text: String, loading: Boolean = false, enabled: Boolean = true, onClick: () -> Unit) {
    Button(onClick = onClick, enabled = enabled && !loading, modifier = Modifier.fillMaxWidth()) {
        if (loading) {
            CircularProgressIndicator(Modifier.size(18.dp), strokeWidth = 2.dp)
            Spacer(Modifier.width(8.dp))
            Text("Перевірка даних…")
        } else Text(text)
    }
}

/** Повідомлення про результат відправлення форми. */
@Composable
fun ResultBanner(message: String, success: Boolean) {
    Card(
        colors = CardDefaults.cardColors(
            containerColor = if (success) MaterialTheme.colorScheme.secondaryContainer else MaterialTheme.colorScheme.errorContainer
        ),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Icon(if (success) Icons.Filled.CheckCircle else Icons.Filled.Warning, contentDescription = null)
            Text(message)
        }
    }
}
