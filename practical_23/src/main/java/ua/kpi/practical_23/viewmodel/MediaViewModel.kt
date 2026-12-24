package ua.kpi.practical_23.viewmodel

import android.graphics.Bitmap
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import ua.kpi.practical_23.media.DocxPreview
import ua.kpi.practical_23.media.MediaItem
import ua.kpi.practical_23.media.MediaRepository
import ua.kpi.practical_23.media.MediaSort
import ua.kpi.practical_23.media.MediaType
import ua.kpi.practical_23.media.PdfPreview
import ua.kpi.practical_23.media.ThumbnailCache
import java.io.InputStream

/** Що зараз відкрито в області перегляду. */
data class Viewer(val item: MediaItem, val page: Int = 0, val pages: Int = 1, val image: Bitmap? = null, val text: String? = null)

data class MediaState(
    val items: List<MediaItem> = emptyList(),
    val thumbs: Map<String, Bitmap> = emptyMap(),
    val objectId: String? = null,
    val typeFilter: MediaType? = null,
    val sort: MediaSort = MediaSort.DATE,
    val descending: Boolean = true,
    val viewer: Viewer? = null,
    val renaming: Pair<String, String>? = null,
    val messages: List<String> = emptyList(),
    val cache: ThumbnailCache.Stats = ThumbnailCache.Stats(),
    val busy: Boolean = false
) {
    /** Видимі елементи: фільтр за об'єктом і типом + сортування. */
    val visible: List<MediaItem> get() {
        val f = items.filter { (objectId == null || it.objectId == objectId) && (typeFilter == null || it.type == typeFilter) }
        val cmp: Comparator<MediaItem> = when (sort) {
            MediaSort.DATE -> compareBy { it.addedAt }
            MediaSort.NAME -> compareBy { it.title.lowercase() }
            MediaSort.TYPE -> compareBy<MediaItem> { it.type.ordinal }.thenBy { it.addedAt }
            MediaSort.SIZE -> compareBy { it.sizeBytes }
        }
        return f.sortedWith(if (descending) cmp.reversed() else cmp)
    }
}

/** Опис файлу для імпорту (з Uri або з assets). */
class Incoming(val name: String, val mime: String?, val open: () -> InputStream?)

/**
 * ViewModel медіатеки: імпорт, перевірка типу, мініатюри, перегляд, перейменування.
 * Важкі операції (копіювання, декодування, рендер PDF) — у Dispatchers.IO, стан — StateFlow.
 */
class MediaViewModel(
    private val repo: MediaRepository,
    private val thumbs: ThumbnailCache,
    initialObject: String? = null,
    private val io: CoroutineDispatcher = Dispatchers.IO,
    autoLoad: Boolean = true
) : ViewModel() {
    private val _state = MutableStateFlow(MediaState(objectId = initialObject))
    val state: StateFlow<MediaState> = _state.asStateFlow()

    init { if (autoLoad) refresh() }

    /** Синхронне оновлення (для знімків екранів): індекс + мініатюри. */
    fun refreshNow() {
        val items = repo.items()
        val map = items.mapNotNull { i -> thumbs.get(i)?.let { i.id to it } }.toMap()
        _state.update { it.copy(items = items, thumbs = map, cache = thumbs.stats()) }
    }

    fun refresh() = viewModelScope.launch {
        val items = withContext(io) { repo.items() }
        _state.update { it.copy(items = items) }
        val map = withContext(io) { items.mapNotNull { i -> thumbs.get(i)?.let { i.id to it } }.toMap() }
        _state.update { it.copy(thumbs = map, cache = thumbs.stats()) }
    }

    /** Імпорт кількох файлів; відхилені файли потрапляють у повідомлення з причиною. */
    fun import(files: List<Incoming>, objectId: String = _state.value.objectId ?: "PRK") = viewModelScope.launch {
        _state.update { it.copy(busy = true) }
        val msgs = withContext(io) { files.map { f -> repo.import(objectId, f.name, f.mime, f.open) } }.map {
            when (it) {
                is MediaRepository.ImportResult.Ok -> "Додано: ${it.item.title} (${it.item.type.title})"
                is MediaRepository.ImportResult.Rejected -> "Відхилено: ${it.reason}"
            }
        }
        _state.update { it.copy(busy = false, messages = msgs.takeLast(4)) }
        refresh()
    }

    /** Те саме, але синхронно (для підготовки знімків екранів). */
    fun importNow(files: List<Incoming>, objectId: String) {
        val msgs = files.map { f -> repo.import(objectId, f.name, f.mime, f.open) }.map {
            if (it is MediaRepository.ImportResult.Rejected) "Відхилено: ${it.reason}" else "Додано: ${(it as MediaRepository.ImportResult.Ok).item.title}"
        }
        _state.update { it.copy(messages = msgs.takeLast(4)) }
        refreshNow()
    }

    fun importCamera(bitmap: Bitmap) = viewModelScope.launch {
        val obj = _state.value.objectId ?: "PRK"
        val r = withContext(io) { repo.importBitmap(obj, bitmap, "Знімок камери") }
        _state.update { it.copy(messages = listOf(if (r is MediaRepository.ImportResult.Ok) "Додано знімок з камери" else "Не вдалося зберегти знімок")) }
        refresh()
    }

    fun selectObject(id: String?) = _state.update { it.copy(objectId = id, viewer = null) }
    fun setFilter(t: MediaType?) = _state.update { it.copy(typeFilter = t) }
    fun setSort(s: MediaSort) = _state.update { if (it.sort == s) it.copy(descending = !it.descending) else it.copy(sort = s, descending = s == MediaSort.DATE || s == MediaSort.SIZE) }

    /** Відкрити файл у вбудованому переглядачі. */
    fun open(item: MediaItem, page: Int = 0) = viewModelScope.launch { _state.update { it.copy(viewer = withContext(io) { buildViewer(item, page) }) } }
    fun openNow(item: MediaItem, page: Int = 0) = _state.update { it.copy(viewer = buildViewer(item, page)) }

    private fun buildViewer(item: MediaItem, page: Int): Viewer {
        val f = repo.file(item)
        return when (item.type) {
            MediaType.PHOTO -> Viewer(item, image = ThumbnailCache.decodeSampled(f, 1080))
            MediaType.PDF -> {
                val pages = PdfPreview.pageCount(f).coerceAtLeast(1)
                Viewer(item, page, pages, image = PdfPreview.render(f, page, 1080) ?: thumbs.get(item))
            }
            MediaType.DOCX -> Viewer(item, text = DocxPreview.text(f))
        }
    }

    fun closeViewer() = _state.update { it.copy(viewer = null) }
    fun startRename(item: MediaItem) = _state.update { it.copy(renaming = item.id to item.title) }
    fun editRename(text: String) = _state.update { s -> s.copy(renaming = s.renaming?.copy(second = text)) }
    fun cancelRename() = _state.update { it.copy(renaming = null) }

    fun confirmRename() {
        val (id, title) = _state.value.renaming ?: return
        viewModelScope.launch {
            val ok = withContext(io) { repo.rename(id, title) } != null
            _state.update { it.copy(renaming = null, messages = listOf(if (ok) "Перейменовано на «${title.trim()}»" else "Назва не може бути порожньою")) }
            refresh()
        }
    }

    fun delete(item: MediaItem) = viewModelScope.launch {
        withContext(io) { repo.delete(item.id); thumbs.evict(item.id) }
        _state.update { it.copy(viewer = null) }
        refresh()
    }
}
