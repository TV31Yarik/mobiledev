package ua.kpi.practical_7.viewmodel

import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import ua.kpi.practical_7.domain.WindCalculations

/** Похідні величини, які обчислює ViewModel. */
data class PowerResult(val sweptArea: Double, val powerKw: Double, val turbinePowerKw: Double, val status: String)

/**
 * Середня ViewModel: кілька станів, пов'язаних між собою.
 * - StateFlow для введених значень і результату;
 * - LiveData для повідомлення про помилку (демонстрація обох підходів).
 * Зміна будь-якого поля → валідація → перерахунок результату (взаємодія станів).
 */
class MediumWindViewModel : ViewModel() {
    private val _speed = MutableStateFlow("10")
    val speed: StateFlow<String> = _speed.asStateFlow()

    private val _diameter = MutableStateFlow("90")
    val diameter: StateFlow<String> = _diameter.asStateFlow()

    // Початкові значення обчислюються одразу (без setValue, який вимагає головного потоку)
    private val initial = compute(_speed.value, _diameter.value)

    private val _result = MutableStateFlow(initial.second)
    val result: StateFlow<PowerResult?> = _result.asStateFlow()

    private val _error = MutableLiveData(initial.first)
    val error: LiveData<String?> = _error

    fun onSpeedChange(value: String) { _speed.value = value; recalculate() }
    fun onDiameterChange(value: String) { _diameter.value = value; recalculate() }

    private fun recalculate() {
        val (err, res) = compute(_speed.value, _diameter.value)
        _error.value = err
        _result.value = res
    }

    /** Валідація та обчислення похідних величин: пара (помилка, результат). */
    private fun compute(speedText: String, diameterText: String): Pair<String?, PowerResult?> {
        val err = WindCalculations.validateSpeed(speedText) ?: WindCalculations.validateDiameter(diameterText)
        return err to if (err != null) null else {
            val v = WindCalculations.parse(speedText)!!
            val d = WindCalculations.parse(diameterText)!!
            PowerResult(
                sweptArea = Math.PI * d * d / 4,
                powerKw = WindCalculations.powerKw(v, d),
                turbinePowerKw = WindCalculations.turbinePowerKw(v),
                status = WindCalculations.status(v)
            )
        }
    }
}
