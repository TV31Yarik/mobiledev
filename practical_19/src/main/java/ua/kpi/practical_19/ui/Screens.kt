package ua.kpi.practical_19.ui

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
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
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
import ua.kpi.practical_19.charts.BarChart
import ua.kpi.practical_19.charts.ChartStyle
import ua.kpi.practical_19.charts.LineChart
import ua.kpi.practical_19.data.Interval
import ua.kpi.practical_19.data.Zone
import ua.kpi.practical_19.data.aggregate
import ua.kpi.practical_19.data.stats
import ua.kpi.practical_19.viewmodel.EnergyViewModel

@Composable
private fun Header(title: String, subtitle: String) {
    Column(Modifier.fillMaxWidth()) {
        Text(title, style = MaterialTheme.typography.headlineSmall, color = MaterialTheme.colorScheme.primary)
        Text(subtitle, style = MaterialTheme.typography.bodySmall)
    }
}

@Composable
private fun Tile(title: String, value: String, modifier: Modifier) {
    Card(modifier, colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer)) {
        Column(Modifier.padding(8.dp)) {
            Text(title, style = MaterialTheme.typography.labelMedium)
            Text(value, style = MaterialTheme.typography.titleMedium)
        }
    }
}

@Composable
private fun Toggle(label: String, on: Boolean, onClick: () -> Unit) {
    if (on) Button(onClick = onClick) { Text(label) } else OutlinedButton(onClick = onClick) { Text(label) }
}

/** Базовий рівень: лінійний графік зміни енергоспоживання за добу. */
@Composable
fun BasicChartScreen(vm: EnergyViewModel = viewModel(key = "basic") { EnergyViewModel() }) {
    val s by vm.state.collectAsState()
    val day = s.points.takeLast(24)
    Column(Modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Header("Енергоспоживання за добу", "Власні потреби ВЕС «Вітер-4», кВт·год")
        LineChart(day.map { "%02d".format(it.hour % 24) }, day.map { it.consumptionKwh }, height = 260.dp)
        Text("Споживання зростає вдень (охолодження обладнання, адмінкорпус) і знижується вночі.", style = MaterialTheme.typography.bodySmall)
    }
}

/** Середній рівень: стовпчиковий графік порівняння зон з підказкою при натисканні. */
@Composable
fun MediumChartScreen(vm: EnergyViewModel = viewModel(key = "medium") { EnergyViewModel() }, initialSelected: Int? = null) {
    val s by vm.state.collectAsState()
    var selected by remember { mutableStateOf(initialSelected) }
    var interval by remember { mutableStateOf(Interval.DAY) }
    val window = s.points.takeLast(interval.hours)
    val zones = Zone.entries
    val totals = zones.map { z -> window.sumOf { it.byZone[z] ?: 0.0 } }
    val sum = totals.sum()
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Header("Споживання за зонами", "Натисніть стовпчик, щоб побачити деталі")
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) { Interval.entries.forEach { i -> Toggle(i.title, interval == i) { interval = i; selected = null } } }
        BarChart(zones.map { it.title.take(6) }, totals, height = 260.dp, selected = selected, onSelect = { selected = it },
            details = { i -> "${zones[i].title}: %.0f кВт·год (%.0f%%)".format(totals[i], totals[i] / sum * 100) })
        zones.forEachIndexed { i, z ->
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text(z.title, color = if (i == selected) Color(0xFFEF6C00) else MaterialTheme.colorScheme.onSurface)
                Text("%.0f кВт·год · %.0f%%".format(totals[i], totals[i] / sum * 100))
            }
        }
    }
}

/**
 * Просунутий рівень: лінійний і стовпчиковий графік одного набору даних одночасно,
 * зміна інтервалу, масштабування (жест «щипок» і кнопки), середнє/пікове/мінімальне.
 */
@Composable
fun AdvancedChartScreen(vm: EnergyViewModel = viewModel(key = "advanced") { EnergyViewModel() }) {
    val s by vm.state.collectAsState()
    val agg = s.window.aggregate(s.interval)
    val st = s.window.stats()
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Header("Аналітика енергоспоживання", "Лінія + стовпчики · інтервал · масштаб")
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) { Interval.entries.forEach { i -> Toggle(i.title, s.interval == i) { vm.setInterval(i) } } }
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            Tile("Середнє", "%.0f".format(st.avg), Modifier.weight(1f))
            Tile("Пік", "%.0f".format(st.peak), Modifier.weight(1f))
            Tile("Мінімум", "%.0f".format(st.min), Modifier.weight(1f))
            Tile("Разом, МВт·год", "%.1f".format(st.total / 1000), Modifier.weight(1.2f))
        }
        Text("Пікове споживання: ${st.peakLabel}", style = MaterialTheme.typography.bodySmall)
        // Комбінований графік: стовпчики (агреговані значення) + лінія виробітку для того ж періоду
        val gen = if (s.interval == Interval.DAY) s.window.map { it.generationMwh * 10 } else s.window.chunked(24).map { d -> d.sumOf { it.generationMwh } * 10 }
        BarChart(agg.map { it.first }, agg.map { it.second }, height = 200.dp, line = gen, selected = s.selected, onSelect = vm::select,
            details = { i -> "${agg[i].first}: споживання %.0f, виробіток %.0f МВт·год".format(agg[i].second, gen[i] / 10) },
            style = ChartStyle(barColor = Color(0xFF90CAF9), lineColor = Color(0xFF2E7D32)))
        Text("Стовпчики — споживання, лінія — виробіток станції (×10 для масштабу)", style = MaterialTheme.typography.labelSmall)
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            Text("Масштаб ×%.1f".format(s.zoom), Modifier.weight(1f))
            OutlinedButton(onClick = vm::zoomOut) { Text("−") }
            OutlinedButton(onClick = vm::zoomIn) { Text("+") }
        }
        LineChart(agg.map { it.first }, agg.map { it.second }, height = 200.dp, selected = s.selected, onSelect = vm::select,
            zoom = s.zoom, offset = s.offset, onZoom = vm::setZoom, average = st.avg * (if (s.interval == Interval.DAY) 1 else 24))
        Text("Пунктир — середнє значення; щипок двома пальцями — масштаб, рух — зсув", style = MaterialTheme.typography.labelSmall)
    }
}

/** ДЗ: лінійний і стовпчиковий графіки з масштабуванням, підказками і «живим» оновленням через StateFlow. */
@Composable
fun HomeworkChartScreen(vm: EnergyViewModel = viewModel(key = "homework") { EnergyViewModel() }) {
    val s by vm.state.collectAsState()
    val day = s.points.takeLast(24)
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Header("Енергоспоживання ВЕС", "Оновлення в реальному часі · масштаб · підказки")
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("Живі дані (нова година кожні 2 с)", Modifier.weight(1f)); Switch(s.live, vm::setLive)
        }
        Text("Останній запис: ${day.last().label} — %.0f кВт·год".format(day.last().consumptionKwh), style = MaterialTheme.typography.bodySmall)
        Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
            Text("Масштаб ×%.1f".format(s.zoom)); OutlinedButton(onClick = vm::zoomOut) { Text("−") }; OutlinedButton(onClick = vm::zoomIn) { Text("+") }
        }
        LineChart(day.map { "%02d".format(it.hour % 24) }, day.map { it.consumptionKwh }, height = 220.dp,
            selected = s.selected, onSelect = vm::select, zoom = s.zoom, offset = s.offset, onZoom = vm::setZoom, average = day.stats().avg)
        BarChart(day.map { "%02d".format(it.hour % 24) }, day.map { it.generationMwh }, height = 180.dp, unit = "МВт·год",
            selected = s.selected, onSelect = vm::select, style = ChartStyle(barColor = Color(0xFF81C784)))
        Text("Вгорі — споживання власних потреб, внизу — погодинний виробіток станції. Вибір точки синхронізовано.", style = MaterialTheme.typography.labelSmall)
    }
}
