package ua.kpi.practical_8.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import ua.kpi.core.data.WindTurbineModel
import ua.kpi.practical_8.data.local.WindReading
import ua.kpi.practical_8.data.repository.ReadingRepository

/** Стан форми введення показання. editingId != null — режим редагування. */
data class ReadingForm(val speed: String = "", val note: String = "", val editingId: Long? = null)

/**
 * ViewModel показань вітру (базовий рівень і домашнє завдання):
 * отримання списку (Flow з Room), додавання, оновлення, видалення та валідація.
 */
class ReadingsViewModel(private val repository: ReadingRepository) : ViewModel() {

    /** Список із БД: Room сам надсилає новий список після кожної зміни таблиці. */
    val readings: Flow<List<WindReading>> = repository.observeAll()

    private val _form = MutableStateFlow(ReadingForm())
    val form: StateFlow<ReadingForm> = _form.asStateFlow()

    private val _error = MutableStateFlow<String?>(null)
    val error: StateFlow<String?> = _error.asStateFlow()

    fun onSpeedChange(value: String) { _form.value = _form.value.copy(speed = value); _error.value = null }
    fun onNoteChange(value: String) { _form.value = _form.value.copy(note = value) }

    /** Валідація: швидкість — число 0..60 м/с, коментар — до 60 символів. */
    private fun validate(f: ReadingForm): String? {
        val v = f.speed.trim().replace(',', '.').toDoubleOrNull() ?: return "Швидкість має бути числом"
        if (v < 0 || v > 60) return "Швидкість має бути в межах 0–60 м/с"
        if (f.note.length > 60) return "Коментар задовгий (макс. 60 символів)"
        return null
    }

    /** Збереження: вставка нового запису або оновлення наявного. */
    fun save() {
        val f = _form.value
        validate(f)?.let { _error.value = it; return }
        val speed = f.speed.trim().replace(',', '.').toDouble()
        val reading = WindReading(
            id = f.editingId ?: 0,
            windSpeed = speed,
            powerKw = WindTurbineModel.powerKw(speed),
            note = f.note.trim().ifEmpty { "без коментаря" },
            timestamp = System.currentTimeMillis()
        )
        viewModelScope.launch {
            if (f.editingId == null) repository.add(reading) else repository.update(reading)
            _form.value = ReadingForm()
        }
    }

    fun edit(reading: WindReading) {
        _form.value = ReadingForm(reading.windSpeed.toString(), reading.note, reading.id)
        _error.value = null
    }

    fun cancelEdit() { _form.value = ReadingForm(); _error.value = null }

    fun delete(reading: WindReading) {
        viewModelScope.launch { repository.delete(reading) }
    }
}
