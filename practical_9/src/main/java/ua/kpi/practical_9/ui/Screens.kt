package ua.kpi.practical_9.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Button
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import ua.kpi.practical_9.data.BasicTaskRepository
import ua.kpi.practical_9.data.TaskRepository
import ua.kpi.practical_9.data.TaskStats
import ua.kpi.practical_9.data.TaskStatus
import ua.kpi.practical_9.viewmodel.BasicTaskViewModel
import ua.kpi.practical_9.viewmodel.TaskAnalyticsViewModel
import ua.kpi.practical_9.viewmodel.TaskSort
import ua.kpi.practical_9.viewmodel.TasksViewModel

/**
 * Базовий рівень: одне локальне джерело (JSON-файл) і BasicTaskRepository
 * з методами вставки та отримання; форма з валідацією і список.
 */
@Composable
fun BasicTasksScreen(repository: BasicTaskRepository, vm: BasicTaskViewModel = viewModel(key = "basic") { BasicTaskViewModel(repository) }) {
    val tasks by vm.tasks.collectAsState(initial = emptyList())
    val form by vm.form.collectAsState()
    val error by vm.error.collectAsState()
    Column(Modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Header("Журнал ТО (локально)", "Repository → LocalDataSource (JSON-файл)")
        TaskFormView(form, vm::onFormChange, showPriority = false)
        error?.let { Text(it, color = MaterialTheme.colorScheme.error) }
        Button(onClick = vm::add, modifier = Modifier.fillMaxWidth()) { Text("Додати завдання") }
        Text("Записів: ${tasks.size}", style = MaterialTheme.typography.labelLarge)
        LazyColumn(verticalArrangement = Arrangement.spacedBy(6.dp)) { items(tasks, key = { it.id }) { TaskCard(it) } }
    }
}

/**
 * Середній рівень: два джерела (кеш + REST API), Repository обирає джерело,
 * розширені методи — пошук, оновлення, видалення; список оновлюється через StateFlow/Flow.
 */
@Composable
fun MediumTasksScreen(repository: TaskRepository, autoLoad: Boolean = true, vm: TasksViewModel = viewModel(key = "medium") { TasksViewModel(repository) }) {
    val tasks by vm.tasks.collectAsState(initial = emptyList())
    val query by vm.query.collectAsState()
    val message by vm.message.collectAsState()
    val loading by vm.loading.collectAsState()
    // Перше завантаження: кеш або сервер — вирішує репозиторій
    LaunchedEffect(Unit) { if (autoLoad) vm.refresh(force = false) }

    Column(Modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Header("Журнал ТО: сервер + кеш", "Repository поєднує RemoteDataSource і LocalDataSource")
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(onClick = { vm.refresh(false) }, enabled = !loading, modifier = Modifier.weight(1f)) { Text("Оновити") }
            OutlinedButton(onClick = { vm.refresh(true) }, enabled = !loading, modifier = Modifier.weight(1f)) { Text("З сервера") }
        }
        if (loading) LinearProgressIndicator(Modifier.fillMaxWidth())
        message?.let { Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.secondary) }
        OutlinedTextField(query, vm::onQueryChange, label = { Text("Пошук за турбіною або описом") }, singleLine = true, modifier = Modifier.fillMaxWidth())
        LazyColumn(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            items(tasks, key = { it.id }) { t -> TaskCard(t, onDelete = { vm.delete(t) }, onAdvance = { vm.advanceStatus(t) }) }
        }
    }
}

/**
 * Просунутий рівень: Repository агрегує дані (статистика, навантаження турбін),
 * кешування з TTL, обробка помилок, корутини; фільтр і сортування; адаптивна сітка.
 */
@Composable
fun AdvancedTasksScreen(repository: TaskRepository, autoLoad: Boolean = true, vm: TaskAnalyticsViewModel = viewModel(key = "advanced") { TaskAnalyticsViewModel(repository) }) {
    val stats by vm.stats.collectAsState(initial = TaskStats(0, 0, 0, 0, 0.0, 0.0, emptyList()))
    val tasks by vm.tasks.collectAsState(initial = emptyList())
    val status by vm.status.collectAsState()
    val sort by vm.sort.collectAsState()
    val message by vm.message.collectAsState()
    val loading by vm.loading.collectAsState()
    LaunchedEffect(Unit) { if (autoLoad) vm.refresh() }

    Column(Modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Header("Аналітика ТО", "Агрегація в репозиторії · фільтр і сортування")
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            StatTile("Відкриті", "${stats.open}", Modifier.weight(1f))
            StatTile("В роботі", "${stats.inProgress}", Modifier.weight(1f))
            StatTile("Год. в черзі", "%.1f".format(stats.openHours), Modifier.weight(1f))
            StatTile("Виконано", "%.0f%%".format(stats.completionPercent), Modifier.weight(1f))
        }
        Text("Найбільше навантаження: " + stats.byTurbine.take(3).joinToString { "${it.turbine} (%.1f год)".format(it.openHours) },
            style = MaterialTheme.typography.bodySmall)
        ChoiceRow(listOf<Pair<TaskStatus?, String>>(null to "Усі") + TaskStatus.entries.map { it to it.title }, status, vm::onStatusFilter)
        ChoiceRow(TaskSort.entries.map { it to it.title }, sort, vm::onSort)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedButton(onClick = vm::refresh, enabled = !loading) { Text("Синхронізувати") }
            message?.let { Text(it, style = MaterialTheme.typography.bodySmall, modifier = Modifier.padding(top = 12.dp)) }
        }
        if (loading) LinearProgressIndicator(Modifier.fillMaxWidth())
        // Адаптивна сітка: 1 колонка на телефоні, 2+ на планшеті
        LazyVerticalGrid(GridCells.Adaptive(320.dp), horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            items(tasks, key = { it.id }) { TaskCard(it) }
        }
    }
}

/**
 * Домашнє завдання: повний CRUD журналу ТО через Repository (сервер + кеш):
 * додавання, отримання, оновлення (редагування і статус), видалення, валідація.
 */
@Composable
fun HomeworkTasksScreen(repository: TaskRepository, autoLoad: Boolean = true, vm: TasksViewModel = viewModel(key = "homework") { TasksViewModel(repository) }) {
    val tasks by vm.tasks.collectAsState(initial = emptyList())
    val form by vm.form.collectAsState()
    val message by vm.message.collectAsState()
    val loading by vm.loading.collectAsState()
    LaunchedEffect(Unit) { if (autoLoad) vm.refresh(force = false) }

    Column(Modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Header("Журнал ТО ВЕС «Вітер-4»", if (form.editing == null) "Нове завдання" else "Редагування: ${form.editing!!.title}")
        TaskFormView(form, vm::onFormChange)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(onClick = vm::save, enabled = !loading, modifier = Modifier.weight(1f)) { Text(if (form.editing == null) "Додати" else "Зберегти") }
            if (form.editing != null) OutlinedButton(onClick = vm::cancelEdit, modifier = Modifier.weight(1f)) { Text("Скасувати") }
        }
        if (loading) LinearProgressIndicator(Modifier.fillMaxWidth())
        message?.let { Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.secondary) }
        LazyColumn(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            items(tasks.sortedBy { it.priority }, key = { it.id }) { t ->
                TaskCard(t, onEdit = { vm.edit(t) }, onDelete = { vm.delete(t) }, onAdvance = { vm.advanceStatus(t) })
            }
        }
    }
}
