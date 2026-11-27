package ua.kpi.practical_6.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import ua.kpi.practical_6.components.ValidatedField
import ua.kpi.practical_6.data.Validators

/**
 * Середній рівень: реєстрація оператора з полями імені, прізвища (в одному Row),
 * email, пароля й підтвердження. Правила: формат email, мінімальна довжина пароля,
 * збіг паролів. Під кожним полем — підказка (helper text), помилки оновлюються
 * під час введення (State), але лише для полів, які користувач уже редагував.
 */
@Composable
fun MediumFormScreen(initialEmail: String = "", initialPassword: String = "") {
    var firstName by remember { mutableStateOf("") }
    var lastName by remember { mutableStateOf("") }
    var email by remember { mutableStateOf(initialEmail) }
    var password by remember { mutableStateOf(initialPassword) }
    var confirm by remember { mutableStateOf("") }
    // Множина полів, які користувач уже змінював, — для «живої» валідації
    var touched by remember { mutableStateOf(setOfNotNull(if (initialEmail.isNotEmpty()) "email" else null, if (initialPassword.isNotEmpty()) "password" else null)) }
    var message by remember { mutableStateOf<String?>(null) }

    fun touch(field: String) { touched = touched + field }
    fun err(field: String, error: String?) = if (field in touched) error else null

    val firstError = err("first", Validators.required(firstName, "Ім'я"))
    val lastError = err("last", Validators.required(lastName, "Прізвище"))
    val emailError = err("email", Validators.email(email))
    val passwordError = err("password", Validators.passwordLength(password))
    val confirmError = err("confirm", Validators.confirm(password, confirm))

    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Text("Реєстрація оператора", style = MaterialTheme.typography.headlineSmall)
        // Row групує ім'я та прізвище в один рядок
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            ValidatedField(firstName, { firstName = it; touch("first") }, "Ім'я", firstError, modifier = Modifier.weight(1f))
            ValidatedField(lastName, { lastName = it; touch("last") }, "Прізвище", lastError, modifier = Modifier.weight(1f))
        }
        ValidatedField(email, { email = it; touch("email") }, "Електронна пошта", emailError, "робоча пошта, напр. name@wind.ua", keyboardType = KeyboardType.Email)
        ValidatedField(password, { password = it; touch("password") }, "Пароль", passwordError, "щонайменше ${Validators.MIN_PASSWORD} символів", isPassword = true)
        ValidatedField(confirm, { confirm = it; touch("confirm") }, "Підтвердження пароля", confirmError, "повторіть пароль", isPassword = true)

        Button(onClick = {
            touched = setOf("first", "last", "email", "password", "confirm")
            val ok = listOf(
                Validators.required(firstName, ""), Validators.required(lastName, ""),
                Validators.email(email), Validators.passwordLength(password), Validators.confirm(password, confirm)
            ).all { it == null }
            message = if (ok) "Оператора $firstName $lastName зареєстровано" else "Виправте помилки у формі"
        }, modifier = Modifier.padding(top = 8.dp)) { Text("Зареєструвати") }
        message?.let { Text(it, color = MaterialTheme.colorScheme.primary) }
    }
}
