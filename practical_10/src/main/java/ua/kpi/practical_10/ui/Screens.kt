@file:Suppress("UNCHECKED_CAST")

package ua.kpi.practical_10.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import ua.kpi.core.data.WindTurbineModel
import ua.kpi.practical_10.data.HourPoint
import ua.kpi.practical_10.data.Loaded
import ua.kpi.practical_10.data.WindForecast
import ua.kpi.practical_10.data.StationForecast
import ua.kpi.practical_10.data.WindRepository
import ua.kpi.practical_10.data.directionName
import ua.kpi.practical_10.viewmodel.ForecastViewModel
import ua.kpi.practical_10.viewmodel.StationSort
import ua.kpi.practical_10.viewmodel.StationsViewModel
import ua.kpi.practical_10.viewmodel.UiState

@Composable
private fun Header(title: String, subtitle: String) {
    Column(Modifier.fillMaxWidth()) {
        Text(title, style = MaterialTheme.typography.headlineSmall, color = MaterialTheme.colorScheme.primary)
        Text(subtitle, style = MaterialTheme.typography.bodySmall)
    }
}

/** Індикатори стану: завантаження та помилка з кнопкою повтору. */
@Composable
private fun <T> StateBanner(state: UiState<T>, onRetry: () -> Unit) {
    when (state) {
        UiState.Loading -> Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            CircularProgressIndicator(Modifier.height(24.dp)); Text("Завантаження даних…")
        }
        is UiState.Error -> Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer), modifier = Modifier.fillMaxWidth()) {
            Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                Text(state.message, Modifier.weight(1f))
                OutlinedButton(onClick = onRetry) { Text("Повторити") }
            }
        }
        else -> Unit
    }
}

/** Рядок таблиці прогнозу. */
@Composable
private fun HourRow(h: HourPoint, highlight: Boolean = false) {
    val working = h.windSpeed >= WindTurbineModel.CUT_IN_SPEED && h.windSpeed <= WindTurbineModel.CUT_OUT_SPEED
    Row(
        Modifier.fillMaxWidth().background(if (highlight) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.background).padding(vertical = 3.dp),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(h.label, Modifier.weight(1.3f))
        Text("%.1f м/с".format(h.windSpeed), Modifier.weight(1f), fontWeight = FontWeight.SemiBold,
            color = if (working) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.error)
        Text(directionName(h.direction), Modifier.weight(0.7f))
        Text(h.temperature?.let { "%.0f°C".format(it) } ?: "—", Modifier.weight(0.7f))
    }
}

/** Базовий рівень: один REST-endpoint (Open-Meteo), відображення JSON-даних простим списком. */
@Composable
fun BasicForecastScreen(repository: WindRepository, autoLoad: Boolean = true, vm: ForecastViewModel = viewModel(key = "basic") { ForecastViewModel(repository) }) {
    val state by vm.state.collectAsState()
    LaunchedEffect(Unit) { if (autoLoad) vm.load() }
    Column(Modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Header("Прогноз вітру на 80 м", "GET api.open-meteo.com/v1/forecast · ВЕС «Вітер-4»")
        Button(onClick = { vm.load() }, enabled = state !is UiState.Loading) { Text("Завантажити прогноз") }
        StateBanner(state) { vm.load() }
        (state as? UiState.Success<WindForecast>)?.data?.let { f ->
            Text("Координати %.2f, %.2f · %s · отримано %d год".format(f.latitude, f.longitude, f.timezone, f.hours.size), style = MaterialTheme.typography.bodySmall)
            LazyColumn { items(f.hours.take(24)) { HourRow(it) } }
        }
    }
}

/** Середній рівень: кілька endpoint-ів (станції + прогнози), кеш з TTL, фільтр і сортування. */
@Composable
fun MediumStationsScreen(repository: WindRepository, autoLoad: Boolean = true, vm: StationsViewModel = viewModel(key = "medium") { StationsViewModel(repository, resilient = false) }) {
    val state by vm.state.collectAsState()
    val visible by vm.visible.collectAsState(initial = emptyList())
    val region by vm.region.collectAsState()
    val sort by vm.sort.collectAsState()
    LaunchedEffect(Unit) { if (autoLoad) vm.load() }
    val all = (state as? UiState.Success<Loaded<List<StationForecast>>>)?.data
    Column(Modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Header("Станції та прогноз", "GET /stations (вкладені об'єкти) + Open-Meteo для кожної")
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            Button(onClick = { vm.load(false) }) { Text("Оновити") }
            OutlinedButton(onClick = { vm.load(true) }) { Text("Без кешу") }
            all?.let { Text(if (it.fromCache) "з кешу" else "з сервера", style = MaterialTheme.typography.bodySmall) }
        }
        StateBanner(state) { vm.load(true) }
        val regions = all?.data.orEmpty().map { it.station.region }.distinct().sorted()
        Choice(listOf("" to "Усі") + regions.map { it to it.removeSuffix(" обл.") }, region, vm::setRegion)
        Choice(StationSort.entries.map { it to it.title }, sort, vm::setSort)
        LazyColumn(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            items(visible, key = { it.station.id }) { sf ->
                Card(Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(10.dp)) {
                        Text(sf.station.name, style = MaterialTheme.typography.titleMedium)
                        Text("${sf.station.region} · ${sf.station.turbineCount} × ${sf.station.model} · %.0f МВт".format(sf.station.installedMw), style = MaterialTheme.typography.bodySmall)
                        Text("Зараз %.1f м/с · за добу %.0f МВт·год".format(sf.currentWind, sf.energy24hMwh), color = MaterialTheme.colorScheme.secondary)
                    }
                }
            }
        }
    }
}

/**
 * Просунутий рівень: паралельні запити, повтори з затримкою, офлайн-кеш,
 * бізнес-логіка (виробіток, пік, КВВП), адаптивні картки з графіком.
 */
@Composable
fun AdvancedStationsScreen(repository: WindRepository, autoLoad: Boolean = true, vm: StationsViewModel = viewModel(key = "advanced") { StationsViewModel(repository, resilient = true) }) {
    val state by vm.state.collectAsState()
    val visible by vm.visible.collectAsState(initial = emptyList())
    val sort by vm.sort.collectAsState()
    LaunchedEffect(Unit) { if (autoLoad) vm.load() }
    val loaded = (state as? UiState.Success<Loaded<List<StationForecast>>>)?.data
    Column(Modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Header("Прогноз виробітку ВЕС України", "Паралельні запити · повтори · офлайн-кеш")
        loaded?.let {
            val time = SimpleDateFormat("dd.MM HH:mm", Locale.getDefault()).format(Date(it.time))
            Text(
                (if (it.fromCache) "ОФЛАЙН: показано збережені дані від $time" else "Онлайн, оновлено $time") + " · спроб: ${it.attempts}",
                color = if (it.fromCache) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.secondary,
                style = MaterialTheme.typography.bodySmall
            )
            Text("Сумарно за добу: %.0f МВт·год".format(visible.sumOf { s -> s.energy24hMwh }), fontWeight = FontWeight.SemiBold)
        }
        StateBanner(state) { vm.load() }
        Choice(StationSort.entries.map { it to it.title }, sort, vm::setSort)
        LazyVerticalGrid(GridCells.Adaptive(300.dp), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            items(visible, key = { it.station.id }) { StationCard(it) }
        }
    }
}

/** Картка станції з обчисленими показниками та графіком потужності на 24 год. */
@Composable
private fun StationCard(sf: StationForecast) {
    Card(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text(sf.station.name, style = MaterialTheme.typography.titleMedium)
                Text("КВВП %.0f%%".format(sf.capacityFactor), color = MaterialTheme.colorScheme.secondary)
            }
            Text("%.0f МВт·год за добу · пік %.0f МВт · вітер %.1f м/с".format(sf.energy24hMwh, sf.peakMw, sf.avgWind), style = MaterialTheme.typography.bodySmall)
            val color = MaterialTheme.colorScheme.primary
            val values = sf.hourlyPowerMw
            val max = sf.station.installedMw.coerceAtLeast(1.0)
            Canvas(Modifier.fillMaxWidth().height(44.dp)) {
                if (values.isEmpty()) return@Canvas
                val w = size.width / values.size
                values.forEachIndexed { i, p ->
                    val h = (p / max).toFloat().coerceIn(0f, 1f) * size.height
                    drawLine(color, Offset(i * w + w / 2, size.height), Offset(i * w + w / 2, size.height - h), strokeWidth = w * 0.6f)
                }
            }
        }
    }
}

/** ДЗ: таблиця погодинного прогнозу з перевіркою даних, фільтром і сортуванням. */
@Composable
fun HomeworkForecastScreen(repository: WindRepository, autoLoad: Boolean = true, vm: ForecastViewModel = viewModel(key = "homework") { ForecastViewModel(repository) }) {
    val state by vm.state.collectAsState()
    val onlyWorking by vm.onlyWorking.collectAsState()
    val bySpeed by vm.sortBySpeed.collectAsState()
    LaunchedEffect(Unit) { if (autoLoad) vm.load() }
    Column(Modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Header("Прогноз для ВЕС «Вітер-4»", "Open-Meteo · Retrofit + Gson · 48 год")
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("Лише робочі години (3–25 м/с)", Modifier.weight(1f)); Switch(onlyWorking, vm::setOnlyWorking)
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("Сортувати за швидкістю вітру", Modifier.weight(1f)); Switch(bySpeed, vm::setSortBySpeed)
        }
        StateBanner(state) { vm.load() }
        (state as? UiState.Success<WindForecast>)?.data?.let { f ->
            var rows = f.hours
            if (onlyWorking) rows = rows.filter { it.windSpeed >= WindTurbineModel.CUT_IN_SPEED && it.windSpeed <= WindTurbineModel.CUT_OUT_SPEED }
            if (bySpeed) rows = rows.sortedByDescending { it.windSpeed }
            Text("Показано ${rows.size} з ${f.hours.size} год · відхилено некоректних точок: ${f.rejectedPoints}", style = MaterialTheme.typography.bodySmall)
            Row(Modifier.fillMaxWidth()) {
                listOf("Час" to 1.3f, "Вітер" to 1f, "Напр." to 0.7f, "Темп." to 0.7f).forEach { (t, w) ->
                    Text(t, Modifier.weight(w), fontWeight = FontWeight.Bold)
                }
            }
            LazyColumn { items(rows) { HourRow(it, highlight = it.windSpeed >= WindTurbineModel.RATED_SPEED) } }
        }
    }
}

/** Ряд кнопок вибору. */
@Composable
private fun <T> Choice(options: List<Pair<T, String>>, selected: T, onSelect: (T) -> Unit) {
    Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        options.forEach { (v, label) ->
            if (v == selected) Button(onClick = { onSelect(v) }) { Text(label) } else OutlinedButton(onClick = { onSelect(v) }) { Text(label) }
        }
    }
}
