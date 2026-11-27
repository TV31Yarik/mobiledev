package ua.kpi.practical_6.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

/**
 * Базовий рівень: форма з двома полями (назва турбіни, місце встановлення)
 * і кнопкою підтвердження. Перевірка на непорожність; помилка — під полем.
 *
 * @param startWithErrors показати форму одразу після невдалої спроби (для демонстрації)
 */
@Composable
fun BasicFormScreen(startWithErrors: Boolean = false) {
    var name by remember { mutableStateOf("") }
    var location by remember { mutableStateOf(if (startWithErrors) "Сектор Б" else "") }
    // Помилки показуються лише після першої спроби надіслати форму
    var submitted by remember { mutableStateOf(startWithErrors) }
    var result by remember { mutableStateOf<String?>(null) }

    val nameError = if (submitted && name.isBlank()) "Введіть назву турбіни" else null
    val locationError = if (submitted && location.isBlank()) "Вкажіть місце встановлення" else null

    Column(Modifier.fillMaxSize().padding(24.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text("Додати турбіну", style = MaterialTheme.typography.headlineSmall)
        OutlinedTextField(
            value = name, onValueChange = { name = it }, label = { Text("Назва турбіни") },
            isError = nameError != null, supportingText = { nameError?.let { Text(it) } },
            singleLine = true, modifier = Modifier.fillMaxWidth()
        )
        OutlinedTextField(
            value = location, onValueChange = { location = it }, label = { Text("Місце встановлення") },
            isError = locationError != null, supportingText = { locationError?.let { Text(it) } },
            singleLine = true, modifier = Modifier.fillMaxWidth()
        )
        Button(onClick = {
            submitted = true
            result = if (name.isNotBlank() && location.isNotBlank()) "Турбіну «$name» додано" else null
        }, modifier = Modifier.fillMaxWidth()) { Text("Підтвердити") }
        result?.let { Text(it, color = MaterialTheme.colorScheme.secondary) }
    }
}
