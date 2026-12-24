package ua.kpi.practical_21.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.sqrt
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import ua.kpi.sensors.SensorKind
import ua.kpi.sensors.SensorSource
import ua.kpi.sensors.SensorValidator
import ua.kpi.sensors.appendLimited

/**
 * Стан сейсмоконтролю енергоблока за відхиленням прискорення від g.
 * Пороги умовні: телефон імітує сейсмодатчик на обладнанні.
 */
enum class SeismicState(val title: String, val hint: String) {
    CALM("Спокій", "Коливань не виявлено"),
    TREMOR("Поштовх", "Слабкі коливання — посилений контроль"),
    ALARM("Тривога", "Сильні коливання — перевірити обладнання");

    companion object {
        fun of(vibration: Float) = when {
            vibration >= 1.5f -> ALARM
            vibration >= 0.3f -> TREMOR
            else -> CALM
        }
    }
}

/** Згладжені значення сенсорів і похідні величини. */
data class MotionValues(
    val accel: List<Float> = listOf(0f, 0f, 9.81f),
    val gyro: List<Float> = listOf(0f, 0f, 0f),
    val mag: List<Float> = listOf(0f, 30f, -40f),
    val vibrationHistory: List<Float> = emptyList(),
    val running: Boolean = false
) {
    val accelMagnitude: Float get() = sqrt(accel.fold(0f) { s, v -> s + v * v })
    /** Вібрація — відхилення модуля прискорення від сили тяжіння, м/с². */
    val vibration: Float get() = abs(accelMagnitude - 9.81f)
    val seismic: SeismicState get() = SeismicState.of(vibration)
    /** Нахил відносно горизонту, градуси. */
    val tiltDeg: Float get() = Math.toDegrees(atan2(sqrt(accel[0] * accel[0] + accel[1] * accel[1]).toDouble(), accel[2].toDouble())).toFloat()
    /** Магнітний курс, градуси (0…360). */
    val headingDeg: Float get() = ((Math.toDegrees(atan2(mag[0].toDouble(), mag[1].toDouble())) + 360) % 360).toFloat()
    val gyroMagnitude: Float get() = sqrt(gyro.fold(0f) { s, v -> s + v * v })
}

/** Налаштування вигляду дашборду (просунутий рівень). */
data class DashboardSettings(val colorIndex: Int = 0, val scale: Float = 1f, val showGyro: Boolean = true, val showAccel: Boolean = true)

/**
 * ViewModel сенсорів руху. Кожен датчик збирається в окремій корутині,
 * значення згладжуються фільтром низьких частот і публікуються через StateFlow —
 * Compose перемальовує лише ті елементи, що читають змінені поля, а анімаційні API
 * (animate*AsState, updateTransition, Animatable) роблять перехід між значеннями плавним.
 */
class MotionViewModel(
    private val source: SensorSource,
    initial: MotionValues = MotionValues(),
    initialSettings: DashboardSettings = DashboardSettings()
) : ViewModel() {
    private val _values = MutableStateFlow(initial)
    val values: StateFlow<MotionValues> = _values.asStateFlow()
    private val _settings = MutableStateFlow(initialSettings)
    val settings: StateFlow<DashboardSettings> = _settings.asStateFlow()
    private val jobs = mutableListOf<Job>()
    private val alpha = 0.3f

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
                                n.copy(vibrationHistory = n.vibrationHistory.appendLimited(n.vibration, 60))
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
    fun toggleGyro() = _settings.update { it.copy(showGyro = !it.showGyro) }
    fun toggleAccel() = _settings.update { it.copy(showAccel = !it.showAccel) }
    override fun onCleared() = stop()
}
