package ua.kpi.practical_24.report

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.DashPathEffect
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import ua.kpi.npp.data.NppCatalog
import ua.kpi.npp.data.NppTime
import ua.kpi.npp.data.RadiationAnalyzer
import ua.kpi.npp.data.RadiationLevel
import ua.kpi.npp.data.RadiationNorms
import ua.kpi.npp.data.UnitStatus
import java.util.Locale

/**
 * «Приймач» сторінок. Один і той самий код малювання працює з будь-яким Canvas:
 * PdfDocument (файл звіту), Bitmap (попередній перегляд у застосунку) або «лічильник» (перший прохід).
 */
interface PageSink {
    fun begin(index: Int): Canvas
    fun end()
}

/** Сторінки PDF-документа: розмір A4 у пунктах (1/72 дюйма) — 595 × 842. */
class PdfSink(private val doc: PdfDocument) : PageSink {
    private var page: PdfDocument.Page? = null
    override fun begin(index: Int): Canvas {
        page = doc.startPage(PdfDocument.PageInfo.Builder(DocWriter.W.toInt(), DocWriter.H.toInt(), index + 1).create())
        return page!!.canvas
    }
    override fun end() { page?.let(doc::finishPage); page = null }
}

/** Сторінки як зображення (попередній перегляд); [scale] — роздільність відносно 72 dpi. */
class BitmapSink(private val scale: Float = 1.5f) : PageSink {
    val pages = mutableListOf<Bitmap>()
    override fun begin(index: Int): Canvas {
        val bmp = Bitmap.createBitmap((DocWriter.W * scale).toInt(), (DocWriter.H * scale).toInt(), Bitmap.Config.ARGB_8888)
        bmp.eraseColor(Color.WHITE)
        pages += bmp
        return Canvas(bmp).apply { scale(scale, scale) }
    }
    override fun end() = Unit
}

/** Перший прохід: лише рахує сторінки й запам'ятовує, з якої сторінки починається кожен розділ. */
class CountingSink : PageSink {
    private val canvas = Canvas(Bitmap.createBitmap(1, 1, Bitmap.Config.ARGB_8888))
    override fun begin(index: Int) = canvas
    override fun end() = Unit
}

/**
 * Простий «верстальник» сторінки: курсор [y] рухається вниз, а коли блок не вміщується —
 * поточна сторінка завершується (з колонтитулом) і починається нова.
 */
class DocWriter(private val sink: PageSink, private val footer: String, private val totalPages: Int?) {
    companion object {
        const val W = 595f; const val H = 842f; const val M = 48f
        val TEAL = Color.rgb(11, 110, 128); val DARK = Color.rgb(24, 36, 43); val GREY = Color.rgb(96, 110, 118)
        val LIGHT = Color.rgb(231, 240, 242); val STRIPE = Color.rgb(246, 249, 250)
        val NORMAL = Color.rgb(46, 157, 91); val ELEVATED = Color.rgb(227, 155, 27); val ALARM = Color.rgb(210, 59, 48)
        val SERIES = intArrayOf(Color.rgb(11, 110, 128), Color.rgb(227, 120, 30), Color.rgb(106, 79, 179), Color.rgb(46, 157, 91), Color.rgb(194, 24, 91))
        fun levelColor(l: RadiationLevel) = when (l) { RadiationLevel.NORMAL -> NORMAL; RadiationLevel.ELEVATED -> ELEVATED; RadiationLevel.ALARM -> ALARM }
    }

    var page = -1; private set
    var y = M; private set
    private lateinit var c: Canvas
    private val bottom = H - M - 18

    fun paint(size: Float, color: Int = DARK, bold: Boolean = false, align: Paint.Align = Paint.Align.LEFT) = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        textSize = size; this.color = color; textAlign = align
        typeface = Typeface.create(Typeface.SANS_SERIF, if (bold) Typeface.BOLD else Typeface.NORMAL)
    }

    fun newPage() {
        if (page >= 0) finishPage()
        page++
        c = sink.begin(page)
        y = M
    }

    private fun finishPage() {
        val p = paint(8f, GREY)
        c.drawLine(M, H - M + 4, W - M, H - M + 4, Paint().apply { color = LIGHT; strokeWidth = 1f })
        c.drawText(footer, M, H - M + 16, p)
        val num = if (totalPages != null) "Сторінка ${page + 1} з $totalPages" else "Сторінка ${page + 1}"
        c.drawText(num, W - M, H - M + 16, paint(8f, GREY, align = Paint.Align.RIGHT))
        sink.end()
    }

    /** Завершити документ; повертає кількість сторінок. */
    fun finish(): Int { finishPage(); return page + 1 }

    fun ensure(h: Float) { if (y + h > bottom) newPage() }
    fun space(h: Float) { y += h }

    /** Перенесення тексту по словах у межах ширини. */
    fun wrap(text: String, p: Paint, width: Float): List<String> = text.split('\n').flatMap { para ->
        val out = mutableListOf<String>(); var line = ""
        para.split(' ').forEach { w ->
            val t = if (line.isEmpty()) w else "$line $w"
            if (p.measureText(t) <= width) line = t else { if (line.isNotEmpty()) out += line; line = w }
        }
        out += line; out
    }

    fun text(s: String, size: Float = 10.5f, color: Int = DARK, bold: Boolean = false, indent: Float = 0f) {
        val p = paint(size, color, bold)
        wrap(s, p, W - 2 * M - indent).forEach { l -> ensure(size * 1.45f); y += size * 1.15f; c.drawText(l, M + indent, y, p); y += size * 0.3f }
        y += 3
    }

    fun bullet(s: String) {
        ensure(14f)
        c.drawCircle(M + 5, y + 7, 2f, paint(1f, TEAL))
        text(s, indent = 14f)
    }

    /** Заголовок розділу з кольоровою смугою. */
    fun heading(s: String, level: Int = 1) {
        val size = if (level == 1) 15f else 12f
        ensure(size * 3)
        y += if (level == 1) 8 else 4
        if (level == 1) c.drawRect(M, y + 2, M + 4, y + size + 4, paint(1f, TEAL))
        c.drawText(s, M + if (level == 1) 10 else 0, y + size, paint(size, if (level == 1) TEAL else DARK, bold = true))
        y += size + 10
    }

    /**
     * Таблиця: [widths] — частки ширини, [cellColor] — колір тексту комірки (наприклад, рівень фону),
     * чергування фону рядків, заголовок повторюється на новій сторінці.
     */
    fun table(headers: List<String>, rows: List<List<String>>, widths: List<Float>, cellColor: (Int, Int) -> Int? = { _, _ -> null }, size: Float = 9f) {
        val total = W - 2 * M
        val xs = widths.runningFold(M) { acc, w -> acc + w / widths.sum() * total }
        val rh = size * 2f
        fun header() {
            c.drawRect(M, y, W - M, y + rh, paint(1f, TEAL))
            headers.forEachIndexed { i, h -> c.drawText(h, xs[i] + 4, y + rh * 0.66f, paint(size, Color.WHITE, bold = true)) }
            y += rh
        }
        ensure(rh * 2); header()
        rows.forEachIndexed { r, row ->
            if (y + rh > bottom) { newPage(); header() }
            if (r % 2 == 1) c.drawRect(M, y, W - M, y + rh, paint(1f, STRIPE))
            row.forEachIndexed { i, v ->
                val col = cellColor(r, i)
                c.drawText(v, xs[i] + 4, y + rh * 0.66f, paint(size, col ?: DARK, bold = col != null))
            }
            y += rh
        }
        c.drawLine(M, y, W - M, y, Paint().apply { color = TEAL; strokeWidth = 1f })
        y += 8
    }

    /** Лінійний графік з осями, сіткою, легендою і пороговими лініями. */
    fun lineChart(title: String, series: List<Pair<String, List<Double>>>, unit: String, thresholds: List<Pair<Double, Int>> = emptyList(),
                  xLabels: List<String> = emptyList(), height: Float = 170f) {
        ensure(height + 40)
        text(title, 10.5f, bold = true)
        val left = M + 34; val right = W - M; val top = y + 4; val bot = y + height - 22
        val all = series.flatMap { it.second } + thresholds.map { it.first }
        val lo = 0.0; val hi = (all.maxOrNull() ?: 1.0) * 1.12
        val grid = Paint().apply { color = LIGHT; strokeWidth = 0.8f }
        val lab = paint(7.5f, GREY, align = Paint.Align.RIGHT)
        for (i in 0..4) {
            val gy = bot - (bot - top) * i / 4
            c.drawLine(left, gy, right, gy, grid)
            c.drawText(fmt(lo + (hi - lo) * i / 4), left - 4, gy + 3, lab)
        }
        c.drawText(unit, left, top - 2, paint(7.5f, GREY))
        fun py(v: Double) = (bot - (v - lo) / (hi - lo) * (bot - top)).toFloat()
        thresholds.forEach { (v, col) ->
            c.drawLine(left, py(v), right, py(v), Paint().apply { color = col; strokeWidth = 1f; pathEffect = DashPathEffect(floatArrayOf(5f, 4f), 0f) })
        }
        series.forEachIndexed { si, (_, values) ->
            if (values.size < 2) return@forEachIndexed
            val dx = (right - left) / (values.size - 1)
            val path = Path(); values.forEachIndexed { i, v -> if (i == 0) path.moveTo(left, py(v)) else path.lineTo(left + i * dx, py(v)) }
            c.drawPath(path, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = SERIES[si % SERIES.size]; strokeWidth = 1.6f; style = Paint.Style.STROKE })
        }
        if (xLabels.isNotEmpty()) {
            val step = (right - left) / (xLabels.size - 1).coerceAtLeast(1)
            xLabels.forEachIndexed { i, l -> c.drawText(l, left + i * step, bot + 11, paint(7.5f, GREY, align = Paint.Align.CENTER)) }
        }
        var lx = left
        series.forEachIndexed { si, (name, _) ->
            val p = paint(8f)
            c.drawRect(lx, bot + 16, lx + 10, bot + 20, paint(1f, SERIES[si % SERIES.size]))
            c.drawText(name, lx + 14, bot + 21, p); lx += 20 + p.measureText(name)
        }
        y += height + 6
    }

    /** Стовпчикова діаграма з підписами значень. */
    fun barChart(title: String, labels: List<String>, values: List<Double>, unit: String, colors: List<Int>? = null, height: Float = 150f) {
        ensure(height + 40)
        text(title, 10.5f, bold = true)
        val left = M + 34; val right = W - M; val top = y + 8; val bot = y + height - 14
        val hi = (values.maxOrNull() ?: 1.0).coerceAtLeast(1e-6) * 1.15
        c.drawText(unit, left, top - 2, paint(7.5f, GREY))
        c.drawLine(left, bot, right, bot, Paint().apply { color = GREY; strokeWidth = 1f })
        val slot = (right - left) / values.size
        values.forEachIndexed { i, v ->
            val x = left + i * slot + slot * 0.18f
            val h = (v / hi * (bot - top)).toFloat()
            c.drawRoundRect(RectF(x, bot - h, x + slot * 0.64f, bot), 3f, 3f, paint(1f, colors?.get(i) ?: SERIES[i % SERIES.size]))
            c.drawText(fmt(v), x + slot * 0.32f, bot - h - 3, paint(8f, DARK, align = Paint.Align.CENTER))
            c.drawText(labels.getOrElse(i) { "" }, x + slot * 0.32f, bot + 11, paint(8f, GREY, align = Paint.Align.CENTER))
        }
        y += height + 6
    }

    /** Кольорова «картка показника» (у ряд по кілька). */
    fun kpis(items: List<Triple<String, String, Int>>) {
        ensure(52f)
        val w = (W - 2 * M - (items.size - 1) * 8) / items.size
        items.forEachIndexed { i, (label, value, col) ->
            val x = M + i * (w + 8)
            c.drawRoundRect(RectF(x, y, x + w, y + 44), 6f, 6f, paint(1f, LIGHT))
            c.drawRect(x, y, x + 3, y + 44, paint(1f, col))
            c.drawText(label, x + 9, y + 14, paint(8f, GREY))
            c.drawText(value, x + 9, y + 34, paint(14f, col, bold = true))
        }
        y += 54
    }

    /** Титульний блок сторінки. */
    fun titleBlock(title: String, subtitle: String) {
        c.drawRect(0f, 0f, W, 6f, paint(1f, TEAL))
        y = M + 6
        text("АЕС-МОНІТОР · ВАРІАНТ 4", 8.5f, TEAL, bold = true)
        text(title, 19f, DARK, bold = true)
        text(subtitle, 10f, GREY)
        space(4f)
    }

    fun drawOnCanvas(block: (Canvas) -> Unit) = block(c)

    private fun fmt(v: Double) = when {
        v >= 100 -> "%.0f".format(Locale.US, v)
        v >= 10 -> "%.1f".format(Locale.US, v)
        else -> "%.2f".format(Locale.US, v)
    }
}

/**
 * Генератор звіту: формує зміст залежно від виду звіту і параметрів користувача.
 * Два проходи: спочатку CountingSink рахує сторінки (для «Сторінка N з M» і змісту),
 * потім той самий код малює в реальний приймач.
 */
object ReportRenderer {
    data class Result(val pages: Int, val sectionPages: Map<Section, Int>)

    fun render(spec: ReportSpec, sink: PageSink, onPage: (Int) -> Unit = {}): Result {
        val data = ReportData(spec)
        val first = draw(spec, data, CountingSink(), null, emptyMap()) {}
        return draw(spec, data, sink, first.pages, first.sectionPages, onPage)
    }

    private fun draw(spec: ReportSpec, d: ReportData, sink: PageSink, total: Int?, toc: Map<Section, Int>, onPage: (Int) -> Unit): Result {
        val w = DocWriter(sink, "${spec.title} · сформовано ${NppTime.dateTime(spec.createdAt)}", total)
        val sections = mutableMapOf<Section, Int>()
        w.newPage(); onPage(0)
        val period = "${NppTime.dateTime(d.from)} — ${NppTime.dateTime(spec.createdAt)}"
        when (spec.kind) {
            ReportKind.BASIC -> {
                w.titleBlock(spec.title, "Період: $period · ${spec.author}")
                w.text("Звіт містить основні показники енергоблоків станції на момент формування. Потужність — електрична потужність на " +
                    "клемах генератора, навантаження — відношення до номінальної потужності 1000 МВт.")
                w.heading("Стан енергоблоків"); unitsTable(w, d)
                w.text("Сумарна потужність станції: %.0f МВт. У роботі блоків: %d з %d.".format(Locale.US, d.totalPowerMw,
                    d.units.count { it.status != UnitStatus.OUTAGE }, d.units.size))
                w.heading("Радіаційний фон"); w.text(radiationSummary(d))
            }
            ReportKind.MEDIUM -> {
                w.titleBlock(spec.title, "Період: $period · ${spec.author}")
                kpiRow(w, d)
                w.heading("Стан енергоблоків"); unitsTable(w, d)
                w.barChart("Діаграма 1. Потужність енергоблоків, МВт", d.units.map { "Блок ${it.unit.number}" }, d.units.map { it.powerMw }, "МВт",
                    d.units.map { if (it.status == UnitStatus.OUTAGE) DocWriter.GREY else if (it.status == UnitStatus.REDUCED) DocWriter.ELEVATED else DocWriter.TEAL })
                w.heading("Радіаційна обстановка"); postsTable(w, d)
                doseChart(w, d, spec, "Графік 1. Потужність дози на постах ПРК")
            }
            ReportKind.ADVANCED -> {
                w.titleBlock(spec.title, "Багатосторінковий звіт для керівництва станції")
                w.table(listOf("Параметр", "Значення"), listOf(
                    listOf("Період", period), listOf("Тривалість", "${spec.days} діб (${d.hours} год вимірів)"),
                    listOf("Енергоблоки", spec.units.sorted().joinToString(", ") { "№$it" }), listOf("Склав", spec.author),
                    listOf("Розділів", "${spec.sections.size}"), listOf("Постів ПРК", "${d.posts.size}")), listOf(1f, 2.4f), size = 9.5f)
                if (spec.comment.isNotBlank()) { w.heading("Примітка автора", 2); w.text(spec.comment) }
                w.heading("Зміст", 2)
                Section.entries.filter { it in spec.sections }.forEachIndexed { i, s ->
                    w.text("${i + 1}. ${s.title}" + (toc[s]?.let { " ........ с. ${it + 1}" } ?: ""), 10.5f)
                }
                Section.entries.filter { it in spec.sections }.forEachIndexed { i, s ->
                    w.newPage(); onPage(w.page); sections[s] = w.page
                    w.heading("${i + 1}. ${s.title}")
                    when (s) {
                        Section.SUMMARY -> {
                            kpiRow(w, d)
                            w.text("За період вироблено %.1f ГВт·год електроенергії. Сумарна поточна потужність — %.0f МВт.".format(Locale.US, d.energyGwh, d.totalPowerMw))
                            w.text(radiationSummary(d))
                            d.units.filter { it.status != UnitStatus.RUNNING }.forEach { w.bullet("${it.unit.name}: ${it.status.title.lowercase()}.") }
                        }
                        Section.UNITS -> {
                            unitsTable(w, d)
                            w.barChart("Потужність енергоблоків, МВт", d.units.map { "Блок ${it.unit.number}" }, d.units.map { it.powerMw }, "МВт")
                            w.text("Температура теплоносія і тиск першого контуру — у межах експлуатаційних значень для блоків у роботі.", 9.5f, DocWriter.GREY)
                        }
                        Section.RADIATION -> {
                            postsTable(w, d)
                            w.text("Накопичена доза за період на кожному посту розрахована інтегруванням погодинних вимірів (метод трапецій).", 9.5f, DocWriter.GREY)
                            w.table(listOf("Пост", "Доза за період, мкЗв", "≈ мкР/год (сер.)"), d.posts.map {
                                listOf(it.post.name, "%.2f".format(Locale.US, it.dose), "%.0f".format(Locale.US, RadiationAnalyzer.toMicroRoentgen(it.stats.average)))
                            }, listOf(2.2f, 1.2f, 1.1f))
                        }
                        Section.CHARTS -> {
                            doseChart(w, d, spec, "Графік 1. Потужність дози, мкЗв/год")
                            w.lineChart("Графік 2. Електрична потужність блоків, МВт", d.powerSeries.map { (n, v) -> "Блок $n" to daily(v) }, "МВт", xLabels = dayLabels(d, spec))
                            w.barChart("Діаграма 3. Виробіток за період, ГВт·год", d.powerSeries.keys.map { "Блок $it" }, d.powerSeries.values.map { it.sum() / 1000 }, "ГВт·год")
                        }
                        Section.CONCLUSIONS -> conclusions(w, d, spec)
                    }
                }
            }
            ReportKind.UNIT -> {
                val st = d.units.firstOrNull() ?: return Result(w.finish(), sections)
                val post = "P${st.unit.number}"
                val dose = d.series(post)
                w.titleBlock("Звіт: ${st.unit.name}", "Період: $period · ${spec.author}")
                w.text("Звіт описує роботу енергоблока №${st.unit.number} (ВВЕР-1000) і радіаційний фон на посту ${NppCatalog.post(post)?.name}. " +
                    "Дані — погодинні виміри; у таблиці наведено зрізи кожні 6 годин.")
                w.kpis(listOf(
                    Triple("Стан", st.status.title.take(14), if (st.status == UnitStatus.RUNNING) DocWriter.NORMAL else DocWriter.ELEVATED),
                    Triple("Потужність", "%.0f МВт".format(Locale.US, st.powerMw), DocWriter.TEAL),
                    Triple("Сер. доза", "%.3f".format(Locale.US, dose.average()), DocWriter.levelColor(RadiationLevel.of(dose.average()))),
                    Triple("Виробіток", "%.1f ГВт·год".format(Locale.US, d.energyGwh), DocWriter.TEAL)))
                w.heading("Технологічні показники", 2)
                w.table(listOf("Показник", "Значення"), listOf(
                    listOf("Стан", st.status.title), listOf("Потужність", "%.1f МВт (%.0f%% номіналу)".format(Locale.US, st.powerMw, st.loadPercent)),
                    listOf("Температура теплоносія", "%.1f °C".format(Locale.US, st.coolantTempC)), listOf("Тиск 1 контуру", "%.1f МПа".format(Locale.US, st.pressureMpa))),
                    listOf(1.4f, 2f))
                w.lineChart("Графік 1. Електрична потужність, МВт", listOf("Блок ${st.unit.number}" to daily(d.powerSeries.getValue(st.unit.number))), "МВт", xLabels = dayLabels(d, spec), height = 140f)
                w.lineChart("Графік 2. Потужність дози, мкЗв/год", listOf(NppCatalog.post(post)!!.name to dose), "мкЗв/год",
                    listOf(RadiationNorms.ELEVATED_FROM to DocWriter.ELEVATED), xLabels = dayLabels(d, spec), height = 140f)
                w.barChart("Діаграма 3. Добовий виробіток, ГВт·год", dayLabels(d, spec).drop(1), d.powerSeries.getValue(st.unit.number).chunked(24).map { it.sum() / 1000 }, "ГВт·год", height = 130f)
                w.heading("Погодинні зрізи", 2)
                val power = d.powerSeries.getValue(st.unit.number)
                w.table(listOf("Час", "Потужність, МВт", "Доза, мкЗв/год", "Рівень"), (0 until d.hours step 6).map { h ->
                    val v = dose[h]
                    listOf(NppTime.dateTime(d.from + h * NppTime.HOUR), "%.1f".format(Locale.US, power[h]), "%.3f".format(Locale.US, v), RadiationLevel.of(v).title)
                }, listOf(1.4f, 1.1f, 1.1f, 1f), cellColor = { r, c -> if (c == 3) DocWriter.levelColor(RadiationLevel.of(dose[r * 6])) else null })
                w.heading("Висновок", 2)
                w.text("Фон на посту блока — ${RadiationLevel.of(dose.max()).title.lowercase()} (максимум %.3f мкЗв/год), тенденція: %s. ".format(Locale.US, dose.max(), RadiationAnalyzer.trend(dose).title.lowercase()) +
                    if (st.status == UnitStatus.OUTAGE) "Блок перебуває в ППР, виробітку немає." else "Блок працює стабільно.")
            }
        }
        return Result(w.finish(), sections)
    }

    private fun kpiRow(w: DocWriter, d: ReportData) {
        val mx = d.maxPost
        w.kpis(listOf(
            Triple("Потужність станції", "%.0f МВт".format(Locale.US, d.totalPowerMw), DocWriter.TEAL),
            Triple("Виробіток", "%.1f ГВт·год".format(Locale.US, d.energyGwh), DocWriter.TEAL),
            Triple("Макс. доза", "%.3f".format(Locale.US, mx?.stats?.max ?: 0.0), DocWriter.levelColor(mx?.stats?.maxLevel ?: RadiationLevel.NORMAL)),
            Triple("Блоків у роботі", "${d.units.count { it.status != UnitStatus.OUTAGE }} / ${d.units.size}", DocWriter.NORMAL)))
    }

    private fun unitsTable(w: DocWriter, d: ReportData) = w.table(
        listOf("Блок", "Стан", "P, МВт", "Навант.", "T, °C", "p, МПа"),
        d.units.map { listOf("№${it.unit.number}", it.status.title.replace("Планово-попереджувальний ремонт", "ППР"), "%.1f".format(Locale.US, it.powerMw),
            "%.0f%%".format(Locale.US, it.loadPercent), "%.1f".format(Locale.US, it.coolantTempC), "%.1f".format(Locale.US, it.pressureMpa)) },
        listOf(0.7f, 1.9f, 0.9f, 0.9f, 0.8f, 0.8f),
        cellColor = { r, c -> if (c == 1) when (d.units[r].status) { UnitStatus.RUNNING -> DocWriter.NORMAL; UnitStatus.REDUCED -> DocWriter.ELEVATED; else -> DocWriter.GREY } else null })

    private fun postsTable(w: DocWriter, d: ReportData) = w.table(
        listOf("Пост ПРК", "Сер.", "Мін.", "Макс.", "Рівень", "Тенденція"),
        d.posts.map { listOf(it.post.name, f3(it.stats.average), f3(it.stats.min), f3(it.stats.max), it.stats.maxLevel.title, "${it.trend.title} ${it.trend.arrow}") },
        listOf(2.3f, 0.7f, 0.7f, 0.7f, 1.1f, 1.2f), size = 8.5f,
        cellColor = { r, c -> if (c == 4 || c == 3) DocWriter.levelColor(d.posts[r].stats.maxLevel) else null })

    private fun doseChart(w: DocWriter, d: ReportData, spec: ReportSpec, title: String) {
        val ids = listOf("S1", "P1", "Z1", "T1")
        w.lineChart(title, ids.map { NppCatalog.post(it)!!.name.substringAfter(' ') to d.series(it) }, "мкЗв/год",
            listOf(RadiationNorms.ELEVATED_FROM to DocWriter.ELEVATED, RadiationNorms.ALARM_FROM to DocWriter.ALARM), xLabels = dayLabels(d, spec))
    }

    private fun conclusions(w: DocWriter, d: ReportData, spec: ReportSpec) {
        val mx = d.maxPost
        if (mx != null) w.bullet("Найвищий рівень зафіксовано на посту «${mx.post.name}»: %.3f мкЗв/год (${mx.stats.maxLevel.title.lowercase()}).".format(Locale.US, mx.stats.max))
        val elevated = d.posts.filter { it.stats.maxLevel != RadiationLevel.NORMAL }
        if (elevated.isEmpty()) w.bullet("На всіх постах фон у межах норми (до ${RadiationNorms.ELEVATED_FROM} мкЗв/год).")
        else w.bullet("Підвищення фону: ${elevated.joinToString { it.post.name }}. Рекомендовано перевірку переносним дозиметром і аналіз причин.")
        val rising = d.posts.filter { it.trend == RadiationAnalyzer.Trend.RISING }
        w.bullet(if (rising.isEmpty()) "Тенденції до зростання фону не виявлено." else "Тенденція до зростання: ${rising.joinToString { it.post.name }}.")
        d.units.filter { it.status == UnitStatus.OUTAGE }.forEach { w.bullet("${it.unit.name} у ППР — контроль фону в приміщеннях блока під час ремонту.") }
        w.bullet("Виробіток станції за ${spec.days} діб: %.1f ГВт·год.".format(Locale.US, d.energyGwh))
        if (spec.comment.isNotBlank()) { w.heading("Коментар", 2); w.text(spec.comment) }
        w.space(16f); w.text("Склав: ${spec.author}", 10f, DocWriter.GREY)
    }

    private fun radiationSummary(d: ReportData): String {
        val mx = d.maxPost ?: return "Немає даних вимірювань."
        val avg = d.posts.map { it.stats.average }.average()
        return "Середня потужність дози на %d постах ПРК — %.3f мкЗв/год, максимальна — %.3f мкЗв/год (%s, %s).".format(Locale.US,
            d.posts.size, avg, mx.stats.max, mx.post.name, mx.stats.maxLevel.title.lowercase())
    }

    /** Добові середні — для наочних графіків за довгий період. */
    private fun daily(v: List<Double>) = if (v.size <= 48) v else v.chunked(6).map { it.average() }
    private fun dayLabels(d: ReportData, spec: ReportSpec): List<String> {
        val step = if (spec.days > 10) 5 else 1
        return (0..spec.days step step).map { NppTime.date(d.from + it * NppTime.DAY) }
    }
    private fun f3(v: Double) = "%.3f".format(Locale.US, v)
}
