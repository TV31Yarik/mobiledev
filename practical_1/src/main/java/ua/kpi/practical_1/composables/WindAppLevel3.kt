package ua.kpi.practical_1.composables

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import ua.kpi.core.data.WindTurbineModel
import ua.kpi.core.ui.theme.WindAppTheme
import ua.kpi.practical_1.data.WindSimulator

/**
 * Просунутий рівень: анімація зміни значень, керування станом через State
 * та стилізація всіх елементів через MaterialTheme (кольори й типографіка теми).
 */
@Composable
fun WindAppLevel3() {
    // Джерело правди — один об'єкт стану; UI перемальовується при його зміні
    var reading by remember { mutableStateOf(WindSimulator.nextReading()) }

    // Анімовані значення: при зміні цілі вони плавно «доїжджають» до нового числа
    val animatedSpeed by animateFloatAsState(
        targetValue = reading.windSpeed.toFloat(),
        animationSpec = tween(durationMillis = 900),
        label = "windSpeed"
    )
    val animatedPower by animateFloatAsState(
        targetValue = reading.stationPowerMw.toFloat(),
        animationSpec = tween(durationMillis = 900),
        label = "stationPower"
    )
    val load = WindTurbineModel.loadPercent(reading.turbinePowerKw).toFloat()
    val animatedLoad by animateFloatAsState(targetValue = load / 100f, animationSpec = tween(900), label = "load")

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text("Вітрова електростанція", style = MaterialTheme.typography.headlineSmall, color = MaterialTheme.colorScheme.primary)
        Text(WindTurbineModel.status(reading.windSpeed), style = MaterialTheme.typography.bodyLarge)

        Row(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxWidth()) {
            MetricCard("Вітер", "%.1f м/с".format(animatedSpeed), Modifier.weight(1f))
            MetricCard("Станція", "%.2f МВт".format(animatedPower), Modifier.weight(1f))
        }

        Text("Завантаження турбін: %.0f %%".format(animatedLoad * 100), style = MaterialTheme.typography.bodyLarge)
        LinearProgressIndicator(progress = { animatedLoad }, modifier = Modifier.fillMaxWidth())
        Text("Турбін у роботі: ${reading.activeTurbines} з ${WindSimulator.TURBINES_TOTAL}", style = MaterialTheme.typography.bodyLarge)

        Button(onClick = { reading = WindSimulator.nextReading() }, modifier = Modifier.fillMaxWidth()) {
            Text("Оновити показники")
        }
    }
}

/** Картка з назвою показника та його значенням (кольори беруться з теми). */
@Composable
private fun MetricCard(title: String, value: String, modifier: Modifier = Modifier) {
    Card(
        modifier = modifier,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer)
    ) {
        Column(Modifier.padding(16.dp)) {
            Text(title, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onPrimaryContainer)
            Text(value, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onPrimaryContainer)
        }
    }
}

@Preview(showBackground = true)
@Composable
fun WindAppLevel3Preview() {
    WindAppTheme { WindAppLevel3() }
}
