package ua.kpi.practical_25.data

import ua.kpi.npp.data.DoseReading
import ua.kpi.npp.data.NppCatalog
import ua.kpi.npp.data.NppData
import ua.kpi.npp.data.NppTime
import java.io.File
import java.util.Locale

/** Джерело вимірів для журналу (інтерфейс — щоб у тестах підставляти фейкову реалізацію). */
interface ReadingsRepository {
    suspend fun all(): List<DoseReading>
    suspend fun add(r: DoseReading)
}

/** Реалізація в пам'яті — тестові дані (mocked data) для UI-тестів. */
class InMemoryReadingsRepository(initial: List<DoseReading> = emptyList()) : ReadingsRepository {
    private val items = initial.toMutableList()
    var loadCount = 0; private set
    override suspend fun all(): List<DoseReading> { loadCount++; return items.toList() }
    override suspend fun add(r: DoseReading) { items += r }

    companion object {
        /** Демонстраційний набір: останні 12 годин для 4 постів. */
        fun demo() = InMemoryReadingsRepository(NppData.readings(36).filter { it.postId in setOf("P1", "P2", "S1", "Z1") }.takeLast(48))
    }
}

/** Реалізація у файлі (CSV-рядки «час;пост;доза») — для інтеграційних тестів і застосунку. */
class FileReadingsRepository(private val file: File) : ReadingsRepository {
    override suspend fun all(): List<DoseReading> = if (!file.exists()) emptyList() else file.readLines().mapNotNull { l ->
        val p = l.split(';')
        if (p.size != 3) return@mapNotNull null
        val t = p[0].toLongOrNull(); val d = p[2].toDoubleOrNull()
        if (t == null || d == null || NppCatalog.post(p[1]) == null) null else DoseReading(t, p[1], d)
    }
    override suspend fun add(r: DoseReading) {
        file.parentFile?.mkdirs()
        file.appendText("${r.timeMillis};${r.postId};${"%.3f".format(Locale.US, r.doseRate)}\n")
    }
}

fun DoseReading.label() = "${NppCatalog.post(postId)?.name ?: postId} · ${NppTime.dateTime(timeMillis)}"
