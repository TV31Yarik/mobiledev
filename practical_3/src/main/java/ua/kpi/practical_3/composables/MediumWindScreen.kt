package ua.kpi.practical_3.composables

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import ua.kpi.practical_3.data.WindMode
import ua.kpi.practical_3.data.forecastPowerMw

/**
 * Середній рівень: кілька кнопок режимів у Row, вертикальна структура — Column.
 * Взаємодія передається через параметри: кнопка отримує режим і колбек onSelect.
 */
@Composable
fun MediumWindScreen() {
    var mode by remember { mutableStateOf(WindMode.MODERATE) }

    Column(
        modifier = Modifier.fillMaxSize().padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Text("Прогноз роботи ВЕС", style = MaterialTheme.typography.headlineSmall)
        TurbineImage(size = 110.dp)
        Text("Режим: ${mode.title} (${mode.windSpeed} м/с)", style = MaterialTheme.typography.titleMedium)
        Text("Потужність 20 турбін: %.1f МВт".format(forecastPowerMw(mode, 20)), style = MaterialTheme.typography.bodyLarge)
        Text(mode.comment, textAlign = TextAlign.Center)

        // Перший ряд кнопок
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            ModeButton(WindMode.CALM, mode, { mode = it }, Modifier.weight(1f))
            ModeButton(WindMode.MODERATE, mode, { mode = it }, Modifier.weight(1f))
        }
        // Другий ряд кнопок
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            ModeButton(WindMode.STRONG, mode, { mode = it }, Modifier.weight(1f))
            ModeButton(WindMode.STORM, mode, { mode = it }, Modifier.weight(1f))
        }
    }
}

/** Кнопка режиму; обраний режим підсвічується заповненою кнопкою. */
@Composable
fun ModeButton(target: WindMode, current: WindMode, onSelect: (WindMode) -> Unit, modifier: Modifier = Modifier) {
    if (target == current) {
        Button(onClick = { onSelect(target) }, modifier = modifier) { Text(target.title) }
    } else {
        OutlinedButton(onClick = { onSelect(target) }, modifier = modifier) { Text(target.title) }
    }
}
