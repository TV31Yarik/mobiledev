package ua.kpi.practical_24.viewmodel

import android.graphics.Bitmap
import android.graphics.pdf.PdfDocument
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
import ua.kpi.practical_24.report.BitmapSink
import ua.kpi.practical_24.report.PdfSink
import ua.kpi.practical_24.report.ReportKind
import ua.kpi.practical_24.report.ReportRenderer
import ua.kpi.practical_24.report.ReportSpec
import ua.kpi.practical_24.report.Section
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class SavedReport(val file: File, val pages: Int) {
    val name: String get() = file.name
    val sizeKb: Long get() = file.length() / 1024
}

data class ReportUiState(
    val spec: ReportSpec,
    val generating: Boolean = false,
    val progress: Float = 0f,
    val previews: List<Bitmap> = emptyList(),
    val pages: Int = 0,
    val saved: List<SavedReport> = emptyList(),
    val message: String? = null
)

/**
 * ViewModel генерації звіту. Верстка й малювання виконуються у фоновому потоці
 * (Dispatchers.Default), запис файлу — у Dispatchers.IO; UI бачить прогрес через StateFlow
 * і не блокується навіть для багатосторінкового звіту.
 */
class ReportViewModel(
    private val dir: File,
    kind: ReportKind,
    initial: ReportSpec = ReportSpec(kind = kind),
    private val worker: CoroutineDispatcher = Dispatchers.Default,
    private val io: CoroutineDispatcher = Dispatchers.IO
) : ViewModel() {
    private val _state = MutableStateFlow(ReportUiState(initial, saved = listSaved()))
    val state: StateFlow<ReportUiState> = _state.asStateFlow()

    private fun listSaved() = (dir.listFiles { f -> f.extension == "pdf" }?.sortedByDescending { it.lastModified() } ?: emptyList())
        .map { SavedReport(it, 0) }

    fun edit(change: (ReportSpec) -> ReportSpec) = _state.update { it.copy(spec = change(it.spec)) }
    fun toggleUnit(n: Int) = edit { s -> s.copy(units = if (n in s.units && s.units.size > 1) s.units - n else s.units + n) }
    fun toggleSection(sec: Section) = edit { s -> s.copy(sections = if (sec in s.sections && s.sections.size > 1) s.sections - sec else s.sections + sec) }

    /** Попередній перегляд (синхронно; використовується і в тестах-знімках). */
    fun previewNow(scale: Float = 1f): List<Bitmap> {
        val sink = BitmapSink(scale)
        val r = ReportRenderer.render(_state.value.spec, sink)
        _state.update { it.copy(previews = sink.pages, pages = r.pages, message = "Попередній перегляд: ${r.pages} стор.") }
        return sink.pages
    }

    /** Генерація: попередній перегляд + запис PDF у внутрішнє сховище (filesDir/reports). */
    fun generate() {
        if (_state.value.generating) return
        val spec = _state.value.spec
        _state.update { it.copy(generating = true, progress = 0f, message = null) }
        viewModelScope.launch {
            val sink = BitmapSink(1f)
            val r = withContext(worker) { ReportRenderer.render(spec, sink) { p -> _state.update { it.copy(progress = (p + 1) / 12f) } } }
            _state.update { it.copy(previews = sink.pages, pages = r.pages, progress = 0.6f) }
            val result = withContext(io) { runCatching { writePdf(spec) } }
            _state.update { st ->
                result.fold(
                    { f -> st.copy(generating = false, progress = 1f, saved = listOf(SavedReport(f, r.pages)) + st.saved.filter { it.file != f },
                        message = "Збережено: ${f.name} (${r.pages} стор., ${f.length() / 1024} КБ)") },
                    { e -> st.copy(generating = false, message = "Помилка збереження: ${e.message}") })
            }
        }
    }

    /** Запис PDF: PdfDocument → FileOutputStream. Документ обов'язково закривається (звільнення пам'яті). */
    fun writePdf(spec: ReportSpec): File {
        dir.mkdirs()
        val stamp = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(Date())
        val name = when (spec.kind) {
            ReportKind.UNIT -> "unit${spec.unitNumber}_report_$stamp.pdf"
            else -> "npp_${spec.kind.name.lowercase()}_$stamp.pdf"
        }
        val file = File(dir, name)
        val doc = PdfDocument()
        try {
            ReportRenderer.render(spec, PdfSink(doc))
            file.outputStream().use { doc.writeTo(it) }
        } finally {
            doc.close()
        }
        return file
    }

    fun delete(r: SavedReport) { r.file.delete(); _state.update { st -> st.copy(saved = st.saved.filter { it.file != r.file }) } }
}
