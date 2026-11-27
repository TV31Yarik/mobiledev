package ua.kpi.practical_1.composables

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import ua.kpi.core.data.WindTurbineModel
import ua.kpi.core.ui.theme.WindAppTheme
import ua.kpi.practical_1.data.WindSimulator

/**
 * Домашнє завдання: початковий екран з заголовком, основним показником
 * (потужність станції), другим показником (швидкість вітру і стан турбін)
 * та кнопкою оновлення. Значення зберігаються у State.
 */
@Composable
fun WindHomeworkScreen() {
    var reading by remember { mutableStateOf(WindSimulator.nextReading()) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Заголовок з іконкою, що відображає тип системи (вітрова турбіна)
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Image(
                painter = painterResource(id = ua.kpi.core.R.drawable.ic_wind_turbine),
                contentDescription = "Вітрова турбіна",
                modifier = Modifier.size(56.dp)
            )
            Text("ВЕС «Вітер-4»", style = MaterialTheme.typography.headlineSmall)
        }

        // Основна інформація: поточна потужність станції
        Card(modifier = Modifier.fillMaxWidth()) {
            Column(Modifier.padding(16.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                Text("Поточна потужність", style = MaterialTheme.typography.bodyLarge)
                Text(
                    "%.2f МВт".format(reading.stationPowerMw),
                    style = MaterialTheme.typography.headlineSmall,
                    color = MaterialTheme.colorScheme.secondary
                )
            }
        }

        // Другий показник: швидкість вітру та кількість турбін у роботі
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text("Вітер: %.1f м/с".format(reading.windSpeed), style = MaterialTheme.typography.bodyLarge)
            Text("Турбін: ${reading.activeTurbines}/${WindSimulator.TURBINES_TOTAL}", style = MaterialTheme.typography.bodyLarge)
        }
        Text(WindTurbineModel.status(reading.windSpeed), color = MaterialTheme.colorScheme.primary)

        Button(onClick = { reading = WindSimulator.nextReading() }) {
            Icon(Icons.Filled.Refresh, contentDescription = null)
            Text("  Оновити")
        }
    }
}

@Preview(showBackground = true)
@Composable
fun WindHomeworkScreenPreview() {
    WindAppTheme { WindHomeworkScreen() }
}
