package ua.kpi.practical_19.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import ua.kpi.practical_19.data.EnergyGenerator
import ua.kpi.practical_19.data.HourPoint
import ua.kpi.practical_19.data.Interval

/** Стан екрана графіків. */
data class ChartState(
    val points: List<HourPoint> = EnergyGenerator.range(0, 720), // 30 днів погодинно
    val interval: Interval = Interval.DAY,
    val selected: Int? = null,
    val zoom: Float = 1f,
    val offset: Float = 1f,       // 1 — показувати найсвіжіші дані
    val live: Boolean = false
) {
    /** Точки обраного інтервалу (останні N годин). */
    val window: List<HourPoint> get() = points.takeLast(interval.hours)
}

/**
 * ViewModel графіків: дані в StateFlow; у «живому» режимі кожні 2 с додається нова
 * година (імітація надходження показів лічильників) — графіки оновлюються автоматично.
 */
class EnergyViewModel(initial: ChartState = ChartState()) : ViewModel() {
    private val _state = MutableStateFlow(initial)
    val state: StateFlow<ChartState> = _state.asStateFlow()
    private var liveJob: Job? = null

    fun select(i: Int?) = _state.update { it.copy(selected = if (it.selected == i) null else i) }
    fun setInterval(i: Interval) = _state.update { it.copy(interval = i, selected = null, zoom = 1f, offset = 1f) }
    fun setZoom(z: Float, o: Float) = _state.update { it.copy(zoom = z.coerceIn(1f, 8f), offset = o.coerceIn(0f, 1f)) }
    fun zoomIn() = _state.update { it.copy(zoom = (it.zoom * 1.5f).coerceAtMost(8f)) }
    fun zoomOut() = _state.update { it.copy(zoom = (it.zoom / 1.5f).coerceAtLeast(1f)) }

    fun setLive(on: Boolean) {
        liveJob?.cancel()
        _state.update { it.copy(live = on) }
        if (!on) return
        liveJob = viewModelScope.launch {
            while (true) {
                delay(2000)
                _state.update { s -> s.copy(points = (s.points + EnergyGenerator.point(s.points.last().hour + 1)).takeLast(720)) }
            }
        }
    }
}
