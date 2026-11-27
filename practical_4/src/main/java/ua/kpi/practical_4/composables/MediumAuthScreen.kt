package ua.kpi.practical_4.composables

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp

/**
 * Середній рівень: форма входу та форма реєстрації (ім'я, пошта, пароль,
 * підтвердження), кнопки переходу між формами (Row), стан через Compose State:
 * кнопка дії активна лише коли всі поля заповнені, помилки показуються динамічно.
 */
@Composable
fun MediumAuthScreen() {
    var isRegister by remember { mutableStateOf(false) }
    var login by remember { mutableStateOf("") }
    var name by remember { mutableStateOf("") }
    var email by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var confirm by remember { mutableStateOf("") }
    var message by remember { mutableStateOf<String?>(null) }
    var isError by remember { mutableStateOf(false) }

    // Кнопка активна лише за заповнених полів поточної форми
    val canSubmit = if (isRegister) listOf(name, email, password, confirm).all { it.isNotBlank() }
    else login.isNotBlank() && password.isNotBlank()

    Column(
        modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(24.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Text(if (isRegister) "Реєстрація оператора" else "Вхід до системи ВЕС", style = MaterialTheme.typography.headlineSmall)

        // Перемикання між формами
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            val select: (Boolean) -> Unit = { isRegister = it; message = null }
            if (!isRegister) Button({ select(false) }, Modifier.weight(1f)) { Text("Вхід") }
            else OutlinedButton({ select(false) }, Modifier.weight(1f)) { Text("Вхід") }
            if (isRegister) Button({ select(true) }, Modifier.weight(1f)) { Text("Реєстрація") }
            else OutlinedButton({ select(true) }, Modifier.weight(1f)) { Text("Реєстрація") }
        }

        if (isRegister) {
            OutlinedTextField(name, { name = it }, label = { Text("Ім'я") }, singleLine = true, modifier = Modifier.fillMaxWidth())
            OutlinedTextField(email, { email = it }, label = { Text("Електронна пошта") }, singleLine = true, modifier = Modifier.fillMaxWidth())
        } else {
            OutlinedTextField(login, { login = it }, label = { Text("Логін") }, singleLine = true, modifier = Modifier.fillMaxWidth())
        }
        OutlinedTextField(
            password, { password = it }, label = { Text("Пароль") }, singleLine = true,
            visualTransformation = PasswordVisualTransformation(), modifier = Modifier.fillMaxWidth()
        )
        if (isRegister) {
            OutlinedTextField(
                confirm, { confirm = it }, label = { Text("Підтвердження пароля") }, singleLine = true,
                visualTransformation = PasswordVisualTransformation(),
                isError = confirm.isNotEmpty() && confirm != password, modifier = Modifier.fillMaxWidth()
            )
        }

        Button(
            onClick = {
                if (isRegister && password != confirm) {
                    isError = true; message = "Паролі не збігаються"
                } else {
                    isError = false
                    message = if (isRegister) "Реєстрацію $name виконано" else "Вхід виконано: $login"
                }
            },
            enabled = canSubmit,
            modifier = Modifier.fillMaxWidth()
        ) { Text(if (isRegister) "Зареєструватися" else "Увійти") }

        message?.let {
            Text(it, color = if (isError) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.secondary)
        }
    }
}
