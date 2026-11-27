package ua.kpi.geo

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private val dateFmt = SimpleDateFormat("dd.MM.yyyy HH:mm", Locale.getDefault())
fun formatDate(ms: Long): String = dateFmt.format(Date(ms))

fun ObjectStatus.color(): Color = when (this) {
    ObjectStatus.RUNNING -> Color(0xFF2E7D32); ObjectStatus.MAINTENANCE -> Color(0xFFEF6C00); ObjectStatus.OFFLINE -> Color(0xFFC62828)
}

/**
 * Картка енергетичного об'єкта для LazyColumn (повторно використовується в ПЗ14–16).
 * @param selected виділення (синхронізація з маркером мапи)
 * @param details показувати опис і дату оновлення
 * @param distance відстань від користувача, км (якщо відома)
 */
@Composable
fun ObjectCard(
    obj: EnergyObject,
    modifier: Modifier = Modifier,
    selected: Boolean = false,
    details: Boolean = true,
    distance: Double? = null,
    onClick: (() -> Unit)? = null,
    trailing: @Composable (() -> Unit)? = null
) {
    val colors = CardDefaults.cardColors(
        containerColor = if (selected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant
    )
    val content: @Composable () -> Unit = {
        Row(Modifier.padding(10.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Box(Modifier.size(14.dp).background(obj.type.color(), CircleShape))
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(1.dp)) {
                Text(obj.name, style = MaterialTheme.typography.titleMedium)
                Text("${obj.type.title} · ${obj.region} обл." + (distance?.let { " · %.0f км".format(it) } ?: ""), style = MaterialTheme.typography.bodySmall)
                if (details) {
                    Text(obj.description, style = MaterialTheme.typography.bodySmall)
                    Text("Оновлено ${formatDate(obj.updatedAt)}", style = MaterialTheme.typography.labelSmall)
                }
            }
            Column(horizontalAlignment = Alignment.End) {
                if (obj.capacityMw > 0) Text("%.1f / %.0f МВт".format(obj.forecastMw, obj.capacityMw), style = MaterialTheme.typography.labelLarge)
                Text(obj.status.title, color = obj.status.color(), style = MaterialTheme.typography.labelMedium)
            }
            trailing?.invoke()
        }
    }
    val border = if (selected) BorderStroke(2.dp, MaterialTheme.colorScheme.primary) else null
    val clickable = if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier
    Card(modifier = modifier.fillMaxWidth().then(clickable), colors = colors, border = border) { content() }
}

/** Повідомлення про порожній список. */
@Composable
fun EmptyState(text: String) {
    Box(Modifier.fillMaxWidth().padding(32.dp), contentAlignment = Alignment.Center) {
        Text(text, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}
