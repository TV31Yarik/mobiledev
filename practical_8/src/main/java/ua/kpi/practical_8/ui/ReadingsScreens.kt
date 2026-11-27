package ua.kpi.practical_8.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import ua.kpi.practical_8.data.local.WindReading
import ua.kpi.practical_8.data.repository.ReadingRepository
import ua.kpi.practical_8.ui.components.ActionButtons
import ua.kpi.practical_8.ui.components.Header
import ua.kpi.practical_8.ui.components.InputField
import ua.kpi.practical_8.ui.components.ListItemCard
import ua.kpi.practical_8.viewmodel.ReadingsViewModel

private val timeFormat = SimpleDateFormat("dd.MM HH:mm", Locale.getDefault())
private fun WindReading.subtitle() = "%.0f кВт · %s · %s".format(powerKw, note, timeFormat.format(Date(timestamp)))

/**
 * Базовий рівень: одна сутність WindReading, Repository з методами вставки та отримання,
 * ViewModel і простий UI — поле, кнопка «Зберегти» і список збережених значень.
 */
@Composable
fun BasicReadingsScreen(repository: ReadingRepository, vm: ReadingsViewModel = viewModel(key = "basic") { ReadingsViewModel(repository) }) {
    val form by vm.form.collectAsState()
    val error by vm.error.collectAsState()
    // Flow з Room → State: список оновлюється після кожної вставки
    val readings by vm.readings.collectAsState(initial = emptyList())

    Column(Modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Header("Журнал вітру", "Room Database · таблиця wind_readings")
        InputField(form.speed, vm::onSpeedChange, "Швидкість вітру, м/с", number = true)
        error?.let { Text(it, color = MaterialTheme.colorScheme.error) }
        ActionButtons("Зберегти", vm::save)
        Text("Збережено записів: ${readings.size}", style = MaterialTheme.typography.labelLarge)
        LazyColumn(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            items(readings, key = { it.id }) { r ->
                ListItemCard("%.1f м/с".format(r.windSpeed), r.subtitle())
            }
        }
    }
}

/**
 * Домашнє завдання: повний CRUD показань вітру — додавання, отримання (список),
 * оновлення (режим редагування) і видалення; валідація введених значень.
 */
@Composable
fun HomeworkReadingsScreen(repository: ReadingRepository, vm: ReadingsViewModel = viewModel(key = "homework") { ReadingsViewModel(repository) }) {
    val form by vm.form.collectAsState()
    val error by vm.error.collectAsState()
    val readings by vm.readings.collectAsState(initial = emptyList())
    val editing = form.editingId != null

    Column(Modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Header("Показання вітру ВЕС", if (editing) "Редагування запису №${form.editingId}" else "Новий запис")
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            InputField(form.speed, vm::onSpeedChange, "Вітер, м/с", Modifier.weight(1f), number = true)
            InputField(form.note, vm::onNoteChange, "Коментар", Modifier.weight(2f))
        }
        error?.let { Text(it, color = MaterialTheme.colorScheme.error) }
        if (editing) ActionButtons("Оновити", vm::save, "Скасувати", vm::cancelEdit)
        else ActionButtons("Додати", vm::save)
        val avg = if (readings.isEmpty()) 0.0 else readings.sumOf { it.windSpeed } / readings.size
        Text("Записів: ${readings.size} · середній вітер %.1f м/с".format(avg), style = MaterialTheme.typography.labelLarge)
        LazyColumn(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            items(readings, key = { it.id }) { r ->
                ListItemCard("%.1f м/с".format(r.windSpeed), r.subtitle(), onEdit = { vm.edit(r) }, onDelete = { vm.delete(r) })
            }
        }
    }
}
