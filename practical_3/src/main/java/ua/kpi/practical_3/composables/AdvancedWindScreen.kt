package ua.kpi.practical_3.composables

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import ua.kpi.core.data.WindTurbineModel
import ua.kpi.practical_3.data.WindMode
import ua.kpi.practical_3.data.forecastPowerMw

/**
 * Просунутий рівень: UI зібраний з кількох composable-функцій
 * (StationHeader, InfoCard, ModeSelector), стан — remember/mutableStateOf,
 * адаптивне розташування через BoxWithConstraints:
 * на вузькому екрані блоки йдуть стовпцем, на широкому (планшет/альбомна) — у два стовпці.
 */
@Composable
fun AdvancedWindScreen() {
    var mode by remember { mutableStateOf(WindMode.STRONG) }
    var turbines by remember { mutableIntStateOf(20) }

    BoxWithConstraints(modifier = Modifier.fillMaxSize().padding(16.dp)) {
        val isWide = maxWidth > 600.dp
        if (isWide) {
            Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                    StationHeader()
                }
                Column(Modifier.weight(1f).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    StationInfo(mode, turbines)
                    ModeSelector(mode, onSelect = { mode = it })
                    TurbineCounter(turbines, onChange = { turbines = it })
                }
            }
        } else {
            Column(
                Modifier.verticalScroll(rememberScrollState()),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                StationHeader()
                StationInfo(mode, turbines)
                ModeSelector(mode, onSelect = { mode = it })
                TurbineCounter(turbines, onChange = { turbines = it })
            }
        }
    }
}

/** Заголовок станції із зображенням. */
@Composable
fun StationHeader() {
    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text("ВЕС «Вітер-4»", style = MaterialTheme.typography.headlineSmall)
        TurbineImage(size = 120.dp)
    }
}

/** Інформаційні картки: потужність, швидкість вітру та коментар. */
@Composable
fun StationInfo(mode: WindMode, turbines: Int) {
    val power = forecastPowerMw(mode, turbines)
    // Колір картки залежить від стану: зелений — генерація, жовтий — простій
    val cardColor = if (power > 0) MaterialTheme.colorScheme.secondaryContainer else Color(0xFFFFF3E0)
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        InfoCard("Потужність", "%.1f МВт".format(power), cardColor, Modifier.weight(1f))
        InfoCard("Вітер", "${mode.windSpeed} м/с", MaterialTheme.colorScheme.primaryContainer, Modifier.weight(1f))
    }
    InfoCard("Стан", "${WindTurbineModel.status(mode.windSpeed)}. ${mode.comment}", MaterialTheme.colorScheme.surfaceVariant, Modifier.fillMaxWidth())
}

/** Універсальна картка «назва — значення». */
@Composable
fun InfoCard(title: String, value: String, color: Color, modifier: Modifier = Modifier) {
    Card(modifier = modifier, colors = CardDefaults.cardColors(containerColor = color)) {
        Column(Modifier.padding(12.dp)) {
            Text(title, style = MaterialTheme.typography.labelLarge)
            Text(value, style = MaterialTheme.typography.titleMedium)
        }
    }
}

/** Набір кнопок режимів (повторно використовує ModeButton із середнього рівня). */
@Composable
fun ModeSelector(current: WindMode, onSelect: (WindMode) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        WindMode.entries.chunked(2).forEach { pair ->
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                pair.forEach { m -> ModeButton(m, current, onSelect, Modifier.weight(1f)) }
            }
        }
    }
}

/** Лічильник кількості турбін у роботі. */
@Composable
fun TurbineCounter(value: Int, onChange: (Int) -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        androidx.compose.material3.OutlinedButton(onClick = { onChange((value - 1).coerceAtLeast(1)) }) { Text("−") }
        Text("Турбін: $value", style = MaterialTheme.typography.titleMedium)
        androidx.compose.material3.OutlinedButton(onClick = { onChange(value + 1) }) { Text("+") }
    }
}
