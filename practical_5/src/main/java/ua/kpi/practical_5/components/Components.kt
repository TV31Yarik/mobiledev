package ua.kpi.practical_5.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp

/** Заголовок екрана з необов'язковим підзаголовком. */
@Composable
fun ScreenTitle(title: String, subtitle: String? = null) {
    Column(Modifier.fillMaxWidth().padding(bottom = 8.dp)) {
        Text(title, style = MaterialTheme.typography.headlineSmall, color = MaterialTheme.colorScheme.primary)
        if (subtitle != null) Text(subtitle, style = MaterialTheme.typography.bodyMedium)
    }
}

/**
 * Кнопка головного меню на всю ширину.
 * @param secondary контурний стиль для другорядних дій (наприклад, «Назад»)
 */
@Composable
fun MenuButton(text: String, modifier: Modifier = Modifier, secondary: Boolean = false, onClick: () -> Unit) {
    if (secondary) {
        OutlinedButton(onClick = onClick, modifier = modifier.fillMaxWidth()) { Text(text) }
    } else {
        Button(onClick = onClick, modifier = modifier.fillMaxWidth()) { Text(text) }
    }
}

/** Рядок «назва — значення» для інформаційних блоків. */
@Composable
fun InfoRow(label: String, value: String) {
    Row(Modifier.fillMaxWidth().padding(vertical = 4.dp), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(label)
        Text(value, fontWeight = FontWeight.SemiBold)
    }
}

/** Картка-контейнер для групи рядків InfoRow. */
@Composable
fun InfoCard(content: @Composable () -> Unit) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer)
    ) {
        Column(Modifier.padding(16.dp)) { content() }
    }
}
