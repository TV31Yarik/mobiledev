package ua.kpi.rgr.domain

import java.util.Locale

/** Експорт/імпорт журналу вимірів у CSV. Некоректні рядки пропускаються з описом причини. */
object CsvCodec {
    const val HEADER = "time,post_id,dose_usv_h,source,note"

    fun encode(readings: List<DoseReading>) = buildString {
        appendLine(HEADER)
        readings.forEach { r ->
            appendLine(listOf(Time.dateTime(r.timeMillis), r.postId, "%.3f".format(Locale.US, r.doseRate), r.source.name, quote(r.note)).joinToString(","))
        }
    }

    private fun quote(s: String) = if (s.any { it == ',' || it == '"' }) "\"" + s.replace("\"", "\"\"") + "\"" else s

    fun split(line: String): List<String> {
        val out = mutableListOf<String>(); val cur = StringBuilder(); var q = false; var i = 0
        while (i < line.length) {
            val c = line[i]
            when {
                q && c == '"' && i + 1 < line.length && line[i + 1] == '"' -> { cur.append('"'); i++ }
                c == '"' -> q = !q
                c == ',' && !q -> { out += cur.toString(); cur.clear() }
                else -> cur.append(c)
            }
            i++
        }
        out += cur.toString(); return out
    }

    data class Parsed(val readings: List<DoseReading>, val errors: List<String>)

    fun decode(text: String): Parsed {
        val lines = text.lines().filter { it.isNotBlank() }
        val errors = mutableListOf<String>()
        val body = if (lines.firstOrNull()?.trim() == HEADER) lines.drop(1) else lines
        val offset = if (body.size == lines.size) 1 else 2
        val rows = body.mapIndexedNotNull { i, l ->
            val f = split(l); val n = i + offset
            val t = f.getOrNull(0)?.let(Time::parse)
            val dose = f.getOrNull(2)?.trim()?.toDoubleOrNull()
            val src = ReadingSource.entries.firstOrNull { it.name == f.getOrNull(3)?.trim() }
            when {
                f.size < 4 -> { errors += "Рядок $n: замало полів"; null }
                t == null -> { errors += "Рядок $n: некоректна дата"; null }
                Station.post(f[1].trim()) == null -> { errors += "Рядок $n: невідомий пост «${f[1]}»"; null }
                dose == null || dose < 0 || dose > RadiationNorms.SENSOR_MAX -> { errors += "Рядок $n: некоректна потужність дози"; null }
                src == null -> { errors += "Рядок $n: невідоме джерело"; null }
                else -> DoseReading(f[1].trim(), t, dose, src, f.getOrElse(4) { "" })
            }
        }
        return Parsed(rows, errors)
    }
}
