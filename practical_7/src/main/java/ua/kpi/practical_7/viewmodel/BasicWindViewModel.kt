package ua.kpi.practical_7.viewmodel

import androidx.lifecycle.ViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import ua.kpi.practical_7.domain.WindCalculations

/**
 * Базова ViewModel: зберігає два значення — назву турбіни та швидкість вітру.
 * Стан переживає поворот екрана, бо ViewModel живе довше за Activity.
 * Назовні віддаються лише незмінні StateFlow; змінювати їх можна тільки через методи.
 */
class BasicWindViewModel : ViewModel() {
    private val _turbineName = MutableStateFlow("Турбіна №1")
    val turbineName: StateFlow<String> = _turbineName.asStateFlow()

    private val _windSpeed = MutableStateFlow("8")
    val windSpeed: StateFlow<String> = _windSpeed.asStateFlow()

    fun onNameChange(value: String) { _turbineName.value = value }
    fun onSpeedChange(value: String) { _windSpeed.value = value }

    /** Потужність для відображення на другому екрані. */
    fun powerText(): String = WindCalculations.parse(_windSpeed.value)
        ?.let { "%.0f кВт".format(WindCalculations.turbinePowerKw(it)) } ?: "—"
}
