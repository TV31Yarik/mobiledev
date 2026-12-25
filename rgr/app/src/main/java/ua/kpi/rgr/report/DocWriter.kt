package ua.kpi.rgr.report

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.DashPathEffect
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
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
        fun levelColor(l: ua.kpi.rgr.domain.RadiationLevel) = when (l) { ua.kpi.rgr.domain.RadiationLevel.NORMAL -> NORMAL; ua.kpi.rgr.domain.RadiationLevel.ELEVATED -> ELEVATED; ua.kpi.rgr.domain.RadiationLevel.ALARM -> ALARM }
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
        text("РАДІАЦІЙНИЙ МОНІТОРИНГ АЕС · ЗВІТ ЗМІНИ", 8.5f, TEAL, bold = true)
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

