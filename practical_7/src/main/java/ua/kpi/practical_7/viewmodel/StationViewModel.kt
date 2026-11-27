package ua.kpi.practical_7.viewmodel

import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import ua.kpi.practical_7.domain.WindCalculations

/** Модель турбіни для UI. */
data class TurbineUi(val id: Int, val name: String, val running: Boolean)

/** Зведені показники станції (похідні від списку турбін і швидкості вітру). */
data class StationSummary(val running: Int, val total: Int, val powerMw: Double, val status: String)

/**
 * ViewModel домашнього завдання: моніторинг ВЕС.
 * Стан: швидкість вітру та список турбін (StateFlow), зведення (StateFlow),
 * журнал останньої події (LiveData). Будь-яка дія користувача оновлює
 * стан, а Compose автоматично перемальовує залежні елементи.
 */
class StationViewModel : ViewModel() {
    private val _windSpeed = MutableStateFlow(10f)
    val windSpeed: StateFlow<Float> = _windSpeed.asStateFlow()

    private val _turbines = MutableStateFlow(
        (1..6).map { TurbineUi(it, "Турбіна №$it", running = it != 4) }
    )
    val turbines: StateFlow<List<TurbineUi>> = _turbines.asStateFlow()

    private val _summary = MutableStateFlow(summarize(_windSpeed.value, _turbines.value))
    val summary: StateFlow<StationSummary> = _summary.asStateFlow()

    private val _lastEvent = MutableLiveData("Турбіна №4 на плановому обслуговуванні")
    val lastEvent: LiveData<String> = _lastEvent

    fun onWindChange(speed: Float) {
        _windSpeed.value = speed
        update()
    }

    fun toggleTurbine(id: Int) {
        _turbines.value = _turbines.value.map { if (it.id == id) it.copy(running = !it.running) else it }
        val t = _turbines.value.first { it.id == id }
        _lastEvent.value = "${t.name}: ${if (t.running) "запущено" else "зупинено"}"
        update()
    }

    private fun update() { _summary.value = summarize(_windSpeed.value, _turbines.value) }

    /** Бізнес-логіка зведення: потужність = P(v) × кількість працюючих турбін. */
    private fun summarize(speed: Float, list: List<TurbineUi>): StationSummary {
        val running = list.count { it.running }
        val powerMw = WindCalculations.turbinePowerKw(speed.toDouble()) * running / 1000
        return StationSummary(running, list.size, powerMw, WindCalculations.status(speed.toDouble()))
    }
}
