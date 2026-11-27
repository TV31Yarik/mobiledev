package ua.kpi.practical_9.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import ua.kpi.core.ui.theme.EnergyGreen
import ua.kpi.core.ui.theme.ErrorRed
import ua.kpi.core.ui.theme.WarningAmber
import ua.kpi.practical_9.data.Task
import ua.kpi.practical_9.data.TaskStatus
import ua.kpi.practical_9.data.priorityTitle
import ua.kpi.practical_9.viewmodel.TaskForm

/** Заголовок екрана. */
@Composable
fun Header(title: String, subtitle: String) {
    Column(Modifier.fillMaxWidth()) {
        Text(title, style = MaterialTheme.typography.headlineSmall, color = MaterialTheme.colorScheme.primary)
        Text(subtitle, style = MaterialTheme.typography.bodySmall)
    }
}

/** Форма завдання ТО (повторно використовується на кількох рівнях). */
@Composable
fun TaskFormView(form: TaskForm, onChange: (TaskForm) -> Unit, showPriority: Boolean = true) {
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        OutlinedTextField(form.turbine, { onChange(form.copy(turbine = it)) }, label = { Text("Турбіна") }, singleLine = true, modifier = Modifier.weight(1f))
        OutlinedTextField(form.hours, { onChange(form.copy(hours = it)) }, label = { Text("Години") }, singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), modifier = Modifier.weight(1f))
    }
    OutlinedTextField(form.title, { onChange(form.copy(title = it)) }, label = { Text("Опис робіт") }, singleLine = true, modifier = Modifier.fillMaxWidth())
    if (showPriority) {
        Text("Пріоритет:", style = MaterialTheme.typography.labelLarge)
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            (1..3).forEach { p ->
                val m = Modifier.weight(1f)
                if (form.priority == p) Button(onClick = { onChange(form.copy(priority = p)) }, modifier = m) { Text(priorityTitle(p), maxLines = 1) }
                else OutlinedButton(onClick = { onChange(form.copy(priority = p)) }, modifier = m) { Text(priorityTitle(p), maxLines = 1) }
            }
        }
    }
}

private fun statusColor(s: TaskStatus): Color = when (s) {
    TaskStatus.OPEN -> ErrorRed; TaskStatus.IN_PROGRESS -> WarningAmber; TaskStatus.DONE -> EnergyGreen
}

/** Картка завдання з необов'язковими діями. */
@Composable
fun TaskCard(
    task: Task,
    onEdit: (() -> Unit)? = null,
    onDelete: (() -> Unit)? = null,
    onAdvance: (() -> Unit)? = null
) {
    Card(Modifier.fillMaxWidth()) {
        Row(Modifier.padding(start = 12.dp, top = 6.dp, bottom = 6.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text("${task.turbine} · ${task.title}", style = MaterialTheme.typography.titleMedium)
                Text(
                    "${task.status.title} · пріоритет ${priorityTitle(task.priority)} · %.1f год".format(task.hours),
                    style = MaterialTheme.typography.bodySmall, color = statusColor(task.status)
                )
            }
            onAdvance?.let { IconButton(onClick = it) { Icon(Icons.Filled.Refresh, "Змінити статус") } }
            onEdit?.let { IconButton(onClick = it) { Icon(Icons.Filled.Edit, "Редагувати") } }
            onDelete?.let { IconButton(onClick = it) { Icon(Icons.Filled.Delete, "Видалити") } }
        }
    }
}

/** Плитка показника. */
@Composable
fun StatTile(title: String, value: String, modifier: Modifier = Modifier) {
    Card(modifier, colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer)) {
        Column(Modifier.padding(8.dp)) {
            Text(title, style = MaterialTheme.typography.labelMedium)
            Text(value, style = MaterialTheme.typography.titleMedium)
        }
    }
}

/** Ряд кнопок-перемикачів для фільтрів і сортування. */
@Composable
fun <T> ChoiceRow(options: List<Pair<T, String>>, selected: T, onSelect: (T) -> Unit) {
    Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        options.forEach { (value, label) ->
            if (value == selected) Button(onClick = { onSelect(value) }) { Text(label) }
            else OutlinedButton(onClick = { onSelect(value) }) { Text(label) }
        }
    }
}
