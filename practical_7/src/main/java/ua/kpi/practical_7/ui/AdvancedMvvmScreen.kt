package ua.kpi.practical_7.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import ua.kpi.practical_7.domain.Forecast
import ua.kpi.practical_7.ui.components.MetricTile
import ua.kpi.practical_7.ui.components.NumberInput
import ua.kpi.practical_7.ui.components.ScreenHeader
import ua.kpi.practical_7.viewmodel.ForecastUiState
import ua.kpi.practical_7.viewmodel.ForecastViewModel

/**
 * Просунутий рівень (View у MVVM): екран лише відображає стан із ForecastViewModel
 * і передає їй події. Стан завантаження/успіху/помилки — sealed ForecastUiState.
 * Адаптивність: на широкому екрані форма і результат розташовані поруч.
 */
@Composable
fun AdvancedMvvmScreen(vm: ForecastViewModel = viewModel()) {
    val input by vm.input.collectAsState()
    val state by vm.state.collectAsState()
    val network by vm.networkAvailable.collectAsState()
    val loading = state is ForecastUiState.Loading

    // Форма введення — окремий фрагмент UI
    val form: @Composable () -> Unit = {
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            NumberInput(input.speed, { vm.onInputChange(input.copy(speed = it)) }, "Середня швидкість вітру, м/с", enabled = !loading)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                NumberInput(input.hours, { vm.onInputChange(input.copy(hours = it)) }, "Годин", Modifier.weight(1f), hint = "до 72", enabled = !loading)
                NumberInput(input.turbines, { vm.onInputChange(input.copy(turbines = it)) }, "Турбін", Modifier.weight(1f), enabled = !loading)
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text("Мережа доступна")
                Switch(checked = network, onCheckedChange = vm::onNetworkToggle)
            }
            Button(onClick = vm::loadForecast, enabled = !loading, modifier = Modifier.fillMaxWidth()) { Text("Отримати прогноз") }
        }
    }

    BoxWithConstraints(Modifier.fillMaxSize()) {
        val wide = maxWidth > 600.dp
        Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            ScreenHeader("Прогноз виробітку ВЕС", "MVVM + корутини: стани завантаження, успіху та помилки")
            if (wide) {
                Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                    Box(Modifier.weight(1f)) { form() }
                    Box(Modifier.weight(1f)) { StateContent(state) }
                }
            } else {
                form()
                StateContent(state)
            }
        }
    }
}

/** Відображення стану: when по sealed-класу охоплює всі варіанти. */
@Composable
private fun StateContent(state: ForecastUiState) {
    when (state) {
        ForecastUiState.Idle -> Text("Введіть параметри й натисніть «Отримати прогноз»")
        ForecastUiState.Loading -> Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            CircularProgressIndicator()
            Text("Завантаження прогнозу з метеосервісу…")
        }
        is ForecastUiState.Error -> MetricTile("Помилка", state.message, Modifier.fillMaxWidth(), MaterialTheme.colorScheme.errorContainer)
        is ForecastUiState.Success -> ForecastResult(state.forecast)
    }
}

/** Результат: підсумкові плитки та графік потужності по годинах. */
@Composable
private fun ForecastResult(forecast: Forecast) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            MetricTile("Виробіток", "%.0f МВт·год".format(forecast.energyMwh), Modifier.weight(1f), MaterialTheme.colorScheme.secondaryContainer)
            MetricTile("Пік", "%.1f МВт".format(forecast.peakMw), Modifier.weight(1f), MaterialTheme.colorScheme.secondaryContainer)
        }
        Text("Потужність станції по годинах", style = MaterialTheme.typography.labelLarge)
        val color = MaterialTheme.colorScheme.primary
        val max = forecast.hours.maxOf { it.powerMw }.coerceAtLeast(1.0)
        Canvas(Modifier.fillMaxWidth().height(120.dp)) {
            val barW = size.width / forecast.hours.size
            forecast.hours.forEachIndexed { i, h ->
                val barH = (h.powerMw / max * size.height).toFloat()
                drawLine(color, Offset(i * barW + barW / 2, size.height), Offset(i * barW + barW / 2, size.height - barH), strokeWidth = barW * 0.7f)
            }
        }
    }
}
