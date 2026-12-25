package ua.kpi.rgr.report

import android.graphics.pdf.PdfDocument
import java.io.File
import java.util.Locale
import ua.kpi.rgr.domain.Alarm
import ua.kpi.rgr.domain.DoseReading
import ua.kpi.rgr.domain.Forecaster
import ua.kpi.rgr.domain.GeoMath
import ua.kpi.rgr.domain.Meteo
import ua.kpi.rgr.domain.Post
import ua.kpi.rgr.domain.RadiationAnalyzer
import ua.kpi.rgr.domain.RadiationLevel
import ua.kpi.rgr.domain.RadiationNorms
import ua.kpi.rgr.domain.Station
import ua.kpi.rgr.domain.Time
import ua.kpi.rgr.domain.Weather

/** Вхідні дані звіту зміни (12 годин). */
data class ShiftData(
    val from: Long,
    val to: Long,
    val author: String,
    val posts: List<Post>,
    val readings: List<DoseReading>,
    val alarms: List<Alarm>,
    val weather: Weather?,
    val comment: String = ""
)

/**
 * PDF-звіт чергового дозиметриста за зміну: підсумкові показники, таблиця постів зі статистикою,
 * графік фону, перелік тривог, метеоумови й автоматичні висновки. Верстку виконує DocWriter;
 * два проходи дають правильну нумерацію «Сторінка N з M».
 */
object ShiftReport {
    fun render(d: ShiftData, sink: PageSink): Int {
        val pages = draw(d, CountingSink(), null)
        return draw(d, sink, pages)
    }

    fun writePdf(d: ShiftData, file: File): Int {
        val doc = PdfDocument()
        try {
            val n = render(d, PdfSink(doc))
            file.parentFile?.mkdirs(); file.outputStream().use { doc.writeTo(it) }
            return n
        } finally { doc.close() }
    }

    private fun f3(v: Double) = "%.3f".format(Locale.US, v)

    private fun draw(d: ShiftData, sink: PageSink, total: Int?): Int {
        val w = DocWriter(sink, "${Station.NAME} · звіт зміни ${Time.dateTime(d.from)} — ${Time.time(d.to)}", total)
        w.newPage()
        w.titleBlock("Звіт про радіаційну обстановку за зміну", "Зміна: ${Time.dateTime(d.from)} — ${Time.dateTime(d.to)} · ${d.author}")
        val byPost = d.readings.groupBy { it.postId }
        val stats = d.posts.mapNotNull { p -> byPost[p.id]?.let { l -> RadiationAnalyzer.stats(l.map { it.doseRate })?.let { p to (it to l) } } }
        val worst = stats.maxByOrNull { it.second.first.max }
        w.kpis(listOf(
            Triple("Постів на зв'язку", "${stats.size} / ${d.posts.size}", DocWriter.TEAL),
            Triple("Вимірів", "${d.readings.size}", DocWriter.TEAL),
            Triple("Макс. потужність дози", worst?.second?.first?.max?.let(::f3) ?: "—", DocWriter.levelColor(worst?.second?.first?.maxLevel ?: RadiationLevel.NORMAL)),
            Triple("Тривог за зміну", "${d.alarms.size}", if (d.alarms.isEmpty()) DocWriter.NORMAL else DocWriter.ALARM)))
        w.heading("1. Показники постів радіаційного контролю")
        w.table(listOf("Пост", "Сер.", "Мін.", "Макс.", "Рівень", "Доза, мкЗв"),
            stats.map { (p, s) -> listOf(p.name, f3(s.first.average), f3(s.first.min), f3(s.first.max), s.first.maxLevel.title, "%.2f".format(Locale.US, RadiationAnalyzer.accumulatedDose(s.second))) },
            listOf(2.4f, 0.7f, 0.7f, 0.7f, 1.1f, 0.9f), size = 8.5f,
            cellColor = { r, c -> if (c == 3 || c == 4) DocWriter.levelColor(stats[r].second.first.maxLevel) else null })
        w.text("Накопичена доза — інтеграл потужності дози за зміну (метод трапецій). Пороги рівнів: ${RadiationNorms.ELEVATED_FROM} і ${RadiationNorms.ALARM_FROM} мкЗв/год.", 9f, DocWriter.GREY)
        val chartIds = listOfNotNull(worst?.first?.id, "P1", "Z1", "T1").distinct().take(4)
        w.lineChart("Графік 1. Потужність дози на постах, мкЗв/год", chartIds.mapNotNull { id ->
            byPost[id]?.sortedBy { it.timeMillis }?.map { it.doseRate }?.let { (Station.post(id)?.name?.substringAfter(' ') ?: id) to it }
        }, "мкЗв/год", listOf(RadiationNorms.ELEVATED_FROM to DocWriter.ELEVATED, RadiationNorms.ALARM_FROM to DocWriter.ALARM),
            xLabels = listOf(Time.time(d.from), Time.time((d.from + d.to) / 2), Time.time(d.to)))
        w.heading("2. Події тривоги")
        if (d.alarms.isEmpty()) w.text("За зміну тривог не зафіксовано.")
        else w.table(listOf("Час", "Пост", "Рівень", "Потужність дози"), d.alarms.sortedBy { it.timeMillis }.map {
            listOf(Time.dateTime(it.timeMillis), Station.post(it.postId)?.name ?: it.postId, it.level.title, f3(it.doseRate) + if (it.acknowledged) " ✓" else "")
        }, listOf(1.2f, 2.2f, 1f, 1.1f), cellColor = { r, c -> if (c == 2) DocWriter.levelColor(d.alarms.sortedBy { it.timeMillis }[r].level) else null })
        w.heading("3. Метеоумови")
        val wx = d.weather
        if (wx == null) w.text("Дані про погоду недоступні.")
        else {
            val down = Meteo.downwindPosts(wx, d.posts)
            w.text("Температура %.1f °C, вітер %.1f м/с з напрямку %s (%.0f°), опади %.1f мм/год%s.".format(Locale.US, wx.temperatureC, wx.windSpeedMs,
                GeoMath.compass(wx.windFromDeg), wx.windFromDeg, wx.precipitationMm, if (wx.fromCache) " (дані з кешу)" else ""))
            w.text(if (down.isEmpty()) "Постів у секторі можливого переносу немає." else "У секторі можливого переносу (за вітром): ${down.joinToString { it.name }}.")
            if (Meteo.washoutRisk(wx)) w.text("Опади можуть короткочасно підвищити гамма-фон через вимивання продуктів розпаду радону.", 10f, DocWriter.ELEVATED)
        }
        w.heading("4. Висновки")
        if (worst != null) w.bullet("Найвищий рівень — «${worst.first.name}»: ${f3(worst.second.first.max)} мкЗв/год (${worst.second.first.maxLevel.title.lowercase()}).")
        val elevated = stats.filter { it.second.first.maxLevel != RadiationLevel.NORMAL }
        w.bullet(if (elevated.isEmpty()) "На всіх постах фон у межах норми." else "Перевищення порогу на постах: ${elevated.joinToString { it.first.name }} — потрібна перевірка переносним дозиметром.")
        stats.forEach { (p, s) ->
            val f = Forecaster.holt(s.second.sortedBy { it.timeMillis }.map { it.doseRate }, 6)
            val steps = f?.stepsTo(RadiationNorms.ELEVATED_FROM)
            if (steps != null && s.first.maxLevel == RadiationLevel.NORMAL) w.bullet("${p.name}: за прогнозом фон може перевищити ${RadiationNorms.ELEVATED_FROM} мкЗв/год через $steps год.")
        }
        if (d.comment.isNotBlank()) w.bullet("Примітка: ${d.comment}")
        w.space(14f); w.text("Черговий: ${d.author}    Підпис ____________", 10f, DocWriter.GREY)
        return w.finish()
    }
}
