package ua.kpi.core

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp

/**
 * Перемикач режимів: рядок із чотирьох кнопок.
 * Обрана кнопка зафарбована (Button), інші — контурні (OutlinedButton).
 *
 * @param selected поточний режим
 * @param onSelectedChange колбек, що викликається при виборі іншого режиму
 */
@Composable
fun DisplayModeSelector(
    selected: DisplayFor,
    onSelectedChange: (DisplayFor) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 8.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        DisplayFor.entries.forEach { mode ->
            val buttonModifier = Modifier.weight(1f)
            val padding = PaddingValues(horizontal = 2.dp, vertical = 8.dp)
            if (mode == selected) {
                Button(onClick = { onSelectedChange(mode) }, modifier = buttonModifier, contentPadding = padding) {
                    Text(mode.title, style = MaterialTheme.typography.labelMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            } else {
                OutlinedButton(onClick = { onSelectedChange(mode) }, modifier = buttonModifier, contentPadding = padding) {
                    Text(mode.title, style = MaterialTheme.typography.labelMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
        }
    }
}
