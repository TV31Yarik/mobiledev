package ua.kpi.practical_2.composables

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import ua.kpi.practical_2.data.calculatePowerMedium
import ua.kpi.practical_2.data.sweptArea

/** Середній рівень: декілька параметрів, логіка винесена у PowerFunctions.kt. */
@Composable
fun MediumEnergyApp() {
    var windSpeed by remember { mutableStateOf("10") }
    var diameter by remember { mutableStateOf("90") }
    var cp by remember { mutableStateOf("0.4") }
    var result by remember { mutableDoubleStateOf(calculatePowerMedium(windSpeed, diameter, cp)) }
    var area by remember { mutableDoubleStateOf(sweptArea(90.0)) }

    Column(
        modifier = Modifier.fillMaxSize().padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Text("Середній рівень: декілька параметрів", style = MaterialTheme.typography.titleMedium)
        NumberField(windSpeed, { windSpeed = it }, "Швидкість вітру (м/с)")
        NumberField(diameter, { diameter = it }, "Діаметр ротора (м)")
        NumberField(cp, { cp = it }, "Коефіцієнт Cp (0–0,593)")
        Button(onClick = {
            // Виклик функцій бізнес-логіки з окремого файлу
            result = calculatePowerMedium(windSpeed, diameter, cp)
            area = sweptArea(diameter.replace(',', '.').toDoubleOrNull() ?: 0.0)
        }) {
            Text("Розрахувати")
        }
        Text("Площа ротора: %.0f м²".format(area), style = MaterialTheme.typography.bodyLarge)
        Text("Потужність турбіни: %.1f кВт".format(result), style = MaterialTheme.typography.bodyLarge)
    }
}

/** Числове поле вводу — винесено, щоб не дублювати однакові налаштування. */
@Composable
fun NumberField(value: String, onValueChange: (String) -> Unit, label: String) {
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        label = { Text(label) },
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
        singleLine = true,
        modifier = Modifier.fillMaxWidth()
    )
}
