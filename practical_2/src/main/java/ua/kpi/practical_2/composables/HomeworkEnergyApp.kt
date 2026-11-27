package ua.kpi.practical_2.composables

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import ua.kpi.practical_2.data.WindPowerCalculator

/**
 * Домашнє завдання: інтерфейс введення параметрів ВЕС і відображення
 * результатів (потужність турбіни, станції, вироблена енергія, кількість
 * домогосподарств). Уся логіка — у WindPowerCalculator (окремий файл).
 */
@Composable
fun HomeworkEnergyApp() {
    val calculator = remember { WindPowerCalculator() }
    var windSpeed by remember { mutableStateOf("9") }
    var diameter by remember { mutableStateOf("90") }
    var cp by remember { mutableStateOf("0.4") }
    var turbines by remember { mutableStateOf("20") }
    var hours by remember { mutableStateOf("24") }
    // Початковий розрахунок для значень за замовчуванням
    var result by remember {
        mutableStateOf(calculator.parse(windSpeed, diameter, cp, turbines, hours).first?.let(calculator::calculate))
    }
    var error by remember { mutableStateOf<String?>(null) }

    Column(
        modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Text("Розрахунок вітрової електростанції", style = MaterialTheme.typography.headlineSmall)
        NumberField(windSpeed, { windSpeed = it }, "Середня швидкість вітру (м/с)")
        NumberField(diameter, { diameter = it }, "Діаметр ротора (м)")
        NumberField(cp, { cp = it }, "Коефіцієнт Cp")
        NumberField(turbines, { turbines = it }, "Кількість турбін (шт.)")
        NumberField(hours, { hours = it }, "Тривалість роботи (год)")

        Button(onClick = {
            val (params, message) = calculator.parse(windSpeed, diameter, cp, turbines, hours)
            error = message
            result = params?.let(calculator::calculate)
        }, modifier = Modifier.fillMaxWidth()) { Text("Розрахувати") }

        error?.let { Text(it, color = MaterialTheme.colorScheme.error) }
        result?.let { r ->
            Card(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    ResultRow("Потужність турбіни", "%.1f кВт".format(r.turbinePowerKw))
                    ResultRow("Потужність станції", "%.2f МВт".format(r.stationPowerMw))
                    ResultRow("Вироблена енергія", "%.1f МВт·год".format(r.energyMwh))
                    ResultRow("Забезпечено домогосподарств", "${r.households}")
                }
            }
        }
    }
}

@Composable
private fun ResultRow(label: String, value: String) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(label)
        Text(value, color = MaterialTheme.colorScheme.secondary)
    }
}
