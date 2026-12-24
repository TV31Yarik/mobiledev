package ua.kpi.practical_22.data

import java.io.File
import java.io.IOException

enum class FileFormat(val title: String, val fileName: String) { CSV("CSV", "journal.csv"), JSON("JSON", "journal.json") }

/** Результат читання: записи, помилки розбору і службова інформація про файл. */
data class LoadResult(val records: List<JournalRecord>, val errors: List<String>, val fileExists: Boolean, val sizeBytes: Long, val preview: String)

/**
 * Репозиторій журналу у внутрішньому сховищі застосунку (context.filesDir — приватна
 * пам'ять, дозвіл не потрібен). Функції блокувальні: ViewModel викликає їх у Dispatchers.IO.
 * Запис іде через тимчасовий файл і rename, щоб при збої не зіпсувати наявні дані.
 */
class JournalRepository(private val dir: File) {
    fun file(format: FileFormat) = File(dir, format.fileName)

    fun load(format: FileFormat): LoadResult {
        val f = file(format)
        if (!f.exists()) return LoadResult(emptyList(), listOf("Файл ${f.name} ще не створено"), false, 0, "")
        val text = try { f.readText() } catch (e: IOException) {
            return LoadResult(emptyList(), listOf("Помилка читання: ${e.message}"), true, f.length(), "")
        }
        val parsed = if (format == FileFormat.CSV) CsvCodec.decode(text) else JsonCodec.decode(text)
        return LoadResult(parsed.records, parsed.errors, true, f.length(), text.lineSequence().take(14).joinToString("\n"))
    }

    fun save(format: FileFormat, records: List<JournalRecord>) {
        val text = if (format == FileFormat.CSV) CsvCodec.encode(records) else JsonCodec.encode(records)
        dir.mkdirs()
        val tmp = File(dir, format.fileName + ".tmp")
        tmp.writeText(text)
        if (!tmp.renameTo(file(format))) { file(format).writeText(text); tmp.delete() }
    }

    /** Додавання запису: для CSV — дописуємо рядок у кінець, для JSON — перезаписуємо весь документ. */
    fun append(format: FileFormat, record: JournalRecord) {
        val f = file(format)
        if (format == FileFormat.CSV) {
            dir.mkdirs()
            if (!f.exists() || f.length() == 0L) f.writeText(CsvCodec.HEADER + "\n")
            f.appendText(CsvCodec.line(record) + "\n")
        } else {
            save(format, load(format).records + record)
        }
    }

    /** Демонстрація обробки помилок: дописати пошкоджений рядок / зіпсувати JSON. */
    fun corrupt(format: FileFormat) {
        val f = file(format)
        if (format == FileFormat.CSV) f.appendText("01.12.2026 25:00,7,abc,1.0,0.1,RUNNING,\n")
        else f.writeText(f.readText().dropLast(40))
    }

    fun delete(format: FileFormat) = file(format).delete()
}
