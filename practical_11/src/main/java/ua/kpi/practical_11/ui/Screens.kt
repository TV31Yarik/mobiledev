package ua.kpi.practical_11.ui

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
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import ua.kpi.practical_11.data.AuthRepository
import ua.kpi.practical_11.data.Role
import ua.kpi.practical_11.viewmodel.AuthUiState
import ua.kpi.practical_11.viewmodel.AuthViewModel
import ua.kpi.practical_11.viewmodel.BasicAuthViewModel

@Composable
private fun Modifier.screen() = this.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp)

/** Базовий рівень: mocked-логін, токен генерується локально і зберігається у ViewModel. */
@Composable
fun BasicAuthScreen(vm: BasicAuthViewModel = viewModel(key = "basic") { BasicAuthViewModel() }, initialLogin: String = "") {
    var login by remember { mutableStateOf(initialLogin) }
    var password by remember { mutableStateOf("") }
    var submitted by remember { mutableStateOf(false) }
    val token by vm.token.collectAsState()
    val message by vm.message.collectAsState()
    Column(Modifier.screen(), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Header("Вхід (mocked)", "Токен генерується на пристрої та зберігається у ViewModel")
        LoginFields(login, { login = it }, password, { password = it }, submitted, false) { submitted = true; vm.login(login, password) }
        message?.let { (text, ok) -> MessageBanner(text, !ok) }
        token?.let { t ->
            Text("Токен:", style = MaterialTheme.typography.labelLarge)
            Text(t, fontFamily = FontFamily.Monospace, style = MaterialTheme.typography.bodySmall)
            vm.claims()?.let { Text("Дані з токена: користувач ${it.sub}, роль ${it.role}, діє ${it.secondsLeft()} с") }
        }
    }
}

/**
 * Середній рівень: вхід через API, токен у SharedPreferences, Interceptor підставляє
 * його в заголовки; захищений ресурс; перевірка терміну дії (короткий токен — 30 с).
 */
@Composable
fun MediumAuthScreen(repository: AuthRepository, vm: AuthViewModel = viewModel(key = "medium") { AuthViewModel(repository) }) {
    val state by vm.state.collectAsState()
    var login by remember { mutableStateOf("operator") }
    var password by remember { mutableStateOf("") }
    var submitted by remember { mutableStateOf(false) }
    var shortToken by remember { mutableStateOf(true) }
    Column(Modifier.screen(), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Header("Захищений доступ", "Token у SharedPreferences · Interceptor · /secure/report")
        val session = state.session
        if (session == null) {
            LoginFields(login, { login = it }, password, { password = it }, submitted, state.loading) { submitted = true; vm.login(login, password, shortToken) }
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("Короткий токен (30 с) для перевірки терміну дії", Modifier.weight(1f)); Switch(shortToken, { shortToken = it })
            }
        } else {
            SessionCard(session)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(onClick = vm::loadReport, enabled = !state.loading, modifier = Modifier.weight(1f)) { Text("Отримати звіт") }
                OutlinedButton(onClick = vm::logout, modifier = Modifier.weight(1f)) { Text("Вийти") }
            }
        }
        MessageBanner(state.message, state.isError)
        state.report?.let { ReportCard(it) }
    }
}

/**
 * Просунутий рівень: розмежування доступу за роллю з токена (admin/operator/viewer),
 * обробка звернень без токена, з підробленим токеном і без потрібних прав.
 */
@Composable
fun AdvancedAuthScreen(repository: AuthRepository, vm: AuthViewModel = viewModel(key = "advanced") { AuthViewModel(repository) }) {
    val state by vm.state.collectAsState()
    Column(Modifier.screen(), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Header("Доступ за ролями", "Роль закодовано в payload токена")
        val session = state.session
        if (session == null) {
            Text("Швидкий вхід тестовим користувачем:")
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Button(onClick = { vm.login("admin", "admin123") }, modifier = Modifier.weight(1f)) { Text("Адмін") }
                Button(onClick = { vm.login("operator", "wind2024") }, modifier = Modifier.weight(1f)) { Text("Оператор") }
                Button(onClick = { vm.login("viewer", "view2024") }, modifier = Modifier.weight(1f)) { Text("Гість") }
            }
            OutlinedButton(onClick = vm::requestWithoutToken, modifier = Modifier.fillMaxWidth()) { Text("Тест: запит без токена") }
        } else {
            SessionCard(session)
            RoleSections(session.role, state, vm)
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                OutlinedButton(onClick = vm::corruptTokenAndRequest, modifier = Modifier.weight(1f)) { Text("Тест: підроблений токен") }
                OutlinedButton(onClick = vm::logout, modifier = Modifier.weight(1f)) { Text("Вийти") }
            }
        }
        MessageBanner(state.message, state.isError)
    }
}

/** Розділи UI, які показуються або приховуються залежно від ролі. */
@Composable
fun RoleSections(role: Role, state: AuthUiState, vm: AuthViewModel) {
    // Доступно всім: загальна інформація
    Section("Загальна інформація", "Доступно всім ролям") { Text("ВЕС «Вітер-4»: 20 турбін, 50 МВт") }
    // Оператор і адміністратор: захищений звіт
    if (role.canSeeReport) {
        Section("Добовий звіт", "operator, admin") {
            Button(onClick = vm::loadReport, enabled = !state.loading) { Text("Завантажити звіт") }
            state.report?.let { ReportCard(it) }
        }
    } else {
        Text("🔒 Звіт недоступний для ролі «${role.title}»", color = MaterialTheme.colorScheme.error)
    }
    // Лише адміністратор: керування турбінами і користувачами
    if (role.canControlTurbines) {
        Section("Керування турбінами", "лише admin") {
            Text("Зупинити для обслуговування:", style = MaterialTheme.typography.bodySmall)
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                listOf(3, 7, 12).forEach { id -> OutlinedButton(onClick = { vm.stopTurbine(id) }, modifier = Modifier.weight(1f)) { Text("Т-$id", maxLines = 1) } }
            }
        }
    }
    if (role.canManageUsers) {
        Section("Користувачі", "лише admin") { Text("admin — адміністратор · operator — оператор · viewer — спостерігач") }
    } else {
        // Перевірка серверного захисту: спроба адмін-дії без прав → 403
        OutlinedButton(onClick = { vm.stopTurbine(3) }) { Text("Тест: адмін-дія без прав (очікується 403)") }
    }
}

@Composable
private fun Section(title: String, access: String, content: @Composable () -> Unit) {
    Card(Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)) {
        Column(Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text("$title · $access", style = MaterialTheme.typography.labelLarge)
            content()
        }
    }
}

/**
 * Домашнє завдання: форма входу з валідацією, вхід через mocked API, токен у сховищі,
 * захищений ресурс, помилки невірного логіну/пароля, UI за роллю.
 */
@Composable
fun HomeworkAuthScreen(repository: AuthRepository, vm: AuthViewModel = viewModel(key = "homework") { AuthViewModel(repository) }, startWithErrors: Boolean = false) {
    val state by vm.state.collectAsState()
    var login by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var submitted by remember { mutableStateOf(startWithErrors) }
    Column(Modifier.screen(), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        val session = state.session
        if (session == null) {
            Header("Вхід до диспетчерської ВЕС", "Користувачі: admin/admin123, operator/wind2024, viewer/view2024")
            LoginFields(login, { login = it }, password, { password = it }, submitted, state.loading) { submitted = true; vm.login(login, password) }
        } else {
            Header("Диспетчерська ВЕС «Вітер-4»", "Вміст залежить від ролі користувача")
            SessionCard(session)
            RoleSections(session.role, state, vm)
            OutlinedButton(onClick = vm::logout, modifier = Modifier.fillMaxWidth()) { Text("Вийти") }
        }
        MessageBanner(state.message, state.isError)
    }
}
