package ua.kpi.rgr.ui

import android.graphics.Bitmap
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import java.io.File
import java.io.InputStream
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import ua.kpi.rgr.data.remote.ServerMode
import ua.kpi.rgr.data.repo.AttachmentRepository
import ua.kpi.rgr.data.repo.SyncStatus
import ua.kpi.rgr.di.AppContainer
import ua.kpi.rgr.domain.Alarm
import ua.kpi.rgr.domain.Attachment
import ua.kpi.rgr.domain.CsvCodec
import ua.kpi.rgr.domain.DoseReading
import ua.kpi.rgr.domain.Forecaster
import ua.kpi.rgr.domain.GeoMath
import ua.kpi.rgr.domain.GeoPos
import ua.kpi.rgr.domain.Meteo
import ua.kpi.rgr.domain.Post
import ua.kpi.rgr.domain.PostType
import ua.kpi.rgr.domain.RadiationAnalyzer
import ua.kpi.rgr.domain.RadiationLevel
import ua.kpi.rgr.domain.Station
import ua.kpi.rgr.domain.Time
import ua.kpi.rgr.domain.Weather
import ua.kpi.rgr.monitor.Settings
import ua.kpi.rgr.report.BitmapSink
import ua.kpi.rgr.report.ShiftData
import ua.kpi.rgr.report.ShiftReport

private fun <T> Flow<T>.state(vm: ViewModel, initial: T): StateFlow<T> = stateIn(vm.viewModelScope, SharingStarted.WhileSubscribed(5_000), initial)

/** Пост разом з останнім виміром. */
data class PostLive(val post: Post, val latest: DoseReading?) {
    val level get() = latest?.level ?: RadiationLevel.NORMAL
}

fun join(posts: List<Post>, latest: List<DoseReading>) = posts.map { p -> PostLive(p, latest.firstOrNull { it.postId == p.id }) }

/** Стан погоди для UI: дані або повідомлення про помилку. */
data class WeatherState(val weather: Weather? = null, val error: String? = null, val loading: Boolean = false)

// ---------------------------------------------------------------------------
// Завдання 2. Огляд (моніторинг у реальному часі)
// ---------------------------------------------------------------------------

data class DashboardState(
    val posts: List<PostLive> = emptyList(),
    val unacknowledged: Int = 0,
    val status: SyncStatus = SyncStatus(),
    val weather: WeatherState = WeatherState()
) {
    val worst: PostLive? get() = posts.filter { it.latest != null }.maxByOrNull { it.latest!!.doseRate }
}

class DashboardViewModel(private val c: AppContainer) : ViewModel() {
    private val weather = MutableStateFlow(WeatherState())
    val state: StateFlow<DashboardState> = combine(c.monitoring.posts, c.monitoring.latest, c.monitoring.unacknowledged, c.monitoring.status, weather) { p, l, u, s, w ->
        DashboardState(join(p, l), u, s, w)
    }.state(this, DashboardState())

    init { loadWeather(false) }

    fun refresh() { viewModelScope.launch { c.monitoring.sync() }; loadWeather(true) }

    fun loadWeather(force: Boolean) = viewModelScope.launch {
        weather.update { it.copy(loading = true) }
        val r = c.weather.current(force)
        weather.value = r.fold({ WeatherState(it) }, { WeatherState(weather.value.weather, "Погода недоступна: ${it.message ?: it.javaClass.simpleName}") })
    }
}

// ---------------------------------------------------------------------------
// Завдання 1. Реєстр постів, деталі, ручний вимір
// ---------------------------------------------------------------------------

enum class PostSort(val title: String) { ID("За номером"), DOSE("За дозою"), DISTANCE("За відстанню") }

data class PostsFilter(val query: String = "", val type: PostType? = null, val sort: PostSort = PostSort.ID)

class PostsViewModel(c: AppContainer) : ViewModel() {
    private val _filter = MutableStateFlow(PostsFilter())
    val filter: StateFlow<PostsFilter> = _filter.asStateFlow()
    val items: StateFlow<List<PostLive>> = combine(c.monitoring.posts, c.monitoring.latest, _filter) { p, l, f -> apply(join(p, l), f) }.state(this, emptyList())

    fun setQuery(q: String) = _filter.update { it.copy(query = q) }
    fun setType(t: PostType?) = _filter.update { it.copy(type = t) }
    fun setSort(s: PostSort) = _filter.update { it.copy(sort = s) }

    companion object {
        /** Фільтрація і сортування (чиста функція — покрита unit-тестами). */
        fun apply(list: List<PostLive>, f: PostsFilter): List<PostLive> {
            val q = f.query.trim().lowercase()
            val filtered = list.filter { (f.type == null || it.post.type == f.type) && (q.isEmpty() || it.post.name.lowercase().contains(q) || it.post.id.lowercase() == q) }
            return when (f.sort) {
                PostSort.ID -> filtered.sortedBy { it.post.id }
                PostSort.DOSE -> filtered.sortedByDescending { it.latest?.doseRate ?: -1.0 }
                PostSort.DISTANCE -> filtered.sortedBy { it.post.distanceKm }
            }
        }
    }
}

data class PostDetailsState(
    val post: Post? = null,
    val history: List<DoseReading> = emptyList(),
    val forecast: Forecaster.Result? = null,
    val attachments: List<Attachment> = emptyList()
) {
    val latest get() = history.lastOrNull()
    val stats get() = RadiationAnalyzer.stats(history.map { it.doseRate })
    val trend get() = RadiationAnalyzer.trend(history.takeLast(12).map { it.doseRate })
    val dose24h get() = RadiationAnalyzer.accumulatedDose(history.filter { it.source == ua.kpi.rgr.domain.ReadingSource.AUTO })
}

class PostDetailsViewModel(c: AppContainer, postId: String) : ViewModel() {
    val state: StateFlow<PostDetailsState> = combine(c.monitoring.posts, c.monitoring.history(postId, 24), c.attachments.forPost(postId)) { posts, h, a ->
        PostDetailsState(posts.firstOrNull { it.id == postId } ?: Station.post(postId), h, Forecaster.holt(h.filter { it.source == ua.kpi.rgr.domain.ReadingSource.AUTO }.map { it.doseRate }, 6), a)
    }.state(this, PostDetailsState(Station.post(postId)))
}

data class ReadingForm(val postId: String, val dose: String = "", val note: String = "", val error: String? = null, val saving: Boolean = false, val saved: Boolean? = null)

class AddReadingViewModel(private val c: AppContainer, postId: String?) : ViewModel() {
    private val _form = MutableStateFlow(ReadingForm(postId ?: "P1"))
    val form: StateFlow<ReadingForm> = _form.asStateFlow()

    fun edit(change: (ReadingForm) -> ReadingForm) = _form.update { change(it).copy(error = null) }

    /** Перевірка і збереження; [onDone] викликається після запису в базу. */
    fun submit(onDone: () -> Unit) {
        val f = _form.value
        when (val v = RadiationAnalyzer.validateDose(f.dose)) {
            is RadiationAnalyzer.Validation.Error -> _form.update { it.copy(error = v.message) }
            is RadiationAnalyzer.Validation.Ok -> {
                _form.update { it.copy(saving = true) }
                viewModelScope.launch {
                    val uploaded = c.monitoring.addManual(f.postId, v.value, f.note.trim())
                    _form.update { it.copy(saving = false, saved = uploaded, dose = "", note = "") }
                    onDone()
                }
            }
        }
    }
}

// ---------------------------------------------------------------------------
// Завдання 2. Тривоги
// ---------------------------------------------------------------------------

class AlarmsViewModel(private val c: AppContainer) : ViewModel() {
    val alarms: StateFlow<List<Alarm>> = c.monitoring.alarms.state(this, emptyList())
    fun acknowledge(id: Long) = viewModelScope.launch { c.monitoring.acknowledge(id) }
    fun acknowledgeAll() = viewModelScope.launch { c.monitoring.acknowledgeAll() }
}

// ---------------------------------------------------------------------------
// Завдання 3. Мапа і геолокація
// ---------------------------------------------------------------------------

data class MapState(
    val posts: List<PostLive> = emptyList(),
    val selected: String? = null,
    val user: GeoPos? = null,
    val weather: Weather? = null
) {
    val nearest: GeoMath.Nearest? get() = user?.let { GeoMath.nearest(it, posts.map { p -> p.post }) }
    /** Оцінка потужності дози в точці користувача (IDW за останніми вимірами постів). */
    val estimate: Double? get() = user?.let { u -> GeoMath.idw(u, posts.mapNotNull { p -> p.latest?.let { p.post.pos to it.doseRate } }) }
    val distanceToStation: Double? get() = user?.let { GeoMath.distanceKm(it, Station.CENTER) }
    val downwind: List<Post> get() = weather?.let { Meteo.downwindPosts(it, posts.map { p -> p.post }) } ?: emptyList()
}

class MapViewModel(c: AppContainer) : ViewModel() {
    private val selected = MutableStateFlow<String?>(null)
    private val weather = MutableStateFlow<Weather?>(null)
    val state: StateFlow<MapState> = combine(c.monitoring.posts, c.monitoring.latest, selected, c.location.updates(), weather) { p, l, s, u, w ->
        MapState(join(p, l), s, u, w)
    }.state(this, MapState())

    init { viewModelScope.launch { weather.value = c.weather.current(false).getOrNull() } }
    fun select(id: String?) { selected.value = if (selected.value == id) null else id }
}

// ---------------------------------------------------------------------------
// Завдання 4. Аналітика і прогноз
// ---------------------------------------------------------------------------

enum class Period(val title: String, val hours: Int) { DAY("24 год", 24), WEEK("7 діб", 168), MONTH("30 діб", 720) }

data class PostStats(val post: Post, val stats: RadiationAnalyzer.Stats, val trend: RadiationAnalyzer.Trend, val dose: Double)

data class AnalyticsState(
    val period: Period = Period.DAY,
    val postId: String = "S1",
    val series: List<DoseReading> = emptyList(),
    val table: List<PostStats> = emptyList(),
    val forecast: Forecaster.Result? = null,
    val weather: WeatherState = WeatherState()
)

@OptIn(ExperimentalCoroutinesApi::class)
class AnalyticsViewModel(private val c: AppContainer) : ViewModel() {
    private val period = MutableStateFlow(Period.DAY)
    private val postId = MutableStateFlow("S1")
    private val weather = MutableStateFlow(WeatherState())
    private val readings = period.flatMapLatest { c.monitoring.since(it.hours) }

    val state: StateFlow<AnalyticsState> = combine(period, postId, readings, c.monitoring.posts, weather) { per, id, all, posts, w ->
        val series = all.filter { it.postId == id && it.source == ua.kpi.rgr.domain.ReadingSource.AUTO }
        AnalyticsState(per, id, series, table(all, posts), Forecaster.holt(series.takeLast(48).map { it.doseRate }, 6), w)
    }.state(this, AnalyticsState())

    init { viewModelScope.launch { weather.value = c.weather.current(false).fold({ WeatherState(it) }, { WeatherState(error = "Погода недоступна") }) } }

    fun setPeriod(p: Period) { period.value = p }
    fun setPost(id: String) { postId.value = id }

    companion object {
        fun table(all: List<DoseReading>, posts: List<Post>): List<PostStats> = all.filter { it.source == ua.kpi.rgr.domain.ReadingSource.AUTO }.groupBy { it.postId }.mapNotNull { (id, l) ->
            val p = posts.firstOrNull { it.id == id } ?: return@mapNotNull null
            val v = l.sortedBy { it.timeMillis }
            PostStats(p, RadiationAnalyzer.stats(v.map { it.doseRate })!!, RadiationAnalyzer.trend(v.map { it.doseRate }), RadiationAnalyzer.accumulatedDose(v))
        }.sortedBy { it.post.id }
    }
}

// ---------------------------------------------------------------------------
// Завдання 5. Документування: вкладення, PDF-звіт, експорт
// ---------------------------------------------------------------------------

data class DocumentsState(
    val postId: String = "S1",
    val attachments: List<Attachment> = emptyList(),
    val reports: List<File> = emptyList(),
    val exports: List<File> = emptyList(),
    val preview: Bitmap? = null,
    val pages: Int = 0,
    val busy: Boolean = false,
    val message: String? = null
)

/** Вхідний файл для імпорту (з Photo Picker / SAF у застосунку або з файлу в тестах). */
class Incoming(val name: String, val open: () -> InputStream?)

@OptIn(ExperimentalCoroutinesApi::class)
class DocumentsViewModel(private val c: AppContainer) : ViewModel() {
    private val postId = MutableStateFlow("S1")
    private val extra = MutableStateFlow(DocumentsState())
    val state: StateFlow<DocumentsState> = combine(postId, postId.flatMapLatest { c.attachments.forPost(it) }, extra) { id, a, e ->
        e.copy(postId = id, attachments = a)
    }.state(this, DocumentsState())

    init { listFiles() }

    private fun listFiles() = extra.update {
        it.copy(reports = c.reportsDir.listFiles { f -> f.extension == "pdf" }?.sortedByDescending { f -> f.lastModified() }.orEmpty(),
            exports = c.exportDir.listFiles()?.sortedByDescending { f -> f.lastModified() }.orEmpty())
    }

    fun selectPost(id: String) { postId.value = id }

    fun import(files: List<Incoming>) = viewModelScope.launch {
        val msgs = files.map { f ->
            when (val r = c.attachments.import(postId.value, f.name, f.open)) {
                is AttachmentRepository.ImportResult.Ok -> "Додано: ${r.attachment.title}"
                is AttachmentRepository.ImportResult.Rejected -> "Відхилено: ${r.reason}"
            }
        }
        extra.update { it.copy(message = msgs.joinToString("\n")) }
    }

    fun delete(a: Attachment) = viewModelScope.launch { c.attachments.delete(a) }

    /** Дані зміни: останні 12 годин вимірів, тривоги цієї зміни і погода. */
    suspend fun shiftData(): ShiftData {
        val now = c.clock.now()
        val readings = c.monitoring.readingsSince(12).filter { it.source == ua.kpi.rgr.domain.ReadingSource.AUTO }
        val alarms = c.monitoring.alarms.first().filter { it.timeMillis > now - 12 * Time.HOUR }
        return ShiftData(now - 12 * Time.HOUR, now, c.settings.settings.value.author, c.monitoring.posts.first(), readings, alarms, c.weather.current(false).getOrNull())
    }

    /** Генерація PDF (у фоновому потоці) і попередній перегляд першої сторінки. */
    fun generateReport() = viewModelScope.launch {
        extra.update { it.copy(busy = true, message = null) }
        val d = shiftData()
        val result = withContext(Dispatchers.Default) {
            runCatching {
                val sink = BitmapSink(1f); val pages = ShiftReport.render(d, sink)
                val file = File(c.reportsDir, "shift_${java.text.SimpleDateFormat("yyyyMMdd_HHmm", java.util.Locale.US).format(java.util.Date(d.to))}.pdf")
                runCatching { ShiftReport.writePdf(d, file) }
                sink.pages.first() to pages
            }
        }
        result.onSuccess { (bmp, pages) -> extra.update { it.copy(preview = bmp, pages = pages, busy = false, message = "Звіт сформовано: $pages стор.") } }
            .onFailure { e -> extra.update { it.copy(busy = false, message = "Помилка формування звіту: ${e.message}") } }
        listFiles()
    }

    /** Експорт журналу за 7 діб у CSV. */
    fun exportCsv() = viewModelScope.launch {
        val list = c.monitoring.readingsSince(168)
        val f = withContext(Dispatchers.IO) {
            c.exportDir.mkdirs()
            File(c.exportDir, "readings_7d.csv").apply { writeText(CsvCodec.encode(list)) }
        }
        extra.update { it.copy(message = "Експортовано ${list.size} вимірів у ${f.name} (${f.length() / 1024} КБ)") }
        listFiles()
    }

    /** Імпорт вимірів з CSV (наприклад, із журналу переносного дозиметра). */
    fun importCsv(text: String) = viewModelScope.launch {
        val p = CsvCodec.decode(text)
        val n = c.monitoring.importReadings(p.readings)
        extra.update { it.copy(message = "Імпортовано $n вимірів" + if (p.errors.isNotEmpty()) "; помилок: ${p.errors.size} (${p.errors.first()})" else "") }
    }
}

// ---------------------------------------------------------------------------
// Налаштування
// ---------------------------------------------------------------------------

class SettingsViewModel(private val c: AppContainer) : ViewModel() {
    val settings: StateFlow<Settings> = c.settings.settings
    private val _mode = MutableStateFlow(c.server.mode)
    val serverMode: StateFlow<ServerMode> = _mode.asStateFlow()
    val status = c.monitoring.status

    fun update(change: (Settings) -> Settings) = c.settings.update(change)
    fun setServerMode(m: ServerMode) { c.server.mode = m; _mode.value = m }
    fun syncNow() = viewModelScope.launch { c.monitoring.sync() }
}
