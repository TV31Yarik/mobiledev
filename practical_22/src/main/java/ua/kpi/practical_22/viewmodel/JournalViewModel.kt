package ua.kpi.practical_22.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import ua.kpi.npp.data.NppTime
import ua.kpi.npp.data.RadiationAnalyzer
import ua.kpi.npp.data.UnitStatus
import ua.kpi.practical_22.data.DemoJournal
import ua.kpi.practical_22.data.FileFormat
import ua.kpi.practical_22.data.JournalRecord
import ua.kpi.practical_22.data.JournalRepository
import ua.kpi.practical_22.data.LoadResult
import ua.kpi.practical_22.data.Period
import ua.kpi.practical_22.data.SortField

/** Поля форми введення (зберігаються як текст, перевіряються при збереженні). */
data class FormState(
    val unit: Int = 1,
    val time: String = NppTime.dateTime(NppTime.DEMO_START + 30 * NppTime.DAY + 10 * NppTime.HOUR),
    val power: String = "",
    val ownNeeds: String = "",
    val dose: String = "",
    val status: UnitStatus = UnitStatus.RUNNING,
    val note: String = "",
    val error: String? = null
)

data class JournalState(
    val format: FileFormat = FileFormat.CSV,
    val records: List<JournalRecord> = emptyList(),
    val errors: List<String> = emptyList(),
    val fileExists: Boolean = false,
    val sizeBytes: Long = 0,
    val preview: String = "",
    val sort: SortField = SortField.TIME,
    val descending: Boolean = true,
    val period: Period = Period.ALL,
    val unitFilter: Int? = null,
    val loading: Boolean = false,
    val message: String? = null,
    val form: FormState = FormState()
) {
    /** Кінець даних (останній запис) — від нього рахується обраний період. */
    private val lastTime get() = records.maxOfOrNull { it.timeMillis } ?: 0L

    /** Записи після фільтрації за періодом і блоком та сортування — те, що бачить користувач. */
    val visible: List<JournalRecord> get() {
        val from = period.hours?.let { lastTime - it * NppTime.HOUR } ?: Long.MIN_VALUE
        val filtered = records.filter { it.timeMillis > from && (unitFilter == null || it.unit == unitFilter) }
        val cmp: Comparator<JournalRecord> = when (sort) {
            SortField.TIME -> compareBy { it.timeMillis }
            SortField.UNIT -> compareBy<JournalRecord> { it.unit }.thenBy { it.timeMillis }
            SortField.POWER -> compareBy { it.powerMw }
            SortField.DOSE -> compareBy { it.doseRate }
        }
        return filtered.sortedWith(if (descending) cmp.reversed() else cmp)
    }
}

/**
 * ViewModel журналу. Усі операції з файлами виконуються в [io] (Dispatchers.IO),
 * щоб не блокувати UI; результат публікується через StateFlow, і список/графіки
 * оновлюються автоматично. Для знімків екранів є синхронний [reloadNow].
 */
class JournalViewModel(
    private val repo: JournalRepository,
    format: FileFormat = FileFormat.CSV,
    private val io: CoroutineDispatcher = Dispatchers.IO,
    autoLoad: Boolean = true
) : ViewModel() {
    private val _state = MutableStateFlow(JournalState(format = format))
    val state: StateFlow<JournalState> = _state.asStateFlow()

    init { if (autoLoad) reload() }

    private fun applyLoad(r: LoadResult) = _state.update {
        it.copy(records = r.records, errors = r.errors, fileExists = r.fileExists, sizeBytes = r.sizeBytes, preview = r.preview, loading = false)
    }

    fun reload() {
        _state.update { it.copy(loading = true) }
        viewModelScope.launch { applyLoad(withContext(io) { repo.load(_state.value.format) }) }
    }

    fun reloadNow() = applyLoad(repo.load(_state.value.format))

    fun setFormat(f: FileFormat) { _state.update { it.copy(format = f, message = null) }; reload() }
    fun setSort(f: SortField) = _state.update { if (it.sort == f) it.copy(descending = !it.descending) else it.copy(sort = f, descending = f != SortField.UNIT) }
    fun setPeriod(p: Period) = _state.update { it.copy(period = p) }
    fun setUnitFilter(u: Int?) = _state.update { it.copy(unitFilter = u) }
    fun editForm(change: (FormState) -> FormState) = _state.update { it.copy(form = change(it.form).copy(error = null)) }

    /** Перевіряє форму. Повертає запис або null (тоді в form.error — причина). */
    fun validate(requireAll: Boolean): JournalRecord? {
        val f = _state.value.form
        fun num(t: String, name: String, def: Double?): Double? {
            if (t.isBlank() && def != null) return def
            return t.trim().replace(',', '.').toDoubleOrNull().also { if (it == null) editError("Поле «$name»: введіть число") }
        }
        val time = NppTime.parse(f.time) ?: return null.also { editError("Дата має формат дд.мм.рррр гг:хх") }
        val power = num(f.power, "Потужність", null) ?: return null
        val own = num(f.ownNeeds, "Власні потреби", if (requireAll) null else power * 0.055) ?: return null
        val dose = when (val v = RadiationAnalyzer.validateDose(f.dose)) {
            is RadiationAnalyzer.Validation.Ok -> v.value
            is RadiationAnalyzer.Validation.Error -> return null.also { editError("Доза: ${v.message}") }
        }
        val r = JournalRecord(time, f.unit, power, Math.round(own * 10) / 10.0, dose, f.status, f.note.trim())
        r.problems().firstOrNull()?.let { editError(it); return null }
        return r
    }

    private fun editError(msg: String) = _state.update { it.copy(form = it.form.copy(error = msg)) }

    /** Зберегти запис із форми у файл і перечитати файл (дані в списку — саме з файлу). */
    fun submit(requireAll: Boolean = false) {
        val r = validate(requireAll) ?: return
        val format = _state.value.format
        viewModelScope.launch {
            withContext(io) { repo.append(format, r) }
            _state.update { it.copy(message = "Запис додано у ${format.fileName}", form = it.form.copy(power = "", ownNeeds = "", dose = "", note = "")) }
            applyLoad(withContext(io) { repo.load(format) })
        }
    }

    fun fillDemo() = viewModelScope.launch {
        val format = _state.value.format
        withContext(io) { repo.save(format, DemoJournal.generate()) }
        _state.update { it.copy(message = "Створено демо-журнал (480 записів)") }
        applyLoad(withContext(io) { repo.load(format) })
    }

    fun corrupt() = viewModelScope.launch {
        val format = _state.value.format
        withContext(io) { if (repo.file(format).exists()) repo.corrupt(format) }
        _state.update { it.copy(message = "Файл навмисно пошкоджено") }
        applyLoad(withContext(io) { repo.load(format) })
    }

    fun clear() = viewModelScope.launch {
        val format = _state.value.format
        withContext(io) { repo.delete(format) }
        _state.update { it.copy(message = "Файл видалено") }
        applyLoad(withContext(io) { repo.load(format) })
    }

    /** Експорт поточних записів в інший формат (CSV ↔ JSON). */
    fun exportTo(target: FileFormat) = viewModelScope.launch {
        val recs = _state.value.records
        withContext(io) { repo.save(target, recs) }
        _state.update { it.copy(message = "Експортовано ${recs.size} записів у ${target.fileName}") }
    }
}
