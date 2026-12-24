package ua.kpi.practical_24.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilterChip
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import ua.kpi.practical_24.report.Section
import ua.kpi.practical_24.viewmodel.ReportUiState
import ua.kpi.practical_24.viewmodel.ReportViewModel
import ua.kpi.practical_24.viewmodel.SavedReport

@Composable
private fun Header(title: String, subtitle: String) {
    Text(title, style = MaterialTheme.typography.headlineSmall, color = MaterialTheme.colorScheme.primary)
    Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    Spacer(Modifier.height(8.dp))
}

/** Кнопки генерації, прогрес, повідомлення. */
@Composable
private fun GenerateBar(s: ReportUiState, vm: ReportViewModel) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Button(onClick = vm::generate, enabled = !s.generating) { Text(if (s.generating) "Формування…" else "Сформувати PDF") }
        TextButton(onClick = { vm.previewNow() }, enabled = !s.generating) { Text("Лише перегляд") }
    }
    if (s.generating) LinearProgressIndicator(progress = { s.progress }, modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp))
    s.message?.let { Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary) }
}

/**
 * Попередній перегляд сторінок. Сторінки намальовано тим самим кодом, що й PDF,
 * але на Bitmap; перші [max] сторінок показуються в ряд, які можна гортати.
 */
@Composable
private fun Previews(s: ReportUiState, max: Int = 6) {
    if (s.previews.isEmpty()) return
    Text("Попередній перегляд (${s.pages} стор.)", style = MaterialTheme.typography.titleMedium, modifier = Modifier.padding(top = 8.dp))
    Row(Modifier.horizontalScroll(rememberScrollState()).padding(vertical = 4.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        s.previews.take(max).forEachIndexed { i, b ->
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Card(border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)) {
                    Image(b.asImageBitmap(), "Сторінка ${i + 1}", Modifier.width(if (s.previews.size == 1) 330.dp else 250.dp).aspectRatio(595f / 842f), contentScale = ContentScale.Fit)
                }
                Text("${i + 1}", style = MaterialTheme.typography.labelSmall)
            }
        }
    }
}

@Composable
private fun SavedList(s: ReportUiState, vm: ReportViewModel, open: (SavedReport) -> Unit) {
    if (s.saved.isEmpty()) return
    Text("Збережені звіти (filesDir/reports)", style = MaterialTheme.typography.titleMedium, modifier = Modifier.padding(top = 8.dp))
    s.saved.take(5).forEach { r ->
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("${r.name} · ${r.sizeKb} КБ", Modifier.weight(1f), style = MaterialTheme.typography.bodySmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
            TextButton(onClick = { open(r) }) { Text("Відкрити") }
            TextButton(onClick = { vm.delete(r) }) { Text("✕", color = Color(0xFFD23B30)) }
        }
    }
}

@Composable
private fun DaysChips(s: ReportUiState, vm: ReportViewModel) {
    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
        Text("Період:", style = MaterialTheme.typography.labelLarge)
        listOf(1, 7, 30).forEach { d -> FilterChip(s.spec.days == d, { vm.edit { it.copy(days = d) } }, { Text(if (d == 1) "1 доба" else "$d діб") }) }
    }
}

// Базовий рівень: текст + таблиця
@Composable
fun BasicReportScreen(vm: ReportViewModel, open: (SavedReport) -> Unit) {
    val s by vm.state.collectAsStateWithLifecycle()
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp)) {
        Header("PDF: стан енергоблоків", "Текстові пояснення і таблиця показників; файл зберігається у внутрішньому сховищі (PdfDocument)")
        GenerateBar(s, vm); Previews(s); SavedList(s, vm, open)
    }
}

// Середній рівень: графіки, діаграми, динамічні таблиці, стилі
@Composable
fun MediumReportScreen(vm: ReportViewModel, open: (SavedReport) -> Unit) {
    val s by vm.state.collectAsStateWithLifecycle()
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp)) {
        Header("PDF з графіками", "Таблиці формуються автоматично з вимірів за обраний період; графік фону, діаграма потужності, кольорові статуси")
        DaysChips(s, vm)
        GenerateBar(s, vm); Previews(s); SavedList(s, vm, open)
    }
}

// Просунутий рівень: багатосторінковий звіт з розділами і даними від користувача
@Composable
fun AdvancedReportScreen(vm: ReportViewModel, open: (SavedReport) -> Unit) {
    val s by vm.state.collectAsStateWithLifecycle()
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp)) {
        Header("Багатосторінковий звіт", "Титул, зміст із номерами сторінок, розділи на вибір; генерація у фоновому потоці з прогресом")
        OutlinedTextField(s.spec.title, { v -> vm.edit { it.copy(title = v) } }, Modifier.fillMaxWidth(), label = { Text("Назва звіту") }, singleLine = true)
        OutlinedTextField(s.spec.author, { v -> vm.edit { it.copy(author = v) } }, Modifier.fillMaxWidth(), label = { Text("Склав") }, singleLine = true)
        DaysChips(s, vm)
        Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
            Text("Блоки:", style = MaterialTheme.typography.labelLarge)
            (1..4).forEach { n -> FilterChip(n in s.spec.units, { vm.toggleUnit(n) }, { Text("№$n") }) }
        }
        Section.entries.forEach { sec ->
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.height(36.dp)) {
                Checkbox(sec in s.spec.sections, { vm.toggleSection(sec) })
                Text(sec.title, style = MaterialTheme.typography.bodyMedium)
            }
        }
        OutlinedTextField(s.spec.comment, { v -> vm.edit { it.copy(comment = v) } }, Modifier.fillMaxWidth(), label = { Text("Коментар до звіту") }, minLines = 2)
        GenerateBar(s, vm); Previews(s); SavedList(s, vm, open)
    }
}

// Домашнє завдання: звіт по конкретному енергоблоку
@Composable
fun HomeworkReportScreen(vm: ReportViewModel, open: (SavedReport) -> Unit) {
    val s by vm.state.collectAsStateWithLifecycle()
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp)) {
        Header("Звіт по енергоблоку", "Текст, таблиці показників, графіки потужності й фону та добовий виробіток обраного блока")
        Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            (1..4).forEach { n -> FilterChip(s.spec.unitNumber == n, { vm.edit { it.copy(unitNumber = n) } }, { Text("Блок №$n") }) }
        }
        DaysChips(s, vm)
        GenerateBar(s, vm); Previews(s); SavedList(s, vm, open)
    }
}
