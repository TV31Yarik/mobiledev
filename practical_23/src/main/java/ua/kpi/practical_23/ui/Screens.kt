package ua.kpi.practical_23.ui

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.rememberTransformableState
import androidx.compose.foundation.gestures.transformable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import ua.kpi.npp.data.NppTime
import ua.kpi.npp.ui.LevelAlarm
import ua.kpi.practical_23.media.ENERGY_OBJECTS
import ua.kpi.practical_23.media.MediaItem
import ua.kpi.practical_23.media.MediaSort
import ua.kpi.practical_23.media.MediaType
import ua.kpi.practical_23.media.formatBytes
import ua.kpi.practical_23.viewmodel.MediaState
import ua.kpi.practical_23.viewmodel.MediaViewModel

/**
 * Дії, що потребують системних вікон (Photo Picker, вибір документів, камера, зовнішній переглядач).
 * Створюються в MainActivity через rememberLauncherForActivityResult; у тестах — порожні.
 */
class Pickers(
    val pickPhotos: () -> Unit = {},
    val pickDocuments: () -> Unit = {},
    val takePhoto: () -> Unit = {},
    val addDemo: (Set<MediaType>) -> Unit = {},
    val openExternal: (MediaItem) -> Unit = {}
) {
    companion object { val NONE = Pickers() }
}

@Composable
private fun Header(title: String, subtitle: String) {
    Text(title, style = MaterialTheme.typography.headlineSmall, color = MaterialTheme.colorScheme.primary)
    Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    Spacer(Modifier.height(8.dp))
}

@Composable
private fun Messages(s: MediaState) {
    s.messages.forEach {
        Text(it, style = MaterialTheme.typography.bodySmall, color = if (it.startsWith("Відхилено")) LevelAlarm else MaterialTheme.colorScheme.primary)
    }
}

private val typeColor = mapOf(MediaType.PHOTO to Color(0xFF0B6E80), MediaType.PDF to Color(0xFFC62828), MediaType.DOCX to Color(0xFF1E5AA8))

/** Мініатюра: для фото й PDF — зображення з кешу, для DOCX — кольорова «обкладинка» з типом. */
@Composable
private fun Thumb(item: MediaItem, s: MediaState, modifier: Modifier) {
    val bmp = s.thumbs[item.id]
    Box(modifier.clip(RoundedCornerShape(8.dp)).background(MaterialTheme.colorScheme.surfaceVariant), contentAlignment = Alignment.Center) {
        if (bmp != null) Image(bmp.asImageBitmap(), item.title, Modifier.fillMaxSize(), contentScale = if (item.type == MediaType.PHOTO) ContentScale.Crop else ContentScale.Fit)
        else Text(item.type.title, color = Color.White, fontWeight = FontWeight.Bold, fontSize = 13.sp,
            modifier = Modifier.background(typeColor.getValue(item.type), RoundedCornerShape(4.dp)).padding(horizontal = 8.dp, vertical = 4.dp))
        if (item.type != MediaType.PHOTO && bmp != null)
            Text(item.type.title, color = Color.White, fontSize = 10.sp, modifier = Modifier.align(Alignment.TopStart).padding(4.dp)
                .background(typeColor.getValue(item.type), RoundedCornerShape(3.dp)).padding(horizontal = 4.dp))
    }
}

/** Галерея: сітка у 2–3 стовпці (без LazyGrid, бо екран прокручується цілком). */
@Composable
private fun Gallery(items: List<MediaItem>, s: MediaState, columns: Int, onClick: (MediaItem) -> Unit, caption: @Composable (MediaItem) -> Unit) {
    items.chunked(columns).forEach { row ->
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(vertical = 4.dp)) {
            row.forEach { item ->
                Column(Modifier.weight(1f).clickable { onClick(item) }) {
                    Thumb(item, s, Modifier.fillMaxWidth().aspectRatio(4f / 3f))
                    caption(item)
                }
            }
            repeat(columns - row.size) { Spacer(Modifier.weight(1f)) }
        }
    }
}

/** Рядок списку з мініатюрою, назвою, датою і розміром. */
@Composable
private fun ListRow(item: MediaItem, s: MediaState, onClick: () -> Unit, trailing: @Composable () -> Unit = {}) {
    Row(Modifier.fillMaxWidth().clickable(onClick = onClick).padding(vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
        Thumb(item, s, Modifier.size(64.dp, 48.dp))
        Spacer(Modifier.width(10.dp))
        Column(Modifier.weight(1f)) {
            Text(item.title, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text("${item.type.title} · ${NppTime.dateTime(item.addedAt)} · ${formatBytes(item.sizeBytes)}", style = MaterialTheme.typography.labelSmall)
        }
        trailing()
    }
}

/** Вбудований переглядач: фото з масштабуванням жестом, сторінки PDF, текст DOCX. */
@Composable
private fun ViewerCard(s: MediaState, vm: MediaViewModel, pickers: Pickers) {
    val v = s.viewer ?: return
    var scale by remember(v.item.id) { mutableFloatStateOf(1f) }
    val tr = rememberTransformableState { zoom, _, _ -> scale = (scale * zoom).coerceIn(1f, 4f) }
    Card(Modifier.fillMaxWidth().padding(vertical = 6.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer)) {
        Column(Modifier.padding(10.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(v.item.title, Modifier.weight(1f), style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                TextButton(onClick = vm::closeViewer) { Text("Закрити") }
            }
            v.image?.let {
                Image(it.asImageBitmap(), v.item.title, Modifier.fillMaxWidth().heightIn(max = 300.dp).clip(RoundedCornerShape(6.dp))
                    .transformable(tr).graphicsLayer(scaleX = scale, scaleY = scale), contentScale = ContentScale.Fit)
            }
            v.text?.let {
                Text(it, style = MaterialTheme.typography.bodySmall, modifier = Modifier.fillMaxWidth().background(Color.White, RoundedCornerShape(6.dp)).padding(10.dp), color = Color(0xFF222222))
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (v.item.type == MediaType.PDF) {
                    TextButton(onClick = { vm.open(v.item, v.page - 1) }, enabled = v.page > 0) { Text("‹") }
                    Text("Сторінка ${v.page + 1} з ${v.pages}", style = MaterialTheme.typography.labelMedium)
                    TextButton(onClick = { vm.open(v.item, v.page + 1) }, enabled = v.page < v.pages - 1) { Text("›") }
                }
                if (v.item.type == MediaType.PHOTO)
                    Text("${v.item.width}×${v.item.height}, ${formatBytes(v.item.sizeBytes)} (оригінал ${v.item.originalWidth}×${v.item.originalHeight}, ${formatBytes(v.item.originalBytes)})",
                        style = MaterialTheme.typography.labelSmall, modifier = Modifier.weight(1f))
                else Spacer(Modifier.weight(1f))
                TextButton(onClick = { pickers.openExternal(v.item) }) { Text("Відкрити…") }
            }
        }
    }
}

@Composable
private fun SortRow(s: MediaState, vm: MediaViewModel, options: List<MediaSort> = MediaSort.entries) {
    Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
        Text("Сортування:", style = MaterialTheme.typography.labelMedium)
        options.forEach { o ->
            FilterChip(s.sort == o, { vm.setSort(o) }, { Text(o.title + if (s.sort == o) (if (s.descending) " ↓" else " ↑") else "") })
        }
    }
}

@Composable
private fun TypeFilter(s: MediaState, vm: MediaViewModel) {
    Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        FilterChip(s.typeFilter == null, { vm.setFilter(null) }, { Text("Усі (${s.items.count { s.objectId == null || it.objectId == s.objectId }})") })
        MediaType.entries.forEach { t -> FilterChip(s.typeFilter == t, { vm.setFilter(t) }, { Text(t.title) }) }
    }
}

@Composable
private fun ObjectChips(s: MediaState, vm: MediaViewModel) {
    Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        ENERGY_OBJECTS.forEach { o ->
            val n = s.items.count { it.objectId == o.id }
            FilterChip(s.objectId == o.id, { vm.selectObject(o.id) }, { Text(if (n > 0) "${o.name} ($n)" else o.name) })
        }
    }
}

// ---------------------------------------------------------------------------
// Базовий рівень: галерея фото з оптимізацією розміру
// ---------------------------------------------------------------------------

@Composable
fun BasicMediaScreen(vm: MediaViewModel, pickers: Pickers) {
    val s by vm.state.collectAsStateWithLifecycle()
    val photos = s.items.filter { it.type == MediaType.PHOTO }.sortedByDescending { it.addedAt }
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp)) {
        Header("Фотогалерея об'єктів АЕС", "Фото обираються через системний Photo Picker або камеру, зменшуються до 1600 px і зберігаються у внутрішній пам'яті")
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(onClick = pickers.pickPhotos) { Text("Галерея") }
            OutlinedButton(onClick = pickers.takePhoto) { Text("Камера") }
            OutlinedButton(onClick = { pickers.addDemo(setOf(MediaType.PHOTO)) }) { Text("Демо-фото") }
        }
        Messages(s)
        val saved = photos.sumOf { it.originalBytes - it.sizeBytes }
        if (photos.isNotEmpty()) Text("Фото: ${photos.size} · займають ${formatBytes(photos.sumOf { it.sizeBytes })} · заощаджено ${formatBytes(saved)}",
            style = MaterialTheme.typography.labelMedium, modifier = Modifier.padding(vertical = 4.dp))
        ViewerCard(s, vm, pickers)
        Gallery(photos, s, 2, { vm.open(it) }) { item ->
            Text(item.title, style = MaterialTheme.typography.labelMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text("${item.width}×${item.height} · ${formatBytes(item.sizeBytes)} (було ${item.originalWidth}×${item.originalHeight})", style = MaterialTheme.typography.labelSmall, fontSize = 10.sp)
        }
    }
}

// ---------------------------------------------------------------------------
// Середній рівень: фото + документи, перегляд, фільтр і сортування
// ---------------------------------------------------------------------------

@Composable
fun MediumMediaScreen(vm: MediaViewModel, pickers: Pickers) {
    val s by vm.state.collectAsStateWithLifecycle()
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp)) {
        Header("Фото і документи", "PDF рендериться системним PdfRenderer, DOCX — попередній перегляд тексту; фільтр за типом і сортування")
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(onClick = pickers.pickDocuments) { Text("Додати файли") }
            OutlinedButton(onClick = pickers.pickPhotos) { Text("Фото") }
            OutlinedButton(onClick = { pickers.addDemo(MediaType.entries.toSet()) }) { Text("Демо") }
        }
        Messages(s)
        TypeFilter(s, vm)
        SortRow(s, vm, listOf(MediaSort.DATE, MediaSort.TYPE, MediaSort.NAME))
        ViewerCard(s, vm, pickers)
        s.visible.forEach { ListRow(it, s, { vm.open(it) }) }
    }
}

// ---------------------------------------------------------------------------
// Просунутий рівень: медіатека обраного об'єкта, перейменування, кеш
// ---------------------------------------------------------------------------

@Composable
fun AdvancedMediaScreen(vm: MediaViewModel, pickers: Pickers) {
    val s by vm.state.collectAsStateWithLifecycle()
    var grid by remember { mutableStateOf(false) }
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp)) {
        Header("Медіатека об'єкта", "Файли зберігаються окремо для кожного об'єкта; назви можна редагувати, мініатюри кешуються в пам'яті та на диску")
        ObjectChips(s, vm)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            Button(onClick = pickers.pickDocuments) { Text("Завантажити") }
            OutlinedButton(onClick = pickers.takePhoto) { Text("Камера") }
            TextButton(onClick = { grid = !grid }) { Text(if (grid) "Список" else "Галерея") }
        }
        Messages(s)
        SortRow(s, vm, listOf(MediaSort.TYPE, MediaSort.DATE, MediaSort.SIZE))
        s.renaming?.let { (id, text) ->
            Card(Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
                Column(Modifier.padding(10.dp)) {
                    Text("Нова назва файлу", style = MaterialTheme.typography.labelLarge)
                    OutlinedTextField(text, vm::editRename, Modifier.fillMaxWidth(), singleLine = true,
                        supportingText = { Text("Файл: ${ua.kpi.practical_23.media.MediaRepository.sanitize(text)}_$id.…") })
                    Row { TextButton(onClick = vm::confirmRename) { Text("Зберегти") }; TextButton(onClick = vm::cancelRename) { Text("Скасувати") } }
                }
            }
        }
        ViewerCard(s, vm, pickers)
        if (grid) Gallery(s.visible, s, 3, { vm.open(it) }) { Text(it.title, style = MaterialTheme.typography.labelSmall, maxLines = 1, overflow = TextOverflow.Ellipsis) }
        else s.visible.forEach { item ->
            ListRow(item, s, { vm.open(item) }) {
                TextButton(onClick = { vm.startRename(item) }) { Text("Назва") }
                TextButton(onClick = { vm.delete(item) }) { Text("✕", color = LevelAlarm) }
            }
        }
        if (s.visible.isEmpty()) Text("Для цього об'єкта ще немає файлів", style = MaterialTheme.typography.bodySmall)
        val c = s.cache
        Text("Кеш мініатюр: у пам'яті ${c.memoryKb} КБ, на диску ${c.diskFiles} файлів · влучань: пам'ять ${c.memoryHits}, диск ${c.diskHits} · створено ${c.generated}",
            style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(top = 8.dp))
    }
}

// ---------------------------------------------------------------------------
// Домашнє завдання: фото й документи конкретного об'єкта з перевіркою типу
// ---------------------------------------------------------------------------

@Composable
fun HomeworkMediaScreen(vm: MediaViewModel, pickers: Pickers) {
    val s by vm.state.collectAsStateWithLifecycle()
    val obj = ENERGY_OBJECTS.firstOrNull { it.id == s.objectId } ?: ENERGY_OBJECTS.first()
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp)) {
        Header("Документація: ${obj.name}", "Зображення й документи з пам'яті пристрою копіюються у внутрішнє сховище; тип перевіряється за вмістом файлу")
        ObjectChips(s, vm)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(onClick = pickers.pickDocuments) { Text("Обрати файли") }
            OutlinedButton(onClick = { pickers.addDemo(MediaType.entries.toSet()) }) { Text("Демо-файли") }
        }
        Messages(s)
        val mine = s.visible
        val photos = mine.filter { it.type == MediaType.PHOTO }
        val docs = mine.filter { it.type != MediaType.PHOTO }
        ViewerCard(s, vm, pickers)
        Text("Фото (${photos.size})", style = MaterialTheme.typography.titleMedium, modifier = Modifier.padding(top = 6.dp))
        Gallery(photos, s, 3, { vm.open(it) }) { Text(it.title, style = MaterialTheme.typography.labelSmall, maxLines = 1, overflow = TextOverflow.Ellipsis) }
        Text("Документи (${docs.size})", style = MaterialTheme.typography.titleMedium, modifier = Modifier.padding(top = 6.dp))
        docs.forEach { ListRow(it, s, { vm.open(it) }) }
        if (mine.isEmpty()) Text("Файлів ще немає — додайте фото, PDF або DOCX", style = MaterialTheme.typography.bodySmall)
    }
}
