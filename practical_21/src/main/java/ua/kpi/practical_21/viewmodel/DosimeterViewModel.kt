package ua.kpi.practical_21.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import ua.kpi.npp.data.DoseReading
import ua.kpi.npp.data.MonitoringPost
import ua.kpi.npp.data.NppCatalog
import ua.kpi.npp.data.NppData
import ua.kpi.npp.data.RadiationAnalyzer

/** Джерело показів постів радіаційного контролю: кожен елемент потоку — зріз усіх постів. */
fun interface DoseFeed {
    fun stream(): Flow<List<DoseReading>>
}

/**
 * Імітація мережі ПРК: «відтворює» погодинний архів NppData пришвидшено
 * (одна година = [periodMs] мс). На 30-й годині на посту сховища ВЯП відбувається
 * короткочасне підвищення фону — так видно анімацію переходу між рівнями.
 */
class SimulatedDoseFeed(private val periodMs: Long = 1500) : DoseFeed {
    override fun stream(): Flow<List<DoseReading>> = flow {
        val all = NppData.readings(72).groupBy { it.timeMillis }.values.toList()
        var i = 24
        while (true) {
            emit(all[i % all.size]); i++
            delay(periodMs)
        }
    }
}

/** Живі дані одного поста: поточне, попереднє значення й історія. */
data class PostLive(val post: MonitoringPost, val current: Double, val previous: Double, val history: List<Double>) {
    val trend get() = RadiationAnalyzer.trend(history.takeLast(9))
}

data class DosimeterState(
    val posts: List<PostLive> = emptyList(),
    val selectedId: String = "S1",
    val expandedId: String? = null,
    val running: Boolean = false
) {
    val selected: PostLive? get() = posts.firstOrNull { it.post.id == selectedId } ?: posts.firstOrNull()
}

/**
 * ViewModel дозиметричного дашборду (домашнє завдання). Нові зрізи з [DoseFeed]
 * перетворюються на незмінний стан і публікуються через StateFlow; UI анімує перехід
 * від [PostLive.previous] до [PostLive.current].
 */
class DosimeterViewModel(private val feed: DoseFeed, initial: DosimeterState = DosimeterState()) : ViewModel() {
    private val _state = MutableStateFlow(initial)
    val state: StateFlow<DosimeterState> = _state.asStateFlow()
    private var job: Job? = null

    fun start() {
        if (job != null) return
        _state.update { it.copy(running = true) }
        job = viewModelScope.launch { feed.stream().collect { apply(it) } }
    }

    fun stop() { job?.cancel(); job = null; _state.update { it.copy(running = false) } }

    /** Додає зріз показів до стану (публічна — для тестів і заповнення історії). */
    fun apply(slice: List<DoseReading>) = _state.update { s ->
        val byId = s.posts.associateBy { it.post.id }
        val posts = slice.mapNotNull { r ->
            val post = NppCatalog.post(r.postId) ?: return@mapNotNull null
            val old = byId[r.postId]
            PostLive(post, r.doseRate, old?.current ?: r.doseRate, ((old?.history ?: emptyList()) + r.doseRate).takeLast(30))
        }
        s.copy(posts = posts)
    }

    fun select(id: String) = _state.update { it.copy(selectedId = id) }
    /** Натискання на картку поста: розгорнути/згорнути деталі. */
    fun toggleExpanded(id: String) = _state.update { it.copy(expandedId = if (it.expandedId == id) null else id) }
    override fun onCleared() = stop()

    companion object {
        /** Стан із заповненою історією — для знімків екранів і тестів. */
        fun preset(hours: Int, selectedId: String = "S1", expandedId: String? = null): DosimeterState {
            val vm = DosimeterViewModel({ flow { } })
            NppData.readings(hours).groupBy { it.timeMillis }.values.forEach { vm.apply(it) }
            return vm.state.value.copy(selectedId = selectedId, expandedId = expandedId)
        }
    }
}
