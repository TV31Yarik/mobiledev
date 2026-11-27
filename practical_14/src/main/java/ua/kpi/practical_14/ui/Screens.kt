package ua.kpi.practical_14.ui

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.background
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.layout.Box
import androidx.compose.material3.Button
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import ua.kpi.geo.EmptyState
import ua.kpi.geo.MapMode
import ua.kpi.geo.ObjectCard
import ua.kpi.geo.ObjectType
import ua.kpi.geo.StationMap
import ua.kpi.geo.color
import ua.kpi.geo.formatDate
import ua.kpi.practical_14.viewmodel.ListSort
import ua.kpi.practical_14.viewmodel.ObjectsViewModel

@Composable
private fun Header(title: String, subtitle: String) {
    Column(Modifier.fillMaxWidth().padding(bottom = 4.dp)) {
        Text(title, style = MaterialTheme.typography.headlineSmall, color = MaterialTheme.colorScheme.primary)
        Text(subtitle, style = MaterialTheme.typography.bodySmall)
    }
}

@Composable
private fun <T> Choice(options: List<Pair<T, String>>, selected: T, onSelect: (T) -> Unit) {
    Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        options.forEach { (v, l) -> if (v == selected) Button(onClick = { onSelect(v) }) { Text(l) } else OutlinedButton(onClick = { onSelect(v) }) { Text(l) } }
    }
}

/**
 * Базовий рівень: LazyColumn будує лише видимі рядки; дані — колекція з ViewModel.
 * key = id допомагає Compose правильно оновлювати елементи при зміні колекції.
 */
@Composable
fun BasicListScreen(vm: ObjectsViewModel = viewModel(key = "basic") { ObjectsViewModel() }) {
    val objects by vm.objects.collectAsState()
    Column(Modifier.fillMaxSize().padding(16.dp)) {
        Header("Енергетичні об'єкти", "LazyColumn · ${objects.size} записів")
        LazyColumn {
            items(objects, key = { it.id }) { o ->
                Row(Modifier.fillMaxWidth().padding(vertical = 10.dp), verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Box(Modifier.size(10.dp).background(o.type.color(), CircleShape))
                    Column {
                        Text(o.name, style = MaterialTheme.typography.titleMedium)
                        Text(o.type.title, style = MaterialTheme.typography.bodySmall)
                    }
                }
                HorizontalDivider()
            }
        }
    }
}

/** Середній рівень: картки з описом; натискання відкриває екран деталей (навігація з аргументом id). */
@Composable
fun MediumListScreen(vm: ObjectsViewModel = viewModel(key = "medium") { ObjectsViewModel() }, startDestination: String = "list") {
    val nav = rememberNavController()
    val objects by vm.objects.collectAsState()
    NavHost(nav, startDestination = startDestination) {
        composable("list") {
            Column(Modifier.fillMaxSize().padding(16.dp)) {
                Header("Об'єкти", "Натисніть картку, щоб переглянути деталі")
                LazyColumn(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(objects, key = { it.id }) { o -> ObjectCard(o, details = false, onClick = { nav.navigate("details/${o.id}") }) }
                }
            }
        }
        composable("details/{id}", arguments = listOf(navArgument("id") { type = NavType.IntType; defaultValue = 1 })) { entry ->
            val o = vm.find(entry.arguments?.getInt("id") ?: 1)
            Column(Modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                if (o == null) { EmptyState("Об'єкт не знайдено"); return@Column }
                Header(o.name, o.type.title)
                ObjectCard(o)
                listOf(
                    "Область" to "${o.region} обл.",
                    "Координати" to "%.2f° пн. ш., %.2f° сх. д.".format(o.pos.lat, o.pos.lon),
                    "Встановлена потужність" to "%.0f МВт".format(o.capacityMw),
                    "Прогноз на годину" to "%.1f МВт (%.0f%%)".format(o.forecastMw, o.loadPercent),
                    "Стан" to o.status.title,
                    "Оновлено" to formatDate(o.updatedAt)
                ).forEach { (k, v) ->
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) { Text(k); Text(v, style = MaterialTheme.typography.labelLarge) }
                }
                OutlinedButton(onClick = { nav.popBackStack() }) { Text("Назад до списку") }
            }
        }
    }
}

/**
 * Просунутий рівень: двостороння синхронізація списку і мапи.
 * Вибір картки → мапа фокусується на маркері й підсвічує його;
 * натискання маркера → список прокручується до картки й виділяє її.
 */
@Composable
fun AdvancedListMapScreen(
    vm: ObjectsViewModel = viewModel(key = "advanced") { ObjectsViewModel() },
    initialMapMode: MapMode = MapMode.OSM
) {
    val objects by vm.objects.collectAsState()
    val selectedId by vm.selectedId.collectAsState()
    var mapMode by remember { mutableStateOf(initialMapMode) }
    val listState = rememberLazyListState()
    // Реакція на вибір (у т.ч. з мапи): прокрутка списку до відповідної картки
    LaunchedEffect(selectedId) {
        val index = objects.indexOfFirst { it.id == selectedId }
        if (index >= 0) listState.animateScrollToItem(index)
    }
    val map: @Composable (Modifier) -> Unit = { m ->
        StationMap(objects, selectedId, null, mapMode, onMarkerClick = { vm.selectExact(it) }, modifier = m)
    }
    val list: @Composable (Modifier) -> Unit = { m ->
        LazyColumn(m, state = listState, verticalArrangement = Arrangement.spacedBy(6.dp)) {
            items(objects, key = { it.id }) { o -> ObjectCard(o, selected = o.id == selectedId, details = o.id == selectedId, onClick = { vm.select(o.id) }) }
        }
    }
    Column(Modifier.fillMaxSize().padding(horizontal = 12.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("Список ↔ мапа", style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
            Choice(MapMode.entries.map { it to it.title }, mapMode) { mapMode = it }
        }
        BoxWithConstraints(Modifier.fillMaxSize()) {
            if (maxWidth > 600.dp) {
                Row(Modifier.fillMaxSize(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    map(Modifier.weight(1f).fillMaxHeight())
                    list(Modifier.weight(1f))
                }
            } else {
                Column {
                    map(Modifier.fillMaxWidth().height(300.dp).clip(MaterialTheme.shapes.medium))
                    list(Modifier.padding(top = 8.dp))
                }
            }
        }
    }
}

/** ДЗ: картки (назва, розташування, прогноз), фільтр за типом і станом, сортування, порожній стан. */
@Composable
fun HomeworkListScreen(vm: ObjectsViewModel = viewModel(key = "homework") { ObjectsViewModel() }) {
    val visible by vm.visible.collectAsState(initial = emptyList())
    val type by vm.typeFilter.collectAsState()
    val onlyRunning by vm.onlyRunning.collectAsState()
    val sort by vm.sort.collectAsState()
    Column(Modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Header("Вітрова генерація України", "Прогноз потужності на найближчу годину")
        Choice(listOf<Pair<ObjectType?, String>>(null to "Усі") + ObjectType.entries.map { it to it.short }, type, vm::setType)
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("Лише працюючі", Modifier.weight(1f)); Switch(onlyRunning, vm::setOnlyRunning)
        }
        Choice(ListSort.entries.map { it to it.title }, sort, vm::setSort)
        Text("Знайдено: ${visible.size} · сумарний прогноз %.1f МВт".format(visible.sumOf { it.forecastMw }), style = MaterialTheme.typography.labelLarge)
        if (visible.isEmpty()) EmptyState("Немає об'єктів, що відповідають фільтрам")
        LazyColumn(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            items(visible, key = { it.id }) { o -> ObjectCard(o) }
        }
    }
}
