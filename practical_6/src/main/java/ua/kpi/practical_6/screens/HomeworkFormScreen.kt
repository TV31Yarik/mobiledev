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
 * Домашнє завдання: форма підписки на щоденний звіт про виробіток ВЕС.
 * Два поля (ім'я, email) і кнопка; перевірка на непорожність, помилка під полем,
 * підказки для користувача. Організовано в Column, стан — Compose State.
 */
@Composable
fun HomeworkFormScreen(startWithErrors: Boolean = false) {
    var name by remember { mutableStateOf("") }
    var email by remember { mutableStateOf("") }
    var submitted by remember { mutableStateOf(startWithErrors) }
    var done by remember { mutableStateOf(false) }

    val nameError = if (submitted && name.isBlank()) "Ім'я не може бути порожнім" else null
    val emailError = if (submitted && email.isBlank()) "Email не може бути порожнім" else null

    Column(Modifier.fillMaxSize().padding(24.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text("Щоденний звіт ВЕС", style = MaterialTheme.typography.headlineSmall)
        Text("Підпишіться, щоб щоранку отримувати дані про виробіток станції «Вітер-4».")
        OutlinedTextField(
            value = name, onValueChange = { name = it; done = false }, label = { Text("Ім'я") },
            isError = nameError != null,
            // Під полем: помилка або підказка
            supportingText = { Text(nameError ?: "як до вас звертатися у звіті") },
            singleLine = true, modifier = Modifier.fillMaxWidth()
        )
        OutlinedTextField(
            value = email, onValueChange = { email = it; done = false }, label = { Text("Електронна пошта") },
            isError = emailError != null,
            supportingText = { Text(emailError ?: "на цю адресу надходитиме звіт") },
            singleLine = true, modifier = Modifier.fillMaxWidth()
        )
        Button(onClick = {
            submitted = true
            done = name.isNotBlank() && email.isNotBlank()
        }, modifier = Modifier.fillMaxWidth()) { Text("Підписатися") }
        if (done) Text("Дякуємо, $name! Звіт надсилатиметься на $email", color = MaterialTheme.colorScheme.secondary)
    }
}
