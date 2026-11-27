package ua.kpi.practical_12.ui

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Snackbar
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
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import kotlinx.coroutines.delay
import ua.kpi.network.api.StationDto
import ua.kpi.network.mock.FailureMode
import ua.kpi.practical_12.AppDependencies
import ua.kpi.practical_12.viewmodel.ErrorsUiState
import ua.kpi.practical_12.viewmodel.ErrorsViewModel

@Composable
private fun Header(title: String, subtitle: String) {
    Column(Modifier.fillMaxWidth()) {
        Text(title, style = MaterialTheme.typography.headlineSmall, color = MaterialTheme.colorScheme.primary)
        Text(subtitle, style = MaterialTheme.typography.bodySmall)
    }
}

/** Перемикачі для демонстрації: імітація відсутності мережі та режим збою сервера. */
@Composable
private fun DemoControls(state: ErrorsUiState, vm: ErrorsViewModel, modes: List<FailureMode>) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text("Режим без мережі", Modifier.weight(1f)); Switch(state.offline, vm::setOffline)
    }
    Text("Відповідь сервера:", style = MaterialTheme.typography.labelLarge)
    Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        modes.forEach { m ->
            if (m == state.failureMode) Button(onClick = { vm.setFailureMode(m) }) { Text(m.title) }
            else OutlinedButton(onClick = { vm.setFailureMode(m) }) { Text(m.title) }
        }
    }
}

/** Список станцій. */
@Composable
private fun StationsList(list: List<StationDto>) {
    LazyColumn(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        items(list, key = { it.id }) { s ->
            Card(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(8.dp)) {
                    Text(s.name ?: "—", style = MaterialTheme.typography.titleMedium)
                    Text("${s.region} · ${s.turbines?.size ?: 0} турбін", style = MaterialTheme.typography.bodySmall)
                }
            }
        }
    }
}

/**
 * Snackbar поверх екрана: зникає через 4 с; для тимчасових помилок — кнопка «Повторити».
 */
@Composable
private fun SnackbarArea(state: ErrorsUiState, onDismiss: () -> Unit, onRetry: () -> Unit, content: @Composable () -> Unit) {
    Box(Modifier.fillMaxSize()) {
        content()
        state.snackbar?.let { msg ->
            LaunchedEffect(msg) { delay(4000); onDismiss() }
            Snackbar(
                modifier = Modifier.align(Alignment.BottomCenter).padding(12.dp),
                containerColor = if (msg.isError) MaterialTheme.colorScheme.errorContainer else MaterialTheme.colorScheme.secondaryContainer,
                contentColor = MaterialTheme.colorScheme.onSurface,
                action = if (msg.canRetry) { { TextButton(onClick = { onDismiss(); onRetry() }) { Text("Повторити") } } } else null
            ) { Text(msg.text) }
        }
    }
}

/** Діалог для критичних помилок (401/403). */
@Composable
private fun CriticalDialog(state: ErrorsUiState, onDismiss: () -> Unit) {
    state.dialog?.let { err ->
        AlertDialog(
            onDismissRequest = onDismiss,
            confirmButton = { TextButton(onClick = onDismiss) { Text("Зрозуміло") } },
            title = { Text("Доступ обмежено") },
            text = { Text(err.userMessage) }
        )
    }
}

private fun vmFactory(deps: AppDependencies) = { ErrorsViewModel(deps.repository, deps.monitor) }

/** Базовий рівень: перевірка введення і підключення перед запитом, повідомлення на екрані. */
@Composable
fun BasicErrorsScreen(deps: AppDependencies, vm: ErrorsViewModel = viewModel(key = "basic") { vmFactory(deps)() }, initialId: String = "1") {
    val state by vm.state.collectAsState()
    var id by remember { mutableStateOf(initialId) }
    Column(Modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Header("Дані станції", "Перевірка мережі та введення перед запитом")
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("Режим без мережі", Modifier.weight(1f)); Switch(state.offline, vm::setOffline)
        }
        OutlinedTextField(id, { id = it }, label = { Text("Номер станції (1–99)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
        Button(onClick = { vm.loadStation(id) }, enabled = !state.loading, modifier = Modifier.fillMaxWidth()) { Text("Завантажити") }
        if (state.loading) LinearProgressIndicator(Modifier.fillMaxWidth())
        state.inlineError?.let {
            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer), modifier = Modifier.fillMaxWidth()) {
                Text("⚠ $it", Modifier.padding(12.dp))
            }
        }
        state.station?.let { s ->
            Card(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(12.dp)) {
                    Text(s.name ?: "—", style = MaterialTheme.typography.titleMedium)
                    Text("${s.region} · ${s.turbines?.size ?: 0} турбін · ${s.turbines?.firstOrNull()?.model}")
                }
            }
        }
    }
}

/** Середній рівень: централізований обробник, журнал, Snackbar і діалог. */
@Composable
fun MediumErrorsScreen(deps: AppDependencies, vm: ErrorsViewModel = viewModel(key = "medium") { vmFactory(deps)() }) {
    val state by vm.state.collectAsState()
    SnackbarArea(state, vm::dismissSnackbar, { vm.loadStations(false) }) {
        Column(Modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Header("Станції: централізована обробка", "ErrorHandler → журнал → ViewModel → Snackbar/діалог")
            DemoControls(state, vm, listOf(FailureMode.NONE, FailureMode.HTTP_500, FailureMode.HTTP_404, FailureMode.HTTP_401, FailureMode.TIMEOUT, FailureMode.MALFORMED_JSON))
            Button(onClick = { vm.loadStations(false) }, enabled = !state.loading, modifier = Modifier.fillMaxWidth()) { Text("Завантажити станції") }
            if (state.loading) LinearProgressIndicator(Modifier.fillMaxWidth())
            StationsList(state.stations)
        }
    }
    CriticalDialog(state, vm::dismissDialog)
}

/** Просунутий рівень: автоматичні повтори, різні повідомлення для HTTP-кодів, журнал у файлі. */
@Composable
fun AdvancedErrorsScreen(deps: AppDependencies, vm: ErrorsViewModel = viewModel(key = "advanced") { vmFactory(deps)() }) {
    val state by vm.state.collectAsState()
    val journal by vm.journal.collectAsState()
    SnackbarArea(state, vm::dismissSnackbar, { vm.loadStations(true) }) {
        Column(Modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Header("Повтори та журнал помилок", "Retry 1 с → 2 с → 4 с для тимчасових помилок")
            DemoControls(state, vm, FailureMode.entries)
            Button(onClick = { vm.loadStations(true) }, enabled = !state.loading, modifier = Modifier.fillMaxWidth()) { Text("Завантажити з повторами") }
            if (state.loading) {
                LinearProgressIndicator(Modifier.fillMaxWidth())
                Text("Спроба ${state.attempt} з 3…", style = MaterialTheme.typography.bodySmall)
            }
            Text("Станцій: ${state.stations.size}", style = MaterialTheme.typography.labelLarge)
            JournalView(journal, vm::clearJournal)
        }
    }
    CriticalDialog(state, vm::dismissDialog)
}

/** Перегляд журналу помилок. */
@Composable
private fun JournalView(journal: List<String>, onClear: () -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text("Журнал помилок (${journal.size})", style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
        TextButton(onClick = onClear) { Text("Очистити") }
    }
    LazyColumn(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        items(journal) { Text(it, fontFamily = FontFamily.Monospace, style = MaterialTheme.typography.bodySmall) }
    }
}

/**
 * ДЗ: завантаження станцій ВЕС з перевіркою мережі, обробкою HTTP-кодів,
 * повідомленнями (Snackbar/діалог), повторами і журналом помилок.
 */
@Composable
fun HomeworkErrorsScreen(deps: AppDependencies, vm: ErrorsViewModel = viewModel(key = "homework") { vmFactory(deps)() }) {
    val state by vm.state.collectAsState()
    val journal by vm.journal.collectAsState()
    SnackbarArea(state, vm::dismissSnackbar, { vm.loadStations(true) }) {
        Column(Modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Header("Станції ВЕС України", "Повна обробка помилок мережевих запитів")
            DemoControls(state, vm, listOf(FailureMode.NONE, FailureMode.FLAKY, FailureMode.HTTP_503, FailureMode.HTTP_403, FailureMode.HTTP_429, FailureMode.OFFLINE))
            Button(onClick = { vm.loadStations(true) }, enabled = !state.loading, modifier = Modifier.fillMaxWidth()) { Text("Оновити дані") }
            if (state.loading) LinearProgressIndicator(Modifier.fillMaxWidth())
            Box(Modifier.weight(1f)) { StationsList(state.stations) }
            Text("Останні помилки:", style = MaterialTheme.typography.labelLarge)
            journal.take(3).forEach { Text(it, fontFamily = FontFamily.Monospace, style = MaterialTheme.typography.bodySmall) }
        }
    }
    CriticalDialog(state, vm::dismissDialog)
}
