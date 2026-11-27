package ua.kpi.practical_16.ui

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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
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
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import ua.kpi.geo.MapMode
import ua.kpi.geo.ObjectCard
import ua.kpi.geo.ObjectStatus
import ua.kpi.geo.ObjectType
import ua.kpi.geo.StationMap
import ua.kpi.practical_16.viewmodel.GeoSort
import ua.kpi.practical_16.viewmodel.GeoViewModel
import ua.kpi.practical_16.viewmodel.ObjectWithDistance

@Composable
private fun Header(title: String, subtitle: String) {
    Column(Modifier.fillMaxWidth()) {
        Text(title, style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.primary)
        Text(subtitle, style = MaterialTheme.typography.bodySmall)
    }
}

@Composable
private fun Toggle(label: String, on: Boolean, onClick: () -> Unit) {
    if (on) Button(onClick = onClick) { Text(label) } else OutlinedButton(onClick = onClick) { Text(label) }
}

@Composable
private fun ScrollRow(content: @Composable () -> Unit) {
    Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) { content() }
}

/** Перемикач джерела мапи + стан GPS. */
@Composable
private fun MapToolbar(vm: GeoViewModel, gps: Boolean, mapMode: MapMode, onMode: (MapMode) -> Unit) {
    ScrollRow { MapMode.entries.forEach { m -> Toggle(m.title, m == mapMode) { onMode(m) } } }
    if (gps) LocationController(vm) else {
        val loc by vm.location.collectAsState()
        LocationStatus(loc)
    }
}

/** Мапа з поточною позицією та маркерами, синхронізована з вибором у ViewModel. */
@Composable
private fun GeoMap(vm: GeoViewModel, mapMode: MapMode, height: Dp?, modifier: Modifier = Modifier) {
    val loc by vm.location.collectAsState()
    val selected by vm.selectedId.collectAsState()
    val visible by vm.visible.collectAsState(initial = emptyList())
    val m = if (height != null) modifier.fillMaxWidth().height(height) else modifier
    StationMap(visible.map { it.obj }, selected, loc.position, mapMode, onMarkerClick = vm::select, modifier = m.clip(MaterialTheme.shapes.medium))
}

/** Список, синхронізований з мапою: натискання маркера прокручує до картки, натискання картки — фокус мапи. */
@Composable
private fun SyncedList(vm: GeoViewModel, details: Boolean, modifier: Modifier = Modifier) {
    val selected by vm.selectedId.collectAsState()
    val visible by vm.visible.collectAsState(initial = emptyList())
    val state = rememberLazyListState()
    LaunchedEffect(selected, visible.size) {
        val i = visible.indexOfFirst { it.obj.id == selected }
        if (i >= 0) state.animateScrollToItem(i)
    }
    LazyColumn(modifier, state = state, verticalArrangement = Arrangement.spacedBy(6.dp)) {
        items(visible, key = { it.obj.id }) { (o, d): ObjectWithDistance ->
            ObjectCard(o, selected = o.id == selected, details = details && o.id == selected, distance = d,
                onClick = { vm.select(if (selected == o.id) null else o.id) })
        }
    }
}

/** Базовий рівень: мапа з маркерами всіх об'єктів і поточною позицією користувача. */
@Composable
fun BasicGeoScreen(vm: GeoViewModel = viewModel(key = "basic") { GeoViewModel() }, mapMode: MapMode = MapMode.OSM, gps: Boolean = true) {
    var mode by remember { mutableStateOf(mapMode) }
    Column(Modifier.fillMaxSize().padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Header("Енергетичні об'єкти на мапі", "Маркери об'єктів + ваша позиція (GPS)")
        MapToolbar(vm, gps, mode) { mode = it }
        GeoMap(vm, mode, null, Modifier.fillMaxWidth().weight(1f))
        Text("● ВЕС  ● ПС  ● СНЕ  ● Метео  ● Ви", style = MaterialTheme.typography.labelSmall)
    }
}

/** Середній рівень: InfoWindow на маркері, двостороння синхронізація мапи і списку. */
@Composable
fun MediumGeoScreen(vm: GeoViewModel = viewModel(key = "medium") { GeoViewModel() }, mapMode: MapMode = MapMode.OSM, gps: Boolean = true) {
    var mode by remember { mutableStateOf(mapMode) }
    Column(Modifier.fillMaxSize().padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Header("Мапа ↔ список", "Маркер → InfoWindow і виділення картки; картка → фокус мапи")
        MapToolbar(vm, gps, mode) { mode = it }
        GeoMap(vm, mode, 280.dp)
        SyncedList(vm, details = true)
    }
}

/**
 * Просунутий рівень: додаткові дані (потужність, стан, відстань), багаторівнева фільтрація
 * (тип, стан, потужність) і сортування (у т.ч. за відстанню від користувача), синхронізація,
 * адаптивний layout (на планшеті мапа і список поруч).
 */
@Composable
fun AdvancedGeoScreen(vm: GeoViewModel = viewModel(key = "advanced") { GeoViewModel() }, mapMode: MapMode = MapMode.OSM, gps: Boolean = true) {
    var mode by remember { mutableStateOf(mapMode) }
    val f by vm.filter.collectAsState()
    val visible by vm.visible.collectAsState(initial = emptyList())
    Column(Modifier.fillMaxSize().padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Header("Аналіз об'єктів поблизу", "Фільтри · сортування за відстанню · синхронізація")
        MapToolbar(vm, gps, mode) { mode = it }
        ScrollRow { ObjectType.entries.forEach { t -> Toggle(t.short, t in f.types) { vm.toggleType(t) } }
            ObjectStatus.entries.forEach { s -> Toggle(s.title, s in f.statuses) { vm.toggleStatus(s) } } }
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("≥ %.0f МВт".format(f.minCapacity), style = MaterialTheme.typography.bodySmall)
            Slider(f.minCapacity.toFloat(), { vm.setMinCapacity(it.toDouble()) }, valueRange = 0f..250f, modifier = Modifier.weight(1f))
        }
        ScrollRow { Text("Сорт.:"); GeoSort.entries.forEach { s -> Toggle(s.title, f.sort == s) { vm.setSort(s) } } }
        visible.firstOrNull { it.distanceKm != null }?.takeIf { f.sort == GeoSort.DISTANCE }?.let {
            Text("Найближчий: ${it.obj.name} — %.0f км".format(it.distanceKm), style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.secondary)
        }
        BoxWithConstraints(Modifier.fillMaxSize()) {
            if (maxWidth > 600.dp) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    GeoMap(vm, mode, null, Modifier.weight(1f).fillMaxHeight())
                    SyncedList(vm, details = true, modifier = Modifier.weight(1f))
                }
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    GeoMap(vm, mode, 240.dp)
                    SyncedList(vm, details = false)
                }
            }
        }
    }
}

/**
 * ДЗ: мапа з маркерами енергетичних об'єктів, поточна геолокація (LocationManager + Flow),
 * спливаючі вікна з інформацією, обробка відсутності дозволу, список найближчих об'єктів.
 */
@Composable
fun HomeworkGeoScreen(vm: GeoViewModel = viewModel(key = "homework") { GeoViewModel() }, mapMode: MapMode = MapMode.OSM, gps: Boolean = true) {
    var mode by remember { mutableStateOf(mapMode) }
    val visible by vm.visible.collectAsState(initial = emptyList())
    val loc by vm.location.collectAsState()
    Column(Modifier.fillMaxSize().padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Header("Вітрова енергетика поруч з вами", "GPS · маркери · InfoWindow")
        MapToolbar(vm, gps, mode) { mode = it }
        GeoMap(vm, mode, 330.dp)
        if (loc.position != null) {
            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer), modifier = Modifier.fillMaxWidth()) {
                Column(Modifier.padding(8.dp)) {
                    Text("Найближчі до вас:", style = MaterialTheme.typography.labelLarge)
                    visible.sortedBy { it.distanceKm }.take(3).forEach { (o, d) ->
                        Text("${o.name} — %.0f км · %s".format(d ?: 0.0, o.status.title), style = MaterialTheme.typography.bodySmall)
                    }
                }
            }
        }
        SyncedList(vm, details = true)
    }
}
