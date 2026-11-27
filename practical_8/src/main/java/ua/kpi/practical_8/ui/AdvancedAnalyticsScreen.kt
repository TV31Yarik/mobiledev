package ua.kpi.practical_8.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.horizontalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import ua.kpi.practical_8.data.local.TurbineStats
import ua.kpi.practical_8.data.repository.StationRepository
import ua.kpi.practical_8.ui.components.Header
import ua.kpi.practical_8.viewmodel.AnalyticsViewModel
import ua.kpi.practical_8.viewmodel.RefreshState
import ua.kpi.practical_8.viewmodel.SortOrder
import ua.kpi.practical_8.viewmodel.StationTotals

/**
 * Просунутий рівень: аналітика станції з агрегованих SQL-запитів Room
 * (COUNT/AVG/SUM, LEFT JOIN, обчислюваний КВВП), фільтр за сектором і сортування,
 * погодинні графіки з @Relation, оновлення через корутини зі станами,
 * адаптивна сітка карток (LazyVerticalGrid з GridCells.Adaptive).
 */
@Composable
fun AdvancedAnalyticsScreen(repository: StationRepository, vm: AnalyticsViewModel = viewModel(key = "analytics") { AnalyticsViewModel(repository) }) {
    val sector by vm.sector.collectAsState()
    val sort by vm.sort.collectAsState()
    val refresh by vm.refreshState.collectAsState()
    val sectors by vm.sectors.collectAsState(initial = emptyList())
    val stats by vm.stats.collectAsState(initial = emptyList())
    val totals by vm.totals.collectAsState(initial = StationTotals(0, 0.0, 0.0))
    val hourly by vm.hourlyPower.collectAsState(initial = emptyMap())

    Column(Modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Header("Аналітика ВЕС за добу", "Агрегація в Room · КВВП — коефіцієнт використання потужності")
        TotalsRow(totals)
        // Фільтр за сектором: «Усі» + сектори з БД
        ChipRow(listOf("" to "Усі") + sectors.map { it to "Сектор $it" }, sector, vm::onSectorChange)
        ChipRow(SortOrder.entries.map { it to "↓ ${it.title}" }, sort, vm::onSortChange)
        RefreshBar(refresh) { vm.refresh(force = true) }
        // Адаптивна сітка: на телефоні 1 колонка, на планшеті — 2–3
        LazyVerticalGrid(
            columns = GridCells.Adaptive(minSize = 300.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(stats, key = { it.turbineId }) { s -> StatsCard(s, hourly[s.turbineId].orEmpty()) }
        }
    }
}

/** Підсумки по відфільтрованих турбінах. */
@Composable
private fun TotalsRow(t: StationTotals) {
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Tile("Турбін", "${t.turbines}", Modifier.weight(1f))
        Tile("Виробіток", "%.1f МВт·год".format(t.energyMwh), Modifier.weight(1.4f))
        Tile("Сер. КВВП", "%.0f %%".format(t.avgFactor), Modifier.weight(1f))
    }
}

@Composable
private fun Tile(title: String, value: String, modifier: Modifier) {
    Card(modifier, colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer)) {
        Column(Modifier.padding(8.dp)) {
            Text(title, style = MaterialTheme.typography.labelMedium)
            Text(value, style = MaterialTheme.typography.titleMedium)
        }
    }
}

/** Ряд кнопок-перемикачів (повторно використовується для фільтра і сортування). */
@Composable
private fun <T> ChipRow(options: List<Pair<T, String>>, selected: T, onSelect: (T) -> Unit) {
    Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        options.forEach { (value, label) ->
            if (value == selected) Button(onClick = { onSelect(value) }) { Text(label) }
            else OutlinedButton(onClick = { onSelect(value) }) { Text(label) }
        }
    }
}

/** Стан оновлення даних із сервера. */
@Composable
private fun RefreshBar(state: RefreshState, onRefresh: () -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        OutlinedButton(onClick = onRefresh, enabled = state !is RefreshState.Loading) { Text("Синхронізувати") }
        when (state) {
            RefreshState.Idle -> Text("Дані з локальної БД", style = MaterialTheme.typography.bodySmall)
            RefreshState.Loading -> CircularProgressIndicator(Modifier.height(24.dp))
            is RefreshState.Done -> Text("Джерело: ${state.source.title}", style = MaterialTheme.typography.bodySmall)
            is RefreshState.Error -> Text(state.message, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
        }
    }
}

/** Картка турбіни: обчислювані показники і погодинний графік потужності. */
@Composable
private fun StatsCard(s: TurbineStats, hourly: List<Double>) {
    Card(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text("${s.name} · сектор ${s.sector}", style = MaterialTheme.typography.titleMedium)
                Text("КВВП %.0f %%".format(s.capacityFactor), color = MaterialTheme.colorScheme.secondary)
            }
            Text("Виробіток %.1f МВт·год · вітер %.1f м/с · вимірювань ${s.measurementCount}".format(s.energyMwh, s.avgWindSpeed),
                style = MaterialTheme.typography.bodySmall)
            val color = MaterialTheme.colorScheme.primary
            Canvas(Modifier.fillMaxWidth().height(40.dp)) {
                if (hourly.isEmpty()) return@Canvas
                val w = size.width / hourly.size
                hourly.forEachIndexed { i, p ->
                    val h = (p / s.ratedPowerKw).toFloat().coerceIn(0f, 1f) * size.height
                    drawLine(color, Offset(i * w + w / 2, size.height), Offset(i * w + w / 2, size.height - h), strokeWidth = w * 0.6f)
                }
            }
        }
    }
}
