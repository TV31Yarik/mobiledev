package ua.kpi.practical_20.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlin.math.abs
import kotlin.math.atan2
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import ua.kpi.practical_20.components.MeterStyle
import ua.kpi.sensors.SensorKind
import ua.kpi.sensors.SensorSource
import ua.kpi.sensors.SensorValidator
import ua.kpi.sensors.appendLimited

/** Налаштування вигляду компонентів (обирає користувач). */
data class ComponentSettings(
    val colorIndex: Int = 0,
    val scale: Float = 1f,
    val sizeDp: Int = 220,
    val style: MeterStyle = MeterStyle.ARC,
    val alarm: Float = 2f
)

/** Згладжені значення сенсорів. */
data class SensorValues(
    val accel: List<Float> = listOf(0f, 0f, 9.81f),
    val gyro: List<Float> = listOf(0f, 0f, 0f),
    val mag: List<Float> = listOf(0f, 30f, -40f),
    val vibrationHistory: List<Float> = emptyList(),
    val running: Boolean = false
) {
    /** Модуль прискорення. */
    val accelMagnitude: Float get() = kotlin.math.sqrt(accel.fold(0f) { s, v -> s + v * v })
    /** Вібрація: відхилення від сили тяжіння. */
    val vibration: Float get() = abs(accelMagnitude - 9.81f)
    /** Нахил відносно горизонту, градуси (0 — телефон лежить рівно). */
    val tiltDeg: Float get() = Math.toDegrees(atan2(kotlin.math.sqrt(accel[0] * accel[0] + accel[1] * accel[1]).toDouble(), accel[2].toDouble())).toFloat()
    /** Магнітний курс, градуси. */
    val headingDeg: Float get() = ((Math.toDegrees(atan2(mag[0].toDouble(), mag[1].toDouble())) + 360) % 360).toFloat()
}

/**
 * ViewModel компонентів: збирає потоки трьох сенсорів, згладжує їх фільтром
 * низьких частот (value = α·нове + (1−α)·попереднє), щоб компоненти не «тремтіли»,
 * і зберігає налаштування вигляду. UI підписується на StateFlow.
 */
class ComponentsViewModel(
    private val source: SensorSource,
    initialValues: SensorValues = SensorValues(),
    initialSettings: ComponentSettings = ComponentSettings()
) : ViewModel() {
    private val _values = MutableStateFlow(initialValues)
    val values: StateFlow<SensorValues> = _values.asStateFlow()
    private val _settings = MutableStateFlow(initialSettings)
    val settings: StateFlow<ComponentSettings> = _settings.asStateFlow()
    private val jobs = mutableListOf<Job>()
    private val alpha = 0.25f

    private fun smooth(old: List<Float>, new: List<Float>) = old.zip(new) { o, n -> alpha * n + (1 - alpha) * o }

    fun start() {
        stop()
        _values.update { it.copy(running = true) }
        listOf(SensorKind.ACCELEROMETER, SensorKind.GYROSCOPE, SensorKind.MAGNETOMETER).forEach { kind ->
            jobs += viewModelScope.launch {
                source.stream(kind).filter { SensorValidator.isValid(it) }.collect { s ->
                    _values.update { v ->
                        when (kind) {
                            SensorKind.ACCELEROMETER -> v.copy(accel = smooth(v.accel, s.values)).let { n ->
                                n.copy(vibrationHistory = n.vibrationHistory.appendLimited(n.vibration, 50))
                            }
                            SensorKind.GYROSCOPE -> v.copy(gyro = smooth(v.gyro, s.values))
                            else -> v.copy(mag = smooth(v.mag, s.values))
                        }
                    }
                }
            }
        }
    }

    fun stop() { jobs.forEach { it.cancel() }; jobs.clear(); _values.update { it.copy(running = false) } }

    fun setColor(i: Int) = _settings.update { it.copy(colorIndex = i) }
    fun setScale(s: Float) = _settings.update { it.copy(scale = s) }
    fun setSize(d: Int) = _settings.update { it.copy(sizeDp = d) }
    fun setStyle(s: MeterStyle) = _settings.update { it.copy(style = s) }
    fun setAlarm(a: Float) = _settings.update { it.copy(alarm = a) }

    override fun onCleared() = stop()
}
