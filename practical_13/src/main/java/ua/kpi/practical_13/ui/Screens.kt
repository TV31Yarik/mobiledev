package ua.kpi.practical_13.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import ua.kpi.practical_13.viewmodel.AdvancedFlowViewModel
import ua.kpi.practical_13.viewmodel.BasicFlowViewModel
import ua.kpi.practical_13.viewmodel.MediumFlowViewModel
import ua.kpi.practical_13.viewmodel.StationFlowViewModel

@Composable
private fun Header(title: String, subtitle: String) {
    Column(Modifier.fillMaxWidth()) {
        Text(title, style = MaterialTheme.typography.headlineSmall, color = MaterialTheme.colorScheme.primary)
        Text(subtitle, style = MaterialTheme.typography.bodySmall)
    }
}

/** Кнопки «Старт/Стоп» збору потоку. */
@Composable
private fun StartStop(running: Boolean, onStart: () -> Unit, onStop: () -> Unit) {
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Button(onClick = onStart, enabled = !running, modifier = Modifier.weight(1f)) { Text("Старт") }
        OutlinedButton(onClick = onStop, enabled = running, modifier = Modifier.weight(1f)) { Text("Стоп") }
    }
}

/** Лінійний графік кількох рядів значень (повторно використовуваний). */
@Composable
fun LineChart(series: List<Pair<List<Double>, Color>>, maxValue: Double? = null, modifier: Modifier = Modifier) {
    Canvas(modifier.fillMaxWidth().height(140.dp)) {
        val all = series.flatMap { it.first }
        if (all.isEmpty()) return@Canvas
        val max = (maxValue ?: all.max()).coerceAtLeast(1.0)
        drawLine(Color.Gray, Offset(0f, size.height), Offset(size.width, size.height))
        series.forEach { (values, color) ->
            if (values.size < 2) return@forEach
            val step = size.width / (values.size - 1)
            val path = Path()
            values.forEachIndexed { i, v ->
                val p = Offset(i * step, size.height - (v / max).toFloat() * size.height)
                if (i == 0) path.moveTo(p.x, p.y) else path.lineTo(p.x, p.y)
            }
            drawPath(path, color, style = Stroke(4f))
        }
    }
}

@Composable
private fun Tile(title: String, value: String, modifier: Modifier, color: Color = MaterialTheme.colorScheme.primaryContainer) {
    Card(modifier, colors = CardDefaults.cardColors(containerColor = color)) {
        Column(Modifier.padding(8.dp)) {
            Text(title, style = MaterialTheme.typography.labelMedium)
            Text(value, style = MaterialTheme.typography.titleMedium)
        }
    }
}

/** Базовий рівень: холодний потік датчика і виведення значень у реальному часі. */
@Composable
fun BasicFlowScreen(vm: BasicFlowViewModel = viewModel(key = "basic") { BasicFlowViewModel() }) {
    val state by vm.state.collectAsState()
    Column(Modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Header("Анемометр (холодний Flow)", "flow { emit(); delay(1000) } → collect у viewModelScope")
        StartStop(state.running, vm::start, vm::stop)
        state.readings.lastOrNull()?.let { Text("Зараз: %.1f м/с (крок ${it.tick})".format(it.windSpeed), style = MaterialTheme.typography.titleMedium) }
        LineChart(listOf(state.readings.map { it.windSpeed } to MaterialTheme.colorScheme.primary))
        LazyColumn { items(state.readings.reversed(), key = { it.tick }) { r -> Text("#${r.tick}   %.2f м/с".format(r.windSpeed)) } }
    }
}

/** Середній рівень: filter/map/onEach, debounce, catch. */
@Composable
fun MediumFlowScreen(vm: MediumFlowViewModel = viewModel(key = "medium") { MediumFlowViewModel() }) {
    val state by vm.state.collectAsState()
    val thresholdText by vm.thresholdText.collectAsState()
    Column(Modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Header("Трансформація потоку", "filter → map(потужність) → catch; поріг через debounce(500)")
        OutlinedTextField(thresholdText, vm::onThresholdChange, label = { Text("Мінімальна швидкість вітру, м/с") }, singleLine = true, modifier = Modifier.fillMaxWidth())
        StartStop(state.running, { vm.start() }, vm::stop)
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            Tile("Поріг", "%.1f м/с".format(state.threshold), Modifier.weight(1f))
            Tile("Відфільтровано", "${state.rejected}", Modifier.weight(1f))
            Tile("Остання P", state.points.lastOrNull()?.let { "%.0f кВт".format(it.powerKw) } ?: "—", Modifier.weight(1f))
        }
        state.error?.let {
            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer), modifier = Modifier.fillMaxWidth()) {
                Text("catch: $it", Modifier.padding(10.dp))
            }
        }
        LineChart(listOf(state.points.map { it.powerKw } to MaterialTheme.colorScheme.secondary), maxValue = 2500.0)
        LazyColumn { items(state.points.reversed(), key = { it.tick }) { p -> Text("#${p.tick}   %.1f м/с → %.0f кВт".format(p.windSpeed, p.powerKw)) } }
    }
}

/** Просунутий рівень: combine трьох потоків, retryWhen, гарячий SharedFlow. */
@Composable
fun AdvancedFlowScreen(vm: AdvancedFlowViewModel = viewModel(key = "advanced") { AdvancedFlowViewModel() }) {
    val state by vm.state.collectAsState()
    val last = state.history.lastOrNull()
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Header("Об'єднання потоків", "combine(датчик А, датчик Б, прогноз) · retryWhen · shareIn")
        StartStop(state.running, vm::start, vm::stop)
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            Tile("Середнє виміряне", last?.let { "%.1f м/с".format(it.average) } ?: "—", Modifier.weight(1f))
            Tile("Прогноз", last?.let { "%.1f м/с".format(it.forecast) } ?: "—", Modifier.weight(1f))
            Tile("Відхилення", last?.let { "%+.1f".format(it.deviation) } ?: "—", Modifier.weight(1f))
        }
        Text("Синій — датчик А, зелений — датчик Б, помаранчевий — прогноз", style = MaterialTheme.typography.bodySmall)
        LineChart(listOf(
            state.history.map { it.measuredA } to Color(0xFF1565C0),
            state.history.map { it.measuredB } to Color(0xFF2E7D32),
            state.history.map { it.forecast } to Color(0xFFEF6C00)
        ), maxValue = 16.0)
        Tile("Автоматичні перезапуски (retryWhen)", "${state.retries}" + (state.lastError?.let { " · $it" } ?: ""), Modifier.fillMaxWidth(), MaterialTheme.colorScheme.errorContainer)
        Tile("Гарячий потік (shareIn): підписників ${state.hotSubscribers}", state.hotValue?.let { "%.1f м/с".format(it) } ?: "не запущено", Modifier.fillMaxWidth(), MaterialTheme.colorScheme.secondaryContainer)
    }
}

/** Домашнє завдання: моніторинг ВЕС — merge потоків турбін + combine з прогнозом. */
@Composable
fun HomeworkFlowScreen(vm: StationFlowViewModel = viewModel(key = "homework") { StationFlowViewModel() }) {
    val state by vm.state.collectAsState()
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Header("Моніторинг ВЕС у реальному часі", "merge(Т-01, Т-02, Т-03) + combine з прогнозом")
        StartStop(state.running, vm::start, vm::stop)
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            Tile("Факт", "%.2f МВт".format(state.stationMw), Modifier.weight(1f), MaterialTheme.colorScheme.secondaryContainer)
            Tile("Прогноз", "%.2f МВт".format(state.forecastMw), Modifier.weight(1f))
        }
        LineChart(listOf(state.history to MaterialTheme.colorScheme.secondary), maxValue = 7.5)
        state.turbines.toSortedMap().forEach { (name, p) ->
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text(name, style = MaterialTheme.typography.titleMedium)
                Text("%.1f м/с · %.0f кВт".format(p.windSpeed, p.powerKw))
            }
        }
        if (state.errors.isNotEmpty()) {
            Text("Помилки потоків (інші турбіни працюють далі):", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.error)
            state.errors.forEach { Text("• $it", style = MaterialTheme.typography.bodySmall) }
        }
    }
}
