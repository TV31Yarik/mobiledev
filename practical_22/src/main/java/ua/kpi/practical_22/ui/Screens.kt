package ua.kpi.practical_22.ui

import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import ua.kpi.npp.data.NppTime
import ua.kpi.npp.data.RadiationAnalyzer
import ua.kpi.npp.data.RadiationNorms
import ua.kpi.npp.data.UnitStatus
import ua.kpi.npp.ui.LevelAlarm
import ua.kpi.npp.ui.LevelElevated
import ua.kpi.npp.ui.SimpleLineChart
import ua.kpi.npp.ui.color
import ua.kpi.practical_22.data.FileFormat
import ua.kpi.practical_22.data.JournalRecord
import ua.kpi.practical_22.data.JournalRepository
import ua.kpi.practical_22.data.Period
import ua.kpi.practical_22.data.SortField
import ua.kpi.practical_22.viewmodel.JournalState
import ua.kpi.practical_22.viewmodel.JournalViewModel
import java.util.Locale

@Composable
private fun Header(title: String, subtitle: String) {
    Text(title, style = MaterialTheme.typography.headlineSmall, color = MaterialTheme.colorScheme.primary)
    Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    Spacer(Modifier.height(8.dp))
}

@Composable
private fun Message(s: JournalState) {
    s.message?.let { Text(it, color = MaterialTheme.colorScheme.primary, style = MaterialTheme.typography.bodySmall) }
    if (s.errors.isNotEmpty()) {
        Card(Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
            Column(Modifier.padding(8.dp)) {
                Text("Помилки читання (${s.errors.size}):", color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.labelLarge)
                s.errors.take(4).forEach { Text("• $it", style = MaterialTheme.typography.bodySmall) }
            }
        }
    }
}

/** Інформація про файл і перші рядки його вмісту — видно, що саме записано на диск. */
@Composable
private fun FileInfo(s: JournalState) {
    Text("Файл: ${s.format.fileName} · ${if (s.fileExists) "${s.sizeBytes} байт, записів: ${s.records.size}" else "не існує"}",
        style = MaterialTheme.typography.labelMedium)
    if (s.preview.isNotEmpty()) {
        Text(s.preview.lines().take(7).joinToString("\n") { it.take(64) }, fontFamily = FontFamily.Monospace, fontSize = 10.sp, lineHeight = 13.sp,
            modifier = Modifier.fillMaxWidth().background(MaterialTheme.colorScheme.surfaceVariant, RoundedCornerShape(6.dp)).padding(6.dp))
    }
}

@Composable
private fun UnitChips(selected: Int?, allowAll: Boolean, onSelect: (Int?) -> Unit) {
    Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        if (allowAll) FilterChip(selected == null, { onSelect(null) }, { Text("Усі блоки") })
        (1..4).forEach { u -> FilterChip(selected == u, { onSelect(u) }, { Text("Блок $u") }) }
    }
}

@Composable
private fun NumberField(value: String, label: String, onChange: (String) -> Unit, modifier: Modifier = Modifier) =
    OutlinedTextField(value, onChange, modifier, label = { Text(label) }, singleLine = true,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal))

/** Рядок списку записів. */
@Composable
private fun RecordRow(r: JournalRecord) {
    Row(Modifier.fillMaxWidth().padding(vertical = 3.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(NppTime.dateTime(r.timeMillis), Modifier.width(112.dp), style = MaterialTheme.typography.bodySmall)
        Text("Бл.${r.unit}", Modifier.width(40.dp), style = MaterialTheme.typography.bodySmall)
        Text("%.1f МВт".format(Locale.US, r.powerMw), Modifier.weight(1f), style = MaterialTheme.typography.bodySmall)
        Text("%.3f".format(Locale.US, r.doseRate), color = r.level.color(), style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold)
    }
}

/** Таблиця з заголовками-кнопками сортування. */
@Composable
private fun RecordTable(s: JournalState, vm: JournalViewModel, limit: Int = 12, showStatus: Boolean = false) {
    Row(Modifier.fillMaxWidth()) {
        SortField.entries.forEach { f ->
            val arrow = if (s.sort == f) (if (s.descending) " ↓" else " ↑") else ""
            TextButton(onClick = { vm.setSort(f) }, modifier = Modifier.weight(1f)) {
                Text(f.title + arrow, style = MaterialTheme.typography.labelMedium, maxLines = 1, overflow = TextOverflow.Clip)
            }
        }
    }
    HorizontalDivider()
    val rows = s.visible
    rows.take(limit).forEach { r ->
        RecordRow(r)
        if (showStatus && (r.status != UnitStatus.RUNNING || r.note.isNotEmpty()))
            Text("   ${r.status.title}${if (r.note.isNotEmpty()) " — ${r.note}" else ""}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
    if (rows.size > limit) Text("… ще ${rows.size - limit} записів", style = MaterialTheme.typography.labelSmall)
    if (rows.isEmpty()) Text("Немає записів", style = MaterialTheme.typography.bodySmall)
}

// ---------------------------------------------------------------------------
// Базовий рівень: форма → CSV у внутрішньому сховищі → список
// ---------------------------------------------------------------------------

@Composable
fun BasicCsvScreen(repo: JournalRepository, autoLoad: Boolean = true, vm: JournalViewModel = viewModel(key = "csv") { JournalViewModel(repo, FileFormat.CSV, autoLoad = autoLoad) }) {
    val s by vm.state.collectAsStateWithLifecycle()
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp)) {
        Header("Журнал блоків у CSV", "Введені дані дописуються рядком у journal.csv (внутрішнє сховище), список читається з файлу")
        UnitChips(s.form.unit, false) { u -> vm.editForm { it.copy(unit = u ?: 1) } }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            NumberField(s.form.power, "Потужність, МВт", { v -> vm.editForm { it.copy(power = v) } }, Modifier.weight(1f))
            NumberField(s.form.dose, "Доза, мкЗв/год", { v -> vm.editForm { it.copy(dose = v) } }, Modifier.weight(1f))
        }
        s.form.error?.let { Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall) }
        Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(onClick = { vm.submit() }) { Text("Зберегти в CSV") }
            OutlinedButton(onClick = { vm.reload() }) { Text("Прочитати") }
            OutlinedButton(onClick = { vm.corrupt() }) { Text("Зіпсувати") }
        }
        Message(s)
        FileInfo(s)
        Spacer(Modifier.height(6.dp))
        Text("Записи з файлу (нові зверху)", style = MaterialTheme.typography.titleMedium)
        s.visible.take(10).forEach { RecordRow(it) }
    }
}

// ---------------------------------------------------------------------------
// Середній рівень: складна структура в JSON (Gson), таблиця
// ---------------------------------------------------------------------------

@Composable
fun MediumJsonScreen(repo: JournalRepository, autoLoad: Boolean = true, vm: JournalViewModel = viewModel(key = "json") { JournalViewModel(repo, FileFormat.JSON, autoLoad = autoLoad) }) {
    val s by vm.state.collectAsStateWithLifecycle()
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp)) {
        Header("Історія показників у JSON", "Кожен запис — об'єкт із вкладеними параметрами; Gson серіалізує модель і перевіряється кожне поле")
        UnitChips(s.form.unit, false) { u -> vm.editForm { it.copy(unit = u ?: 1) } }
        OutlinedTextField(s.form.time, { v -> vm.editForm { it.copy(time = v) } }, Modifier.fillMaxWidth(), label = { Text("Час (дд.мм.рррр гг:хх)") }, singleLine = true)
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            NumberField(s.form.power, "МВт", { v -> vm.editForm { it.copy(power = v) } }, Modifier.weight(1f))
            NumberField(s.form.ownNeeds, "Вл. потреби", { v -> vm.editForm { it.copy(ownNeeds = v) } }, Modifier.weight(1f))
            NumberField(s.form.dose, "мкЗв/год", { v -> vm.editForm { it.copy(dose = v) } }, Modifier.weight(1f))
        }
        Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            UnitStatus.entries.forEach { st -> FilterChip(s.form.status == st, { vm.editForm { it.copy(status = st) } }, { Text(st.title) }) }
        }
        s.form.error?.let { Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall) }
        Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(onClick = { vm.submit(requireAll = true) }) { Text("Зберегти в JSON") }
            OutlinedButton(onClick = { vm.fillDemo() }) { Text("Демо") }
            OutlinedButton(onClick = { vm.corrupt() }) { Text("Зіпсувати") }
        }
        Message(s)
        FileInfo(s)
        RecordTable(s, vm, limit = 8, showStatus = true)
    }
}

// ---------------------------------------------------------------------------
// Просунутий рівень: вибір джерела і періоду, фільтри, графік і статистика
// ---------------------------------------------------------------------------

@Composable
fun AdvancedAnalyticsScreen(repo: JournalRepository, autoLoad: Boolean = true, vm: JournalViewModel = viewModel(key = "adv") { JournalViewModel(repo, FileFormat.JSON, autoLoad = autoLoad) }) {
    val s by vm.state.collectAsStateWithLifecycle()
    var showDose by remember { mutableStateOf(true) }
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp)) {
        Header("Аналітика з локальних файлів", "Дані зчитуються з CSV або JSON, фільтруються за періодом і блоком та одразу будуються графіки")
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
            Text("Джерело:")
            FileFormat.entries.forEach { f -> FilterChip(s.format == f, { vm.setFormat(f) }, { Text(f.title) }) }
            TextButton(onClick = { vm.fillDemo() }) { Text("Демо") }
        }
        Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            Period.entries.forEach { p -> FilterChip(s.period == p, { vm.setPeriod(p) }, { Text(p.title) }) }
        }
        UnitChips(s.unitFilter, true, vm::setUnitFilter)
        Message(s)
        val rows = s.visible.sortedBy { it.timeMillis }
        val values = if (showDose) rows.map { it.doseRate } else rows.map { it.powerMw }
        Card(Modifier.fillMaxWidth().padding(vertical = 6.dp)) {
            Column(Modifier.padding(10.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(if (showDose) "Потужність дози, мкЗв/год" else "Електрична потужність, МВт", Modifier.weight(1f), style = MaterialTheme.typography.titleMedium)
                    TextButton(onClick = { showDose = !showDose }) { Text(if (showDose) "→ МВт" else "→ доза") }
                }
                SimpleLineChart(values, height = 140.dp,
                    thresholds = if (showDose) listOf(RadiationNorms.ELEVATED_FROM to LevelElevated) else emptyList(),
                    maxY = if (showDose) 0.4 else null)
                if (rows.isNotEmpty()) Text("${NppTime.dateTime(rows.first().timeMillis)} — ${NppTime.dateTime(rows.last().timeMillis)}", style = MaterialTheme.typography.labelSmall)
            }
        }
        val st = RadiationAnalyzer.stats(rows.map { it.doseRate })
        if (st != null) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Stat("Записів", "${rows.size}", Modifier.weight(1f))
                Stat("Сер. доза", "%.3f".format(Locale.US, st.average), Modifier.weight(1f))
                Stat("Макс. доза", "%.3f".format(Locale.US, st.max), Modifier.weight(1f))
                Stat("ГВт·год", "%.1f".format(Locale.US, rows.sumOf { it.powerMw } * 6 / 1000), Modifier.weight(1f))
            }
        }
        Spacer(Modifier.height(6.dp))
        RecordTable(s, vm, limit = 6)
    }
}

@Composable
private fun Stat(title: String, value: String, modifier: Modifier) {
    Card(modifier) {
        Column(Modifier.padding(6.dp)) {
            Text(title, style = MaterialTheme.typography.labelSmall)
            Text(value, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Bold, maxLines = 1)
        }
    }
}

// ---------------------------------------------------------------------------
// Домашнє завдання: журнал радіаційних показників блоків (CSV/JSON), сортування
// ---------------------------------------------------------------------------

@Composable
fun HomeworkJournalScreen(repo: JournalRepository, autoLoad: Boolean = true, vm: JournalViewModel = viewModel(key = "hw") { JournalViewModel(repo, FileFormat.CSV, autoLoad = autoLoad) }) {
    val s by vm.state.collectAsStateWithLifecycle()
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp)) {
        Header("Журнал АЕС: енергоблоки", "Додайте запис через форму — він збережеться у файл; список завантажується з файлу і сортується")
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
            Text("Формат:")
            FileFormat.entries.forEach { f -> FilterChip(s.format == f, { vm.setFormat(f) }, { Text(f.title) }) }
            TextButton(onClick = { vm.exportTo(if (s.format == FileFormat.CSV) FileFormat.JSON else FileFormat.CSV) }) {
                Text("Експорт у ${if (s.format == FileFormat.CSV) "JSON" else "CSV"}")
            }
        }
        UnitChips(s.form.unit, false) { u -> vm.editForm { it.copy(unit = u ?: 1) } }
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            NumberField(s.form.power, "Потужність, МВт", { v -> vm.editForm { it.copy(power = v) } }, Modifier.weight(1f))
            NumberField(s.form.dose, "Доза, мкЗв/год", { v -> vm.editForm { it.copy(dose = v) } }, Modifier.weight(1f))
        }
        s.form.error?.let { Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall) }
        Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(onClick = { vm.submit() }) { Text("Додати запис") }
            OutlinedButton(onClick = { vm.fillDemo() }) { Text("Демо-дані") }
            OutlinedButton(onClick = { vm.clear() }) { Text("Очистити") }
        }
        Message(s)
        Text("Файл ${s.format.fileName}: ${s.records.size} записів, ${s.sizeBytes} байт", style = MaterialTheme.typography.labelMedium)
        val alarms = s.records.count { it.doseRate >= RadiationNorms.ELEVATED_FROM }
        if (alarms > 0) Text("Записів з підвищеним фоном: $alarms", color = LevelAlarm, style = MaterialTheme.typography.labelMedium)
        Spacer(Modifier.height(4.dp))
        Text("Сортування: натисніть на заголовок (повторно — змінити напрямок)", style = MaterialTheme.typography.labelSmall,
            modifier = Modifier.clickable { vm.setSort(SortField.TIME) })
        RecordTable(s, vm, limit = 12, showStatus = true)
    }
}
