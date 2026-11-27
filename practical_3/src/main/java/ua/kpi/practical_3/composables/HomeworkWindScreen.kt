package ua.kpi.practical_3.composables

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Info
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import ua.kpi.practical_3.data.Forecast
import ua.kpi.practical_3.data.makeForecast
import ua.kpi.practical_3.data.stepValue

/**
 * Домашнє завдання: Compose-застосунок для ВЕС із текстовими полями,
 * зображенням і кнопками. Логіка розрахунку прогнозу — у ForecastLogic.kt.
 */
@Composable
fun HomeworkWindScreen() {
    var windSpeed by remember { mutableStateOf("10") }
    var turbines by remember { mutableStateOf("20") }
    var hours by remember { mutableStateOf("24") }
    var forecast by remember { mutableStateOf<Forecast?>(makeForecast(windSpeed, turbines, hours)) }
    var error by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Text("Прогноз виробітку ВЕС", style = MaterialTheme.typography.headlineSmall)
        TurbineImage(size = 100.dp)

        InputField(windSpeed, { windSpeed = it }, "Прогноз швидкості вітру (м/с)", KeyboardType.Decimal)
        // Кількість турбін: поле + кнопки «−» / «+»
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedButton(onClick = { turbines = stepValue(turbines, -1) }) { Text("−") }
            InputField(turbines, { turbines = it }, "Турбін, шт.", KeyboardType.Number, Modifier.weight(1f))
            OutlinedButton(onClick = { turbines = stepValue(turbines, 1) }) { Text("+") }
        }
        InputField(hours, { hours = it }, "Період прогнозу (год)", KeyboardType.Decimal)

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(onClick = {
                forecast = makeForecast(windSpeed, turbines, hours)
                error = forecast == null
            }) { Text("Розрахувати") }
            TextButton(onClick = {
                windSpeed = "10"; turbines = "20"; hours = "24"; forecast = null; error = false
            }) { Text("Скинути") }
        }

        if (error) Text("Перевірте введені дані: значення мають бути додатними числами", color = MaterialTheme.colorScheme.error)
        forecast?.let { f ->
            Card(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Filled.Info, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        Text("  ${f.status}", style = MaterialTheme.typography.titleMedium)
                    }
                    Text("Потужність станції: %.2f МВт".format(f.powerMw))
                    Text("Виробіток за період: %.1f МВт·год".format(f.energyMwh))
                }
            }
        }
    }
}

/** Текстове поле з підписом і типом клавіатури. */
@Composable
private fun InputField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    keyboardType: KeyboardType,
    modifier: Modifier = Modifier.fillMaxWidth()
) {
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        label = { Text(label) },
        singleLine = true,
        keyboardOptions = KeyboardOptions(keyboardType = keyboardType),
        modifier = modifier
    )
}
