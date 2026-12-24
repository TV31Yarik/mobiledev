package ua.kpi.practical_22.data

import com.google.gson.GsonBuilder
import com.google.gson.JsonParseException
import com.google.gson.annotations.SerializedName
import ua.kpi.npp.data.NppTime
import ua.kpi.npp.data.UnitStatus
import java.util.Locale

/** Результат розбору файлу: коректні записи + список помилок із номерами рядків/елементів. */
data class ParseResult(val records: List<JournalRecord>, val errors: List<String>)

/**
 * CSV-кодек журналу. Формат: перший рядок — заголовок, роздільник — кома,
 * числа з крапкою, текстові поля з комами або лапками беруться в лапки ("" — екранована лапка).
 */
object CsvCodec {
    const val HEADER = "time,unit,power_mw,own_needs_mw,dose_usv_h,status,note"

    fun encode(records: List<JournalRecord>): String = buildString {
        appendLine(HEADER)
        records.forEach { appendLine(line(it)) }
    }

    fun line(r: JournalRecord): String = listOf(
        NppTime.dateTime(r.timeMillis), r.unit.toString(), fmt(r.powerMw), fmt(r.ownNeedsMw),
        "%.3f".format(Locale.US, r.doseRate), r.status.name, quote(r.note)
    ).joinToString(",")

    private fun fmt(v: Double) = "%.1f".format(Locale.US, v)

    private fun quote(s: String) = if (s.any { it == ',' || it == '"' || it == '\n' }) "\"" + s.replace("\"", "\"\"") + "\"" else s

    /** Розбиває рядок CSV на поля з урахуванням лапок. */
    fun split(line: String): List<String> {
        val out = mutableListOf<String>(); val cur = StringBuilder(); var inQuotes = false; var i = 0
        while (i < line.length) {
            val c = line[i]
            when {
                inQuotes && c == '"' && i + 1 < line.length && line[i + 1] == '"' -> { cur.append('"'); i++ }
                c == '"' -> inQuotes = !inQuotes
                c == ',' && !inQuotes -> { out += cur.toString(); cur.clear() }
                else -> cur.append(c)
            }
            i++
        }
        out += cur.toString()
        return out
    }

    /** Розбір тексту CSV. Некоректні рядки пропускаються, а причина записується в errors. */
    fun decode(text: String): ParseResult {
        val lines = text.lines().filter { it.isNotBlank() }
        if (lines.isEmpty()) return ParseResult(emptyList(), listOf("Файл порожній"))
        val errors = mutableListOf<String>()
        val body = if (lines.first().trim() == HEADER) lines.drop(1) else { errors += "Рядок 1: немає заголовка, дані читаються з першого рядка"; lines }
        val offset = if (body.size == lines.size) 1 else 2
        val records = body.mapIndexedNotNull { idx, l ->
            val n = idx + offset
            val f = split(l)
            if (f.size < 6) { errors += "Рядок $n: очікується 7 полів, знайдено ${f.size}"; return@mapIndexedNotNull null }
            val time = NppTime.parse(f[0]) ?: run { errors += "Рядок $n: некоректна дата «${f[0]}»"; return@mapIndexedNotNull null }
            val unit = f[1].trim().toIntOrNull()
            val power = f[2].trim().toDoubleOrNull(); val own = f[3].trim().toDoubleOrNull(); val dose = f[4].trim().toDoubleOrNull()
            val status = UnitStatus.entries.firstOrNull { it.name == f[5].trim() }
            if (unit == null || power == null || own == null || dose == null || status == null) {
                errors += "Рядок $n: некоректне число або статус"; return@mapIndexedNotNull null
            }
            val r = JournalRecord(time, unit, power, own, dose, status, f.getOrElse(6) { "" })
            val p = r.problems()
            if (p.isNotEmpty()) { errors += "Рядок $n: ${p.first()}"; null } else r
        }
        return ParseResult(records, errors)
    }
}

/** Структура JSON-файлу журналу (DTO для Gson). Поля названо явно через @SerializedName. */
data class JournalFile(
    @SerializedName("station") val station: String = "АЕС з радіаційним моніторингом (варіант 4)",
    @SerializedName("format_version") val version: Int = 1,
    @SerializedName("records") val records: List<RecordDto>? = emptyList()
)

data class RecordDto(
    @SerializedName("time") val time: String?,
    @SerializedName("unit") val unit: Int?,
    @SerializedName("parameters") val parameters: ParametersDto?,
    @SerializedName("status") val status: String?,
    @SerializedName("note") val note: String? = null
)

/** Вкладений об'єкт із числовими параметрами — так JSON зберігає «складну» структуру. */
data class ParametersDto(
    @SerializedName("power_mw") val powerMw: Double?,
    @SerializedName("own_needs_mw") val ownNeedsMw: Double?,
    @SerializedName("dose_usv_h") val doseRate: Double?
)

/** JSON-кодек на Gson: серіалізація моделі в DTO і назад з перевіркою кожного поля. */
object JsonCodec {
    private val gson = GsonBuilder().setPrettyPrinting().disableHtmlEscaping().create()

    fun encode(records: List<JournalRecord>): String = gson.toJson(JournalFile(records = records.map {
        RecordDto(NppTime.dateTime(it.timeMillis), it.unit, ParametersDto(it.powerMw, it.ownNeedsMw, it.doseRate), it.status.name, it.note.ifEmpty { null })
    }))

    fun decode(text: String): ParseResult {
        if (text.isBlank()) return ParseResult(emptyList(), listOf("Файл порожній"))
        val file = try {
            gson.fromJson(text, JournalFile::class.java)
        } catch (e: JsonParseException) {
            return ParseResult(emptyList(), listOf("Некоректний JSON: " + (e.cause?.message ?: e.message ?: "").substringBefore(" See ").substringBefore("\nSee").take(120)))
        } ?: return ParseResult(emptyList(), listOf("Некоректний JSON"))
        val errors = mutableListOf<String>()
        val records = (file.records ?: emptyList()).mapIndexedNotNull { i, d ->
            val time = d.time?.let { NppTime.parse(it) }
            val p = d.parameters
            val status = UnitStatus.entries.firstOrNull { it.name == d.status }
            if (time == null || d.unit == null || p?.powerMw == null || p.ownNeedsMw == null || p.doseRate == null || status == null) {
                errors += "Запис #${i + 1}: відсутнє або некоректне поле"; return@mapIndexedNotNull null
            }
            val r = JournalRecord(time, d.unit, p.powerMw, p.ownNeedsMw, p.doseRate, status, d.note ?: "")
            val problem = r.problems().firstOrNull()
            if (problem != null) { errors += "Запис #${i + 1}: $problem"; null } else r
        }
        return ParseResult(records, errors)
    }
}
