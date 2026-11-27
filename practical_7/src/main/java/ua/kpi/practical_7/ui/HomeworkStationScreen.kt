package ua.kpi.practical_7.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.livedata.observeAsState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import ua.kpi.practical_7.ui.components.MetricTile
import ua.kpi.practical_7.ui.components.ScreenHeader
import ua.kpi.practical_7.viewmodel.StationViewModel
import ua.kpi.practical_7.viewmodel.TurbineUi

/**
 * Домашнє завдання: моніторинг ВЕС за MVVM.
 * View (цей екран) → події (повзунок вітру, перемикачі турбін) → StationViewModel
 * → новий стан (StateFlow/LiveData) → автоматичне оновлення UI.
 */
@Composable
fun HomeworkStationScreen(vm: StationViewModel = viewModel()) {
    val wind by vm.windSpeed.collectAsState()
    val turbines by vm.turbines.collectAsState()
    val summary by vm.summary.collectAsState()
    val event by vm.lastEvent.observeAsState("")

    Column(Modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        ScreenHeader("Моніторинг ВЕС «Вітер-4»", summary.status)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            MetricTile("Потужність", "%.2f МВт".format(summary.powerMw), Modifier.weight(1f), MaterialTheme.colorScheme.secondaryContainer)
            MetricTile("Турбін у роботі", "${summary.running} / ${summary.total}", Modifier.weight(1f))
        }
        Text("Швидкість вітру: %.1f м/с".format(wind))
        Slider(value = wind, onValueChange = vm::onWindChange, valueRange = 0f..30f)
        Text("Остання подія: $event", style = MaterialTheme.typography.bodySmall)
        HorizontalDivider()
        LazyColumn {
            items(turbines, key = { it.id }) { t -> TurbineRow(t) { vm.toggleTurbine(t.id) } }
        }
    }
}

/** Рядок турбіни з перемикачем роботи. */
@Composable
private fun TurbineRow(turbine: TurbineUi, onToggle: () -> Unit) {
    Row(Modifier.fillMaxWidth().padding(vertical = 2.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
        Column {
            Text(turbine.name)
            Text(if (turbine.running) "працює" else "зупинена", style = MaterialTheme.typography.bodySmall,
                color = if (turbine.running) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.error)
        }
        Switch(checked = turbine.running, onCheckedChange = { onToggle() })
    }
}
