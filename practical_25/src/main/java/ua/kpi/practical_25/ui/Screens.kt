package ua.kpi.practical_25.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import ua.kpi.npp.data.NppCatalog
import ua.kpi.npp.data.NppTime
import ua.kpi.npp.data.RadiationAnalyzer
import ua.kpi.npp.ui.LevelChip
import ua.kpi.npp.ui.color
import ua.kpi.practical_25.data.label
import ua.kpi.practical_25.logic.Formatters
import ua.kpi.practical_25.logic.Shield
import ua.kpi.practical_25.viewmodel.CalculatorViewModel
import ua.kpi.practical_25.viewmodel.JournalViewModel
import ua.kpi.practical_25.viewmodel.MonitoringViewModel
import java.util.Locale

/** Ідентифікатори елементів для UI-тестів (Modifier.testTag). */
object Tags {
    const val RATE = "rate"; const val HOURS = "hours"; const val DIST_FROM = "distFrom"; const val DIST_TO = "distTo"; const val THICK = "thick"
    const val CALC = "calc"; const val RESULT = "result"; const val ERROR = "error"
    const val CONV_INPUT = "convInput"; const val CONV_OUT = "convOut"
    const val ADD = "add"; const val SAVE = "save"; const val DOSE = "dose"; const val LIST = "list"; const val DETAILS = "details"
    const val START = "start"; const val STOP = "stop"; const val POLLS = "polls"; const val ALARMS = "alarms"
}

@Composable
private fun Header(title: String, subtitle: String) {
    Text(title, style = MaterialTheme.typography.headlineSmall, color = MaterialTheme.colorScheme.primary)
    Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    Spacer(Modifier.height(8.dp))
}

@Composable
private fun Num(value: String, label: String, tag: String, modifier: Modifier = Modifier, onChange: (String) -> Unit) =
    OutlinedTextField(value, onChange, modifier.testTag(tag), label = { Text(label) }, singleLine = true,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal))

// ---------------------------------------------------------------------------
// ДЗ: калькулятор дози персоналу
// ---------------------------------------------------------------------------

@Composable
fun CalculatorScreen(vm: CalculatorViewModel) {
    val f by vm.form.collectAsStateWithLifecycle()
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp)) {
        Header("Дозиметричний калькулятор", "Доза персоналу за час роботи з урахуванням відстані та захисного екрана; денний ліміт 80 мкЗв")
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Num(f.rate, "мкЗв/год", Tags.RATE, Modifier.weight(1f)) { v -> vm.edit { it.copy(rate = v) } }
            Num(f.hours, "Час, год", Tags.HOURS, Modifier.weight(1f)) { v -> vm.edit { it.copy(hours = v) } }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Num(f.distanceFrom, "Виміряно на, м", Tags.DIST_FROM, Modifier.weight(1f)) { v -> vm.edit { it.copy(distanceFrom = v) } }
            Num(f.distanceTo, "Робота на, м", Tags.DIST_TO, Modifier.weight(1f)) { v -> vm.edit { it.copy(distanceTo = v) } }
        }
        Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            Shield.entries.forEach { s -> FilterChip(f.shield == s, { vm.edit { it.copy(shield = s) } }, { Text(s.title) }) }
        }
        if (f.shield != Shield.NONE) Num(f.thickness, "Товщина екрана, см", Tags.THICK, Modifier.fillMaxWidth()) { v -> vm.edit { it.copy(thickness = v) } }
        Spacer(Modifier.height(8.dp))
        Button(onClick = vm::calculate, modifier = Modifier.testTag(Tags.CALC)) { Text("Розрахувати") }
        f.error?.let { Text(it, color = MaterialTheme.colorScheme.error, modifier = Modifier.testTag(Tags.ERROR).padding(top = 6.dp)) }
        f.result?.let { r ->
            Card(Modifier.fillMaxWidth().padding(top = 10.dp).testTag(Tags.RESULT),
                colors = CardDefaults.cardColors(containerColor = if (r.exceeds) MaterialTheme.colorScheme.errorContainer else MaterialTheme.colorScheme.primaryContainer)) {
                Column(Modifier.padding(12.dp)) {
                    Text("Доза: ${Formatters.formatDose(r.dose)}", style = MaterialTheme.typography.titleMedium)
                    Text("Потужність на робочому місці: %.3f мкЗв/год".format(Locale.US, r.effectiveRate))
                    Text("Допустимий час: ${Formatters.formatHours(r.allowedHours)}")
                    Text("Частка денного ліміту: %.0f%%".format(Locale.US, r.limitShare * 100), fontWeight = FontWeight.Bold)
                    if (r.exceeds) Text("Перевищення ліміту! Скоротіть час або збільште відстань", color = MaterialTheme.colorScheme.error)
                }
            }
        }
    }
}

// ---------------------------------------------------------------------------
// Базовий: конвертер одиниць (допоміжні функції)
// ---------------------------------------------------------------------------

@Composable
fun ConverterScreen() {
    var text by remember { mutableStateOf("0.15") }
    val v = Formatters.parseDecimal(text)
    Column(Modifier.fillMaxSize().padding(16.dp)) {
        Header("Перетворення одиниць", "Допоміжні функції Formatters, покриті unit-тестами")
        Num(text, "Потужність дози, мкЗв/год", Tags.CONV_INPUT, Modifier.fillMaxWidth()) { text = it }
        Card(Modifier.fillMaxWidth().padding(top = 8.dp)) {
            Column(Modifier.padding(12.dp).testTag(Tags.CONV_OUT)) {
                if (v == null) Text("Некоректне число", color = MaterialTheme.colorScheme.error)
                else {
                    Text("≈ %.1f мкР/год".format(Locale.US, Formatters.sievertToRoentgen(v)))
                    Text("За добу: ${Formatters.formatDose(v * 24)}")
                    Text("За рік: ${Formatters.formatDose(v * 24 * 365)}")
                    Row(verticalAlignment = Alignment.CenterVertically) { Text("Рівень: "); LevelChip(ua.kpi.npp.data.RadiationLevel.of(v)) }
                }
            }
        }
    }
}

// ---------------------------------------------------------------------------
// Середній: журнал з навігацією між екранами
// ---------------------------------------------------------------------------

@Composable
fun JournalNav(vm: JournalViewModel) {
    val nav = rememberNavController()
    NavHost(nav, startDestination = "list") {
        composable("list") { JournalList(vm, onAdd = { vm.clearError(); nav.navigate("add") }, onOpen = { nav.navigate("details/$it") }) }
        composable("add") { AddReading(vm, onDone = { nav.popBackStack() }) }
        composable("details/{i}", arguments = listOf(navArgument("i") { type = NavType.IntType })) { e ->
            ReadingDetails(vm, e.arguments?.getInt("i") ?: 0, onBack = { nav.popBackStack() })
        }
    }
}

@Composable
private fun JournalList(vm: JournalViewModel, onAdd: () -> Unit, onOpen: (Int) -> Unit) {
    val s by vm.state.collectAsStateWithLifecycle()
    Column(Modifier.fillMaxSize().padding(16.dp)) {
        Header("Журнал вимірів", "Список → додавання → деталі (Navigation Compose)")
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("Записів: ${s.items.size}", Modifier.weight(1f))
            Button(onClick = onAdd, modifier = Modifier.testTag(Tags.ADD)) { Text("Додати вимір") }
        }
        if (s.saved) Text("Вимір збережено", color = MaterialTheme.colorScheme.primary)
        LazyColumn(Modifier.testTag(Tags.LIST)) {
            itemsIndexed(s.items) { i, r ->
                Row(Modifier.fillMaxWidth().clickable { onOpen(i) }.padding(vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text(r.label(), Modifier.weight(1f), style = MaterialTheme.typography.bodySmall)
                    Text("%.3f".format(Locale.US, r.doseRate), color = r.level.color(), fontWeight = FontWeight.Bold)
                }
                HorizontalDivider()
            }
        }
    }
}

@Composable
private fun AddReading(vm: JournalViewModel, onDone: () -> Unit) {
    val s by vm.state.collectAsStateWithLifecycle()
    var post by remember { mutableStateOf("P1") }
    var dose by remember { mutableStateOf("") }
    Column(Modifier.fillMaxSize().padding(16.dp)) {
        Header("Новий вимір", "Значення перевіряється перед збереженням")
        Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            NppCatalog.posts.take(5).forEach { p -> FilterChip(post == p.id, { post = p.id }, { Text(p.name.substringBefore(' ')) }) }
        }
        Num(dose, "Потужність дози, мкЗв/год", Tags.DOSE, Modifier.fillMaxWidth()) { dose = it }
        s.error?.let { Text(it, color = MaterialTheme.colorScheme.error, modifier = Modifier.testTag(Tags.ERROR)) }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(onClick = { if (vm.add(post, dose)) onDone() }, modifier = Modifier.testTag(Tags.SAVE)) { Text("Зберегти") }
            OutlinedButton(onClick = onDone) { Text("Скасувати") }
        }
    }
}

@Composable
private fun ReadingDetails(vm: JournalViewModel, index: Int, onBack: () -> Unit) {
    val s by vm.state.collectAsStateWithLifecycle()
    val r = s.items.getOrNull(index)
    Column(Modifier.fillMaxSize().padding(16.dp).testTag(Tags.DETAILS)) {
        Header("Деталі виміру", "Екран відкрито з аргументом навігації i=$index")
        if (r == null) Text("Запис не знайдено") else {
            Text(NppCatalog.post(r.postId)?.name ?: r.postId, style = MaterialTheme.typography.titleMedium)
            Text("Час: ${NppTime.dateTime(r.timeMillis)}")
            Text(RadiationAnalyzer.format(r.doseRate))
            Text("≈ %.0f мкР/год".format(Locale.US, Formatters.sievertToRoentgen(r.doseRate)))
            LevelChip(r.level)
        }
        TextButton(onClick = onBack) { Text("‹ Назад") }
    }
}

// ---------------------------------------------------------------------------
// Просунутий: моніторинг з опитуванням і тривогами
// ---------------------------------------------------------------------------

@Composable
fun MonitoringScreen(vm: MonitoringViewModel, autoStart: Boolean = false) {
    DisposableEffect(vm) { if (autoStart) vm.start(); onDispose { vm.stop() } }
    val s by vm.state.collectAsStateWithLifecycle()
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp)) {
        Header("Моніторинг постів", "Періодичне опитування джерела в корутині; тривога фіксується при переході рівня")
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            if (s.running) OutlinedButton(onClick = vm::stop, modifier = Modifier.testTag(Tags.STOP)) { Text("Зупинити") }
            else Button(onClick = vm::start, modifier = Modifier.testTag(Tags.START)) { Text("Запустити") }
            Text("Опитувань: ${s.polls}", Modifier.testTag(Tags.POLLS))
            LevelChip(s.maxLevel)
        }
        s.error?.let { Text(it, color = MaterialTheme.colorScheme.error) }
        s.latest.values.sortedBy { it.postId }.forEach { r ->
            Row(Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
                Text(NppCatalog.post(r.postId)?.name ?: r.postId, Modifier.weight(1f))
                Text("%.3f".format(Locale.US, r.doseRate), color = r.level.color(), fontWeight = FontWeight.Bold)
            }
        }
        Text("Події тривоги (${s.alarms.size})", style = MaterialTheme.typography.titleMedium, modifier = Modifier.padding(top = 8.dp).testTag(Tags.ALARMS))
        s.alarms.forEach { a -> Text("• ${a.reading.label()}: ${a.level.title} (%.3f)".format(Locale.US, a.reading.doseRate), style = MaterialTheme.typography.bodySmall, color = a.level.color()) }
    }
}
