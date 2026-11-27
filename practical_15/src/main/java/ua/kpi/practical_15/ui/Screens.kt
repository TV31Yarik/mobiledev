package ua.kpi.practical_15.ui

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import ua.kpi.geo.EmptyState
import ua.kpi.geo.ObjectCard
import ua.kpi.geo.ObjectStatus
import ua.kpi.geo.ObjectType
import ua.kpi.practical_15.data.SortKey
import ua.kpi.practical_15.viewmodel.FilterViewModel

@Composable
private fun Header(title: String, subtitle: String) {
    Column(Modifier.fillMaxWidth()) {
        Text(title, style = MaterialTheme.typography.headlineSmall, color = MaterialTheme.colorScheme.primary)
        Text(subtitle, style = MaterialTheme.typography.bodySmall)
    }
}

/** Поле пошуку з кнопкою очищення. */
@Composable
private fun SearchField(value: String, onChange: (String) -> Unit) {
    OutlinedTextField(
        value, onChange, label = { Text("Пошук за назвою") }, singleLine = true, modifier = Modifier.fillMaxWidth(),
        leadingIcon = { Icon(Icons.Filled.Search, null) },
        trailingIcon = { if (value.isNotEmpty()) IconButton(onClick = { onChange("") }) { Icon(Icons.Filled.Clear, "Очистити") } }
    )
}

/** Кнопка-перемикач (вибрана — заповнена). */
@Composable
private fun Toggle(label: String, on: Boolean, onClick: () -> Unit) {
    if (on) Button(onClick = onClick) { Text(label) } else OutlinedButton(onClick = onClick) { Text(label) }
}

@Composable
private fun ScrollRow(content: @Composable () -> Unit) {
    Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) { content() }
}

private fun arrow(desc: Boolean) = if (desc) " ↓" else " ↑"

/** Базовий рівень: пошук за назвою, сортування за назвою або типом. */
@Composable
fun BasicFilterScreen(vm: FilterViewModel = viewModel(key = "basic") { FilterViewModel() }) {
    val q by vm.query.collectAsState()
    val list by vm.visible.collectAsState(initial = emptyList())
    Column(Modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Header("Пошук об'єктів", "Список оновлюється під час введення")
        SearchField(q.search, vm::setSearch)
        ScrollRow {
            Text("Сортування:")
            listOf(SortKey.NAME, SortKey.TYPE).forEach { k -> Toggle(k.title + if (q.primary == k) arrow(q.primaryDesc) else "", q.primary == k) { vm.setPrimary(k) } }
        }
        Text("Знайдено ${list.size} з ${vm.total}", style = MaterialTheme.typography.labelLarge)
        if (list.isEmpty()) EmptyState("За запитом «${q.search}» нічого не знайдено")
        LazyColumn(verticalArrangement = Arrangement.spacedBy(4.dp)) { items(list, key = { it.id }) { ObjectCard(it, details = false) } }
    }
}

/** Середній рівень: комбінована фільтрація (тип + мінімальна потужність) і сортування за кількома критеріями. */
@Composable
fun MediumFilterScreen(vm: FilterViewModel = viewModel(key = "medium") { FilterViewModel() }) {
    val q by vm.query.collectAsState()
    val list by vm.visible.collectAsState(initial = emptyList())
    Column(Modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Header("Фільтри та сортування", "Тип · потужність · кілька критеріїв сортування")
        ScrollRow {
            Toggle("Усі", q.types.isEmpty()) { vm.setSingleType(null) }
            ObjectType.entries.forEach { t -> Toggle(t.short, t in q.types && q.types.size == 1) { vm.setSingleType(t) } }
        }
        Text("Мінімальна встановлена потужність: %.0f МВт".format(q.minCapacityMw))
        Slider(q.minCapacityMw.toFloat(), { vm.setMinCapacity(it.toDouble()) }, valueRange = 0f..250f, steps = 9)
        ScrollRow {
            Text("Сорт.:")
            listOf(SortKey.CAPACITY, SortKey.FORECAST, SortKey.NAME).forEach { k -> Toggle(k.title + if (q.primary == k) arrow(q.primaryDesc) else "", q.primary == k) { vm.setPrimary(k) } }
        }
        Text("Показано ${list.size} з ${vm.total}", style = MaterialTheme.typography.labelLarge)
        if (list.isEmpty()) EmptyState("Немає об'єктів з такими параметрами")
        LazyColumn(verticalArrangement = Arrangement.spacedBy(4.dp)) { items(list, key = { it.id }) { ObjectCard(it) } }
    }
}

/**
 * Просунутий рівень: багаторівнева фільтрація (кілька типів, кілька станів, потужність),
 * двоступеневе сортування з напрямком, вибір елементів з підсумком.
 */
@Composable
fun AdvancedFilterScreen(vm: FilterViewModel = viewModel(key = "advanced") { FilterViewModel() }) {
    val q by vm.query.collectAsState()
    val list by vm.visible.collectAsState(initial = emptyList())
    val selected by vm.selected.collectAsState()
    Column(Modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            androidx.compose.foundation.layout.Box(Modifier.weight(1f)) { Header("Розширений пошук", "Кілька фільтрів одночасно · 2 рівні сортування") }
            TextButton(onClick = vm::reset) { Text("Скинути") }
        }
        SearchField(q.search, vm::setSearch)
        ScrollRow { Text("Типи:"); ObjectType.entries.forEach { t -> Toggle(t.short, t in q.types) { vm.toggleType(t) } } }
        ScrollRow { Text("Стан:"); ObjectStatus.entries.forEach { s -> Toggle(s.title, s in q.statuses) { vm.toggleStatus(s) } } }
        Text("Потужність ≥ %.0f МВт".format(q.minCapacityMw), style = MaterialTheme.typography.bodySmall)
        Slider(q.minCapacityMw.toFloat(), { vm.setMinCapacity(it.toDouble()) }, valueRange = 0f..250f)
        ScrollRow { Text("1:"); SortKey.entries.forEach { k -> Toggle(k.title + if (q.primary == k) arrow(q.primaryDesc) else "", q.primary == k) { vm.setPrimary(k) } } }
        ScrollRow {
            Text("2:"); Toggle("—", q.secondary == null) { vm.setSecondary(null) }
            SortKey.entries.filter { it != q.primary }.forEach { k -> Toggle(k.title + if (q.secondary == k) arrow(q.secondaryDesc) else "", q.secondary == k) { vm.setSecondary(k) } }
        }
        if (selected.isNotEmpty()) {
            val sel = vm.objectsById(selected)
            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer), modifier = Modifier.fillMaxWidth()) {
                Row(Modifier.padding(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text("Вибрано ${sel.size}: %.0f МВт встановлено, %.1f МВт прогноз".format(sel.sumOf { it.capacityMw }, sel.sumOf { it.forecastMw }), Modifier.weight(1f))
                    TextButton(onClick = vm::clearSelection) { Text("Зняти") }
                }
            }
        }
        Text("Результат: ${list.size}", style = MaterialTheme.typography.labelLarge)
        if (list.isEmpty()) EmptyState("Жоден об'єкт не відповідає всім фільтрам")
        LazyColumn(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            items(list, key = { it.id }) { o ->
                ObjectCard(o, selected = o.id in selected, details = false, onClick = { vm.toggleSelected(o.id) },
                    trailing = { Checkbox(checked = o.id in selected, onCheckedChange = { vm.toggleSelected(o.id) }) })
            }
        }
    }
}

/** ДЗ: пошук за назвою, сортування за потужністю або датою, фільтр за типом (ViewModel + StateFlow). */
@Composable
fun HomeworkFilterScreen(vm: FilterViewModel = viewModel(key = "homework") { FilterViewModel() }) {
    val q by vm.query.collectAsState()
    val list by vm.visible.collectAsState(initial = emptyList())
    Column(Modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Header("Об'єкти вітрової енергетики", "Назва · тип · потужність · дата оновлення")
        SearchField(q.search, vm::setSearch)
        ScrollRow {
            Toggle("Усі", q.types.isEmpty()) { vm.setSingleType(null) }
            ObjectType.entries.forEach { t -> Toggle(t.short, q.types == setOf(t)) { vm.setSingleType(t) } }
        }
        ScrollRow {
            Text("Сортувати:")
            listOf(SortKey.CAPACITY, SortKey.UPDATED).forEach { k -> Toggle(k.title + if (q.primary == k) arrow(q.primaryDesc) else "", q.primary == k) { vm.setPrimary(k) } }
        }
        Text("Знайдено ${list.size} з ${vm.total}", style = MaterialTheme.typography.labelLarge)
        if (list.isEmpty()) EmptyState("Нічого не знайдено — змініть пошук або фільтр")
        LazyColumn(verticalArrangement = Arrangement.spacedBy(4.dp)) { items(list, key = { it.id }) { ObjectCard(it) } }
    }
}
