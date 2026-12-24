package ua.kpi.practical_18.ui

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import ua.kpi.practical_18.notifications.AppNotification
import ua.kpi.practical_18.notifications.Category
import ua.kpi.practical_18.notifications.NotifStatus
import ua.kpi.practical_18.notifications.Notifier
import ua.kpi.practical_18.viewmodel.NotificationsViewModel
import ua.kpi.sensors.SensorSource

private val timeFmt = SimpleDateFormat("HH:mm:ss", Locale.getDefault())

@Composable
private fun Header(title: String, subtitle: String) {
    Column(Modifier.fillMaxWidth()) {
        Text(title, style = MaterialTheme.typography.headlineSmall, color = MaterialTheme.colorScheme.primary)
        Text(subtitle, style = MaterialTheme.typography.bodySmall)
    }
}

/** Запит дозволу POST_NOTIFICATIONS (Android 13+); без нього система не покаже сповіщення. */
@Composable
private fun NotificationPermission(notifier: Notifier, ask: Boolean) {
    if (!ask || Build.VERSION.SDK_INT < 33) return
    var granted by remember { mutableStateOf(notifier.hasPermission()) }
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted = it }
    LaunchedEffect(Unit) { if (!granted) launcher.launch(Manifest.permission.POST_NOTIFICATIONS) }
    if (!granted) {
        Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer), modifier = Modifier.fillMaxWidth()) {
            Row(Modifier.padding(8.dp), verticalAlignment = Alignment.CenterVertically) {
                Text("Сповіщення заборонено — система їх не покаже", Modifier.weight(1f), style = MaterialTheme.typography.bodySmall)
                TextButton(onClick = { launcher.launch(Manifest.permission.POST_NOTIFICATIONS) }) { Text("Дозволити") }
            }
        }
    }
}

private fun statusColor(s: NotifStatus) = when (s) {
    NotifStatus.SCHEDULED -> Color(0xFF6A1B9A); NotifStatus.SHOWN -> Color(0xFF1565C0); NotifStatus.CONFIRMED -> Color(0xFF2E7D32)
    NotifStatus.SNOOZED -> Color(0xFFEF6C00); NotifStatus.OPENED -> Color(0xFF455A64)
}

/** Картка сповіщення у застосунку; для інтерактивних — ті самі дії, що й у шторці. */
@Composable
private fun NotificationCard(n: AppNotification, vm: NotificationsViewModel? = null) {
    Card(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text(n.title, style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
                Text(n.status.title, color = statusColor(n.status), style = MaterialTheme.typography.labelMedium)
            }
            Text(n.text, style = MaterialTheme.typography.bodySmall)
            Text("${n.category.title} · ${timeFmt.format(Date(n.timeMs))}", style = MaterialTheme.typography.labelSmall)
            if (vm != null && n.interactive && n.status == NotifStatus.SHOWN) {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Button(onClick = { vm.confirm(n.id) }) { Text("Підтвердити") }
                    OutlinedButton(onClick = { vm.snooze(n.id) }) { Text("Відкласти") }
                    TextButton(onClick = { vm.opened(n.id) }) { Text("Деталі") }
                }
            }
        }
    }
}

@Composable
private fun MessageLine(text: String?) { text?.let { Text(it, color = MaterialTheme.colorScheme.secondary, style = MaterialTheme.typography.bodySmall) } }

private fun vmOf(notifier: Notifier, sensors: SensorSource) = { NotificationsViewModel(notifier, sensors) }

/** Базовий рівень: сповіщення за кнопкою і після завершення таймера (NotificationManager). */
@Composable
fun BasicNotifScreen(notifier: Notifier, sensors: SensorSource, ask: Boolean = true, vm: NotificationsViewModel = viewModel(key = "basic") { vmOf(notifier, sensors)() }) {
    val state by vm.state.collectAsState()
    val items by vm.items.collectAsState()
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Header("Локальні сповіщення", "Кнопка або завершення таймера → Notification")
        NotificationPermission(notifier, ask)
        Button(onClick = { vm.notifyNow() }, modifier = Modifier.fillMaxWidth()) { Text("Надіслати сповіщення зараз") }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedButton(onClick = { vm.startTimer(5) }, modifier = Modifier.weight(1f)) { Text("Таймер 5 с") }
            OutlinedButton(onClick = { vm.startTimer(15) }, modifier = Modifier.weight(1f)) { Text("Таймер 15 с") }
        }
        state.countdown?.let { Text("До сповіщення: $it с", style = MaterialTheme.typography.headlineSmall) }
        items.take(6).forEach { NotificationCard(it) }
    }
}

/** Середній рівень: кілька запланованих сповіщень, категорії = канали з пріоритетом і звуком, фільтр. */
@Composable
fun MediumNotifScreen(notifier: Notifier, sensors: SensorSource, ask: Boolean = true, vm: NotificationsViewModel = viewModel(key = "medium") { vmOf(notifier, sensors)() }) {
    val state by vm.state.collectAsState()
    val items by vm.items.collectAsState()
    var filter by remember { mutableStateOf<Category?>(null) }
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Header("Категорії та планування", "Notification Channels · WorkManager")
        NotificationPermission(notifier, ask)
        Category.entries.forEach { c ->
            Row(verticalAlignment = Alignment.CenterVertically) {
                Checkbox(checked = c in state.categories, onCheckedChange = { vm.setCategory(c, it) })
                Column(Modifier.weight(1f)) {
                    Text(c.title, style = MaterialTheme.typography.bodyLarge)
                    Text(c.description + if (c.important) " · високий пріоритет, звук" else " · звичайний пріоритет", style = MaterialTheme.typography.bodySmall)
                }
            }
        }
        Button(onClick = vm::scheduleDemo, modifier = Modifier.fillMaxWidth()) { Text("Запланувати 3 сповіщення (5, 10, 15 с)") }
        MessageLine(state.message)
        Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            (listOf<Category?>(null) + Category.entries).forEach { c ->
                val label = c?.title ?: "Усі"
                if (filter == c) Button(onClick = { filter = c }) { Text(label) } else OutlinedButton(onClick = { filter = c }) { Text(label) }
            }
        }
        items.filter { filter == null || it.category == filter }.forEach { NotificationCard(it) }
    }
}

/**
 * Просунутий рівень: інтерактивні сповіщення з діями, кілька одночасно,
 * синхронізація статусів між шторкою і застосунком, дані датчика в реальному часі, push у форматі FCM.
 */
@Composable
fun AdvancedNotifScreen(notifier: Notifier, sensors: SensorSource, ask: Boolean = true, vm: NotificationsViewModel = viewModel(key = "advanced") { vmOf(notifier, sensors)() }) {
    val state by vm.state.collectAsState()
    val items by vm.items.collectAsState()
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Header("Інтерактивні сповіщення", "Дії в шторці ↔ статуси в застосунку · датчик · push")
        NotificationPermission(notifier, ask)
        Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer), modifier = Modifier.fillMaxWidth()) {
            Row(Modifier.padding(10.dp), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text("Температура батареї СНЕ (датчик)", style = MaterialTheme.typography.labelLarge)
                    Text(state.temperature?.let { "%.1f °C · поріг %.0f °C".format(it, state.threshold) } ?: "моніторинг вимкнено", style = MaterialTheme.typography.titleMedium)
                }
                Switch(state.monitoring, { if (it) vm.startMonitoring() else vm.stopMonitoring() })
            }
        }
        Slider(state.threshold, vm::setThreshold, valueRange = 25f..50f)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(onClick = vm::showInteractive, modifier = Modifier.weight(1f)) { Text("2 інтерактивні") }
            OutlinedButton(onClick = { vm.receivePush() }, modifier = Modifier.weight(1f)) { Text("Імітувати push") }
        }
        val counts = NotifStatus.entries.map { s -> s to items.count { it.status == s } }.filter { it.second > 0 }
        Text("Статуси: " + counts.joinToString { "${it.first.title} ${it.second}" }, style = MaterialTheme.typography.bodySmall)
        items.forEach { NotificationCard(it, vm) }
        if (items.isNotEmpty()) TextButton(onClick = vm::clearAll) { Text("Очистити список") }
    }
}

/**
 * ДЗ: сповіщення на заданий час і за подією (таймер, перевищення температури датчика),
 * загальний вимикач сповіщень, інформація про активність датчика.
 */
@Composable
fun HomeworkNotifScreen(notifier: Notifier, sensors: SensorSource, ask: Boolean = true, vm: NotificationsViewModel = viewModel(key = "homework") { vmOf(notifier, sensors)() }) {
    val state by vm.state.collectAsState()
    val items by vm.items.collectAsState()
    var minutes by remember { mutableStateOf("1") }
    var text by remember { mutableStateOf("Перевірити виробіток ВЕС за зміну") }
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Header("Сповіщення ВЕС «Вітер-4»", "На час · за таймером · за даними датчика")
        NotificationPermission(notifier, ask)
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("Сповіщення увімкнено", Modifier.weight(1f), style = MaterialTheme.typography.titleMedium); Switch(state.enabled, vm::setEnabled)
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            OutlinedTextField(minutes, { minutes = it }, label = { Text("Через, хв") }, singleLine = true, modifier = Modifier.weight(1f))
            OutlinedTextField(text, { text = it }, label = { Text("Текст") }, singleLine = true, modifier = Modifier.weight(2f))
        }
        Button(onClick = { vm.scheduleIn(minutes, text) }, enabled = state.enabled, modifier = Modifier.fillMaxWidth()) { Text("Запланувати нагадування") }
        OutlinedButton(onClick = { vm.startTimer(10) }, enabled = state.enabled, modifier = Modifier.fillMaxWidth()) {
            Text(state.countdown?.let { "Таймер: $it с" } ?: "Подія: таймер 10 с")
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text("Датчик температури батареї", style = MaterialTheme.typography.bodyLarge)
                Text(state.temperature?.let { "Зараз %.1f °C, поріг %.0f °C".format(it, state.threshold) } ?: "Неактивний", style = MaterialTheme.typography.bodySmall)
            }
            Switch(state.monitoring, { if (it) vm.startMonitoring() else vm.stopMonitoring() }, enabled = state.enabled)
        }
        MessageLine(state.message)
        Text("Журнал (${items.size})", style = MaterialTheme.typography.titleMedium)
        items.forEach { NotificationCard(it, vm) }
    }
}
