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
import ua.kpi.practical_2.data.calculatePowerBasic

/** Базовий рівень: один параметр (швидкість вітру) і результат розрахунку. */
@Composable
fun BasicEnergyApp() {
    var windSpeed by remember { mutableStateOf("") } // введене значення, м/с
    var result by remember { mutableDoubleStateOf(0.0) } // потужність, кВт

    Column(
        modifier = Modifier.fillMaxSize().padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text("Базовий рівень: один параметр", style = MaterialTheme.typography.titleMedium)
        OutlinedTextField(
            value = windSpeed,
            onValueChange = { windSpeed = it },
            label = { Text("Швидкість вітру (м/с)") },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )
        Button(onClick = { result = calculatePowerBasic(windSpeed) }) {
            Text("Розрахувати")
        }
        Text("Потужність турбіни (D = 90 м, Cp = 0,40): %.1f кВт".format(result), style = MaterialTheme.typography.bodyLarge)
    }
}
