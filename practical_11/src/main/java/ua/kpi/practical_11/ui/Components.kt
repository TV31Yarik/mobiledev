package ua.kpi.practical_11.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import ua.kpi.network.api.SecureReportDto
import ua.kpi.practical_11.data.Session

@Composable
fun Header(title: String, subtitle: String) {
    Column(Modifier.fillMaxWidth()) {
        Text(title, style = MaterialTheme.typography.headlineSmall, color = MaterialTheme.colorScheme.primary)
        Text(subtitle, style = MaterialTheme.typography.bodySmall)
    }
}

/** Форма входу: поля логіну й пароля, помилки під полями, кнопка «Вхід». */
@Composable
fun LoginFields(
    login: String, onLogin: (String) -> Unit,
    password: String, onPassword: (String) -> Unit,
    showErrors: Boolean, loading: Boolean, onSubmit: () -> Unit
) {
    OutlinedTextField(login, onLogin, label = { Text("Логін") }, singleLine = true, modifier = Modifier.fillMaxWidth(),
        isError = showErrors && login.isBlank(), supportingText = { if (showErrors && login.isBlank()) Text("Введіть логін") })
    OutlinedTextField(password, onPassword, label = { Text("Пароль") }, singleLine = true, modifier = Modifier.fillMaxWidth(),
        visualTransformation = PasswordVisualTransformation(),
        isError = showErrors && password.isBlank(), supportingText = { if (showErrors && password.isBlank()) Text("Введіть пароль") })
    Button(onClick = onSubmit, enabled = !loading, modifier = Modifier.fillMaxWidth()) { Text(if (loading) "Вхід…" else "Вхід") }
    if (loading) LinearProgressIndicator(Modifier.fillMaxWidth())
}

/** Повідомлення: зелене — успіх, червоне — помилка. */
@Composable
fun MessageBanner(text: String?, isError: Boolean) {
    if (text == null) return
    Card(Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(
        containerColor = if (isError) MaterialTheme.colorScheme.errorContainer else MaterialTheme.colorScheme.secondaryContainer)) {
        Text(text, Modifier.padding(10.dp))
    }
}

private val timeFmt = SimpleDateFormat("dd.MM.yyyy HH:mm:ss", Locale.getDefault())

/** Інформація про сесію: користувач, роль, термін дії, початок токена. */
@Composable
fun SessionCard(session: Session) {
    Card(Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer)) {
        Column(Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text("${session.claims.name} · роль: ${session.role.title}", style = MaterialTheme.typography.titleMedium)
            Text("Токен дійсний до ${timeFmt.format(Date(session.claims.exp * 1000))}" +
                if (session.claims.isExpired()) " — ПРОТЕРМІНОВАНИЙ" else " (ще ${session.claims.secondsLeft()} с)",
                style = MaterialTheme.typography.bodySmall)
            Text("Authorization: Bearer ${session.token.take(28)}…", fontFamily = FontFamily.Monospace, style = MaterialTheme.typography.bodySmall)
        }
    }
}

/** Дані захищеного ресурсу. */
@Composable
fun ReportCard(r: SecureReportDto) {
    Card(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text("Добовий звіт: ${r.stationName}", style = MaterialTheme.typography.titleMedium)
            Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                Text("Виробіток %.1f МВт·год".format(r.energyTodayMwh))
                Text("Готовність %.1f%%".format(r.availabilityPercent))
            }
            r.alarms.forEach { Text("⚠ $it", color = Color(0xFFB26A00), style = MaterialTheme.typography.bodySmall) }
            Text("Запит від: ${r.requestedBy}", style = MaterialTheme.typography.bodySmall)
        }
    }
}
