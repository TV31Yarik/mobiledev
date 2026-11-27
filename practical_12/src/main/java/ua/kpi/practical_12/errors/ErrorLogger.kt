package ua.kpi.practical_12.errors

import android.util.Log
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/** Журнал помилок: записи доступні UI (StateFlow) для перегляду. */
interface ErrorLogger {
    val entries: StateFlow<List<String>>
    fun log(source: String, error: AppError)
    fun clear()
}

/** Журнал у пам'яті (для тестів). */
open class InMemoryErrorLogger(initial: List<String> = emptyList()) : ErrorLogger {
    protected val _entries = MutableStateFlow(initial)
    override val entries: StateFlow<List<String>> = _entries.asStateFlow()
    private val fmt = SimpleDateFormat("dd.MM HH:mm:ss", Locale.getDefault())

    protected fun line(source: String, e: AppError) =
        "${fmt.format(Date())} | $source | ${e::class.simpleName} | ${e.technical}"

    override fun log(source: String, error: AppError) { _entries.value = listOf(line(source, error)) + _entries.value.take(99) }
    override fun clear() { _entries.value = emptyList() }
}

/**
 * Журнал у файлі filesDir/network_errors.log + Logcat.
 * Файл зберігається між запусками, тож помилки можна проаналізувати пізніше.
 */
class FileErrorLogger(private val file: File) : InMemoryErrorLogger(runCatching { file.readLines().reversed().take(100) }.getOrDefault(emptyList())) {
    override fun log(source: String, error: AppError) {
        val l = line(source, error)
        Log.e("NetworkError", l)
        runCatching { file.appendText(l + "\n") }
        _entries.value = listOf(l) + _entries.value.take(99)
    }
    override fun clear() { runCatching { file.writeText("") }; super.clear() }
}
