package ua.kpi.practical_17.ui

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import ua.kpi.practical_17.viewmodel.SensorGroup
import ua.kpi.practical_17.viewmodel.SensorState
import ua.kpi.practical_17.viewmodel.SensorViewModel
import ua.kpi.practical_17.viewmodel.TableSort
import ua.kpi.sensors.ChartSeries
import ua.kpi.sensors.LiveLineChart
import ua.kpi.sensors.SensorKind
import ua.kpi.sensors.SensorSource

private val AXIS_COLORS = listOf(Color(0xFF1565C0), Color(0xFF2E7D32), Color(0xFFEF6C00))
private val timeFmt = SimpleDateFormat("HH:mm:ss", Locale.getDefault())

@Composable
private fun Header(title: String, subtitle: String) {
    Column(Modifier.fillMaxWidth()) {
        Text(title, style = MaterialTheme.typography.headlineSmall, color = MaterialTheme.colorScheme.primary)
        Text(subtitle, style = MaterialTheme.typography.bodySmall)
    }
}

/** Автоматичний запуск датчиків при відкритті екрана і зупинка при закритті. */
@Composable
private fun AutoStart(vm: SensorViewModel, kinds: Set<SensorKind>, enabled: Boolean) {
    if (!enabled) return
    DisposableEffect(Unit) {
        vm.start(kinds)
        onDispose { vm.stop() }
    }
}

@Composable
private fun StartStop(running: Boolean, onStart: () -> Unit, onStop: () -> Unit) {
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Button(onClick = onStart, enabled = !running, modifier = Modifier.weight(1f)) { Text("Старт") }
        OutlinedButton(onClick = onStop, enabled = running, modifier = Modifier.weight(1f)) { Text("Стоп") }
    }
}

private fun fmt(v: Float) = if (kotlin.math.abs(v) >= 100) "%.0f".format(v) else "%.2f".format(v)

/** Картка датчика: поточні значення по осях, опис і графік. */
@Composable
fun SensorCard(kind: SensorKind, state: SensorState, threshold: Float? = null) {
    val hist = state.history[kind].orEmpty()
    val last = hist.lastOrNull()
    Card(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text(kind.title, style = MaterialTheme.typography.titleMedium)
                Text(last?.let { "${fmt(it.magnitude)} ${kind.unit}" } ?: "—", fontWeight = FontWeight.SemiBold)
            }
            Text(kind.description, style = MaterialTheme.typography.bodySmall)
            if (kind.axes == 3 && last != null) {
                Text("X ${fmt(last.values[0])} · Y ${fmt(last.values[1])} · Z ${fmt(last.values[2])}", style = MaterialTheme.typography.bodySmall)
            }
            LiveLineChart(
                (0 until kind.axes).map { a -> ChartSeries(hist.map { it.values[a] }, AXIS_COLORS[a]) },
                height = 80.dp, threshold = threshold
            )
            state.invalid[kind]?.let { Text("Відкинуто некоректних значень: $it", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.error) }
        }
    }
}

/** Базовий рівень: один датчик (акселерометр), графік і список значень у реальному часі. */
@Composable
fun BasicSensorScreen(source: SensorSource, autoStart: Boolean = true, vm: SensorViewModel = viewModel(key = "basic") { SensorViewModel(source) }) {
    val state by vm.state.collectAsState()
    AutoStart(vm, setOf(SensorKind.ACCELEROMETER), autoStart)
    val hist = state.history[SensorKind.ACCELEROMETER].orEmpty()
    Column(Modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Header("Акселерометр", "SensorManager → callbackFlow → StateFlow → Compose")
        StartStop(state.running, { vm.start(setOf(SensorKind.ACCELEROMETER)) }, vm::stop)
        Text("Синій — X, зелений — Y, помаранчевий — Z", style = MaterialTheme.typography.bodySmall)
        LiveLineChart((0..2).map { a -> ChartSeries(hist.map { it.values[a] }, AXIS_COLORS[a]) }, height = 160.dp)
        LazyColumn {
            items(hist.reversed()) { s ->
                Text("${timeFmt.format(Date(s.timeMs))}   X %.2f   Y %.2f   Z %.2f".format(s.values[0], s.values[1], s.values[2]),
                    style = MaterialTheme.typography.bodySmall)
            }
        }
    }
}

private val MEDIUM_KINDS = setOf(SensorKind.ACCELEROMETER, SensorKind.GYROSCOPE, SensorKind.LIGHT)

/** Середній рівень: кілька датчиків одночасно, картки з описом і графіками. */
@Composable
fun MediumSensorScreen(source: SensorSource, autoStart: Boolean = true, vm: SensorViewModel = viewModel(key = "medium") { SensorViewModel(source) }) {
    val state by vm.state.collectAsState()
    AutoStart(vm, MEDIUM_KINDS, autoStart)
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Header("Сенсори телефону", "Акселерометр, гіроскоп і освітленість одночасно")
        StartStop(state.running, { vm.start(MEDIUM_KINDS) }, vm::stop)
        MEDIUM_KINDS.forEach { SensorCard(it, state) }
    }
}

/**
 * Просунутий рівень: інтерактивна панель — вибір датчиків, порогові значення для сповіщень,
 * таблиця з фільтром за групою і сортуванням, журнал перевищень.
 */
@Composable
fun AdvancedSensorScreen(source: SensorSource, autoStart: Boolean = true, vm: SensorViewModel = viewModel(key = "advanced") {
    SensorViewModel(source).apply { setThreshold(SensorKind.BATTERY_TEMPERATURE, 35f); setThreshold(SensorKind.ACCELEROMETER, 11f) }
}) {
    val state by vm.state.collectAsState()
    AutoStart(vm, setOf(SensorKind.ACCELEROMETER, SensorKind.BATTERY_TEMPERATURE, SensorKind.LIGHT), autoStart)
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Header("Панель моніторингу", "Вибір датчиків · пороги · фільтр і сортування")
        Text("Датчики:", style = MaterialTheme.typography.labelLarge)
        SensorKind.entries.chunked(2).forEach { pair ->
            Row {
                pair.forEach { k ->
                    Row(Modifier.weight(1f), verticalAlignment = Alignment.CenterVertically) {
                        Checkbox(checked = k in state.active, onCheckedChange = { vm.toggle(k) })
                        Text(k.title, style = MaterialTheme.typography.bodySmall)
                    }
                }
            }
        }
        StartStop(state.running, { vm.start(state.active) }, vm::stop)
        HorizontalDivider()
        // Пороги для активних датчиків
        state.active.sortedBy { it.ordinal }.forEach { k ->
            val th = state.thresholds[k] ?: thresholdRange(k).let { (it.start + it.endInclusive) / 2 }
            Text("Поріг «${k.title}»: ${fmt(th)} ${k.unit}", style = MaterialTheme.typography.bodySmall)
            Slider(th, { vm.setThreshold(k, it) }, valueRange = thresholdRange(k))
        }
        // Таблиця з фільтром і сортуванням
        Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            SensorGroup.entries.forEach { g -> Choice(g.title, state.group == g) { vm.setGroup(g) } }
            TableSort.entries.forEach { s -> Choice("↕ ${s.title}", state.sort == s) { vm.setSort(s) } }
        }
        SensorTable(state)
        state.active.filter { it in state.group.kinds }.sortedBy { it.ordinal }.forEach { SensorCard(it, state, state.thresholds[it]) }
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("Перевищення порогів (${state.alerts.size})", style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
            TextButton(onClick = vm::clearAlerts) { Text("Очистити") }
        }
        state.alerts.forEach { a ->
            Text("⚠ ${timeFmt.format(Date(a.timeMs))} ${a.kind.title}: ${fmt(a.value)} > ${fmt(a.threshold)} ${a.kind.unit}",
                color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
        }
    }
}

/** Зручний діапазон повзунка порогу. */
private fun thresholdRange(k: SensorKind): ClosedFloatingPointRange<Float> = when (k) {
    SensorKind.ACCELEROMETER -> 0f..30f
    SensorKind.GYROSCOPE -> 0f..5f
    SensorKind.LIGHT -> 0f..2000f
    SensorKind.MAGNETOMETER -> 0f..200f
    SensorKind.BATTERY_TEMPERATURE -> 20f..60f
    SensorKind.BATTERY_VOLTAGE -> 3f..4.5f
    SensorKind.BATTERY_CURRENT -> 0f..3000f
}

@Composable
private fun Choice(label: String, on: Boolean, onClick: () -> Unit) {
    if (on) Button(onClick = onClick) { Text(label) } else OutlinedButton(onClick = onClick) { Text(label) }
}

/** Таблиця останніх значень: фільтр за групою, сортування за назвою, значенням або відсотком діапазону. */
@Composable
private fun SensorTable(state: SensorState) {
    val rows = state.active.filter { it in state.group.kinds }.mapNotNull { k -> state.latest(k)?.let { k to it.magnitude } }
        .let { l ->
            when (state.sort) {
                TableSort.NAME -> l.sortedBy { it.first.title }
                TableSort.VALUE -> l.sortedByDescending { it.second }
                TableSort.RANGE -> l.sortedByDescending { (k, v) -> (v - k.range.start) / (k.range.endInclusive - k.range.start) }
            }
        }
    Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer), modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(8.dp)) {
            Row { Text("Датчик", Modifier.weight(1.4f), fontWeight = FontWeight.Bold); Text("Значення", Modifier.weight(1f), fontWeight = FontWeight.Bold); Text("Поріг", Modifier.weight(0.8f), fontWeight = FontWeight.Bold) }
            if (rows.isEmpty()) Text("Немає даних для обраної групи", style = MaterialTheme.typography.bodySmall)
            rows.forEach { (k, v) ->
                val th = state.thresholds[k]
                Row {
                    Text(k.title, Modifier.weight(1.4f), style = MaterialTheme.typography.bodySmall)
                    Text("${fmt(v)} ${k.unit}", Modifier.weight(1f), style = MaterialTheme.typography.bodySmall,
                        color = if (th != null && v > th) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurface)
                    Text(th?.let { fmt(it) } ?: "—", Modifier.weight(0.8f), style = MaterialTheme.typography.bodySmall)
                }
            }
        }
    }
}

private val BATTERY_KINDS = setOf(SensorKind.BATTERY_TEMPERATURE, SensorKind.BATTERY_VOLTAGE, SensorKind.BATTERY_CURRENT)

/**
 * ДЗ: моніторинг «енергетичного об'єкта» — акумулятора телефону: температура, напруга, струм
 * у реальному часі (StateFlow), перевірка коректності, таблиця і графіки, розрахунок потужності P = U·I.
 */
@Composable
fun HomeworkBatteryScreen(source: SensorSource, autoStart: Boolean = true, vm: SensorViewModel = viewModel(key = "homework") { SensorViewModel(source) }) {
    val state by vm.state.collectAsState()
    AutoStart(vm, BATTERY_KINDS, autoStart)
    val u = state.latest(SensorKind.BATTERY_VOLTAGE)?.magnitude
    val i = state.latest(SensorKind.BATTERY_CURRENT)?.magnitude
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Header("Телеметрія акумулятора", "Температура · напруга · струм (BatteryManager)")
        StartStop(state.running, { vm.start(BATTERY_KINDS) }, vm::stop)
        Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer), modifier = Modifier.fillMaxWidth()) {
            Column(Modifier.padding(10.dp)) {
                Text("Потужність P = U · I", style = MaterialTheme.typography.labelLarge)
                Text(if (u != null && i != null) "%.2f Вт (%s)".format(kotlin.math.abs(u * i / 1000), if (i < 0) "розряд" else "заряд") else "—",
                    style = MaterialTheme.typography.headlineSmall)
            }
        }
        BATTERY_KINDS.forEach { SensorCard(it, state) }
    }
}
