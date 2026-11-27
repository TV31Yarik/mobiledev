package ua.kpi.practical_8.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.launch
import ua.kpi.practical_8.data.local.Turbine
import ua.kpi.practical_8.data.repository.StationRepository

/** Форма додавання/редагування турбіни. */
data class TurbineForm(val name: String = "", val sector: String = "А", val rated: String = "2500", val editing: Turbine? = null)

/**
 * ViewModel середнього рівня: список турбін із пошуком (реактивно через flatMapLatest),
 * додавання, оновлення, видалення та синхронізація з сервером через репозиторій.
 */
@OptIn(ExperimentalCoroutinesApi::class)
class StationViewModel(private val repository: StationRepository) : ViewModel() {

    private val _query = MutableStateFlow("")
    val query: StateFlow<String> = _query.asStateFlow()

    /** Кожна зміна рядка пошуку перемикає підписку на новий запит до Room. */
    val turbines: Flow<List<Turbine>> = _query.flatMapLatest { repository.searchTurbines(it) }

    private val _form = MutableStateFlow(TurbineForm())
    val form: StateFlow<TurbineForm> = _form.asStateFlow()

    private val _status = MutableStateFlow<String?>(null)
    val status: StateFlow<String?> = _status.asStateFlow()

    private val _loading = MutableStateFlow(false)
    val loading: StateFlow<Boolean> = _loading.asStateFlow()

    fun onQueryChange(value: String) { _query.value = value }
    fun onFormChange(form: TurbineForm) { _form.value = form }

    fun save() {
        val f = _form.value
        val rated = f.rated.trim().replace(',', '.').toDoubleOrNull()
        when {
            f.name.isBlank() -> { _status.value = "Вкажіть назву турбіни"; return }
            rated == null || rated <= 0 -> { _status.value = "Номінальна потужність має бути додатним числом"; return }
        }
        viewModelScope.launch {
            if (f.editing == null) {
                repository.addTurbine(Turbine(name = f.name.trim(), sector = f.sector, ratedPowerKw = rated!!))
                _status.value = "Турбіну «${f.name.trim()}» додано"
            } else {
                repository.updateTurbine(f.editing.copy(name = f.name.trim(), sector = f.sector, ratedPowerKw = rated!!))
                _status.value = "Зміни збережено"
            }
            _form.value = TurbineForm()
        }
    }

    fun edit(t: Turbine) { _form.value = TurbineForm(t.name, t.sector, "%.0f".format(t.ratedPowerKw), t) }

    fun delete(t: Turbine) {
        viewModelScope.launch {
            repository.deleteTurbine(t)
            _status.value = "Турбіну «${t.name}» видалено"
        }
    }

    /** Оновлення даних: репозиторій сам обирає джерело (кеш або сервер). */
    fun refresh(force: Boolean) {
        viewModelScope.launch {
            _loading.value = true
            _status.value = repository.refresh(force).fold(
                onSuccess = { "Дані отримано: ${it.title}" },
                onFailure = { "Помилка: ${it.message}. Показано локальні дані" }
            )
            _loading.value = false
        }
    }
}
