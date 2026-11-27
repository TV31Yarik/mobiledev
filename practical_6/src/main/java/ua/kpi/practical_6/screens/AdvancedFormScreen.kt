package ua.kpi.practical_6.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch
import ua.kpi.practical_6.components.FormHeader
import ua.kpi.practical_6.components.PasswordStrength
import ua.kpi.practical_6.components.ResultBanner
import ua.kpi.practical_6.components.SubmitButton
import ua.kpi.practical_6.components.ValidatedField
import ua.kpi.practical_6.data.OperatorRegistry
import ua.kpi.practical_6.data.Validators

/** Стан форми просунутого рівня — усі поля в одному незмінному об'єкті. */
data class OperatorForm(
    val name: String = "",
    val email: String = "",
    val password: String = "",
    val confirm: String = "",
    val ratedPower: String = ""
)

/**
 * Просунутий рівень: UI розділено на composable-функції (FormHeader, ValidatedField,
 * PasswordStrength, SubmitButton, ResultBanner); комплексна перевірка — складність
 * пароля і унікальність email (асинхронний запит до OperatorRegistry); стан
 * завантаження після натискання кнопки; адаптивний layout у дві колонки на широкому екрані.
 */
@Composable
fun AdvancedFormScreen(initial: OperatorForm = OperatorForm(), validateOnStart: Boolean = false) {
    var form by remember { mutableStateOf(initial) }
    var showErrors by remember { mutableStateOf(validateOnStart) }
    var emailTakenError by remember { mutableStateOf<String?>(null) }
    var loading by remember { mutableStateOf(false) }
    var result by remember { mutableStateOf<Pair<String, Boolean>?>(null) }
    val scope = rememberCoroutineScope()

    // Синхронні правила; помилки показуються після першої спроби відправлення
    val errors = mapOf(
        "name" to Validators.required(form.name, "ПІБ оператора"),
        "email" to (Validators.email(form.email) ?: emailTakenError),
        "password" to Validators.passwordStrong(form.password),
        "confirm" to Validators.confirm(form.password, form.confirm),
        "power" to Validators.ratedPower(form.ratedPower)
    )
    fun e(key: String) = if (showErrors) errors[key] else null

    fun submit() {
        showErrors = true
        result = null
        if (errors.values.any { it != null }) return
        loading = true
        scope.launch {
            // Асинхронна бізнес-перевірка: чи вільний email, потім реєстрація
            if (!OperatorRegistry.isEmailFree(form.email)) {
                emailTakenError = "Цей email уже зареєстровано"
                result = "Реєстрацію відхилено" to false
            } else {
                OperatorRegistry.register(form.email)
                result = "Оператора ${form.name} зареєстровано, об'єкт ${form.ratedPower} кВт додано" to true
            }
            loading = false
        }
    }

    // Поля для облікового запису та поля для об'єкта — дві логічні групи
    val accountFields: @Composable () -> Unit = {
        ValidatedField(form.name, { form = form.copy(name = it) }, "ПІБ оператора", e("name"), "як у посвідченні", enabled = !loading)
        ValidatedField(form.email, { form = form.copy(email = it); emailTakenError = null }, "Електронна пошта", e("email"),
            "має бути унікальною", keyboardType = KeyboardType.Email, enabled = !loading)
        ValidatedField(form.ratedPower, { form = form.copy(ratedPower = it) }, "Потужність закріпленої турбіни, кВт", e("power"),
            "від 1 до 15 000 кВт", keyboardType = KeyboardType.Decimal, enabled = !loading)
    }
    val passwordFields: @Composable () -> Unit = {
        ValidatedField(form.password, { form = form.copy(password = it) }, "Пароль", e("password"),
            "8+ символів, цифра, велика літера", isPassword = true, enabled = !loading)
        PasswordStrength(form.password)
        ValidatedField(form.confirm, { form = form.copy(confirm = it) }, "Підтвердження пароля", e("confirm"), isPassword = true, enabled = !loading)
    }

    BoxWithConstraints(Modifier.fillMaxSize()) {
        val wide = maxWidth > 600.dp
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
            Column(
                Modifier.widthIn(max = 900.dp).fillMaxWidth().verticalScroll(rememberScrollState()).padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                FormHeader("Реєстрація оператора ВЕС", "Доступ до керування турбінами станції «Вітер-4»")
                if (wide) {
                    // Широкий екран: дві колонки
                    Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                        Column(Modifier.weight(1f)) { accountFields() }
                        Column(Modifier.weight(1f)) { passwordFields() }
                    }
                } else {
                    accountFields()
                    passwordFields()
                }
                Box(Modifier.padding(top = 8.dp)) { SubmitButton("Зареєструвати", loading = loading) { submit() } }
                result?.let { (msg, ok) -> ResultBanner(msg, ok) }
            }
        }
    }
}
