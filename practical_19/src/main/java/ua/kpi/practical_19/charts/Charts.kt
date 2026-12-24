package ua.kpi.practical_19.charts

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.roundToInt

/*
 * Власна бібліотека графіків на Compose Canvas.
 * Спільні принципи: дані — лише параметри (stateless), вибір точки й масштаб
 * передаються ззовні (state hoisting), тож графік «реактивно» перемальовується при зміні даних.
 */

/** Налаштування вигляду графіка. */
data class ChartStyle(
    val lineColor: Color = Color(0xFF1565C0),
    val barColor: Color = Color(0xFF81C784),
    val selectedColor: Color = Color(0xFFEF6C00),
    val gridColor: Color = Color(0x22000000),
    val textColor: Color = Color(0xFF455A64)
)

private const val LEFT = 90f    // відступ під підписи осі Y
private const val BOTTOM = 40f  // відступ під підписи осі X

/** Сітка й підписи осі Y. */
private fun DrawScope.axes(tm: TextMeasurer, max: Double, style: ChartStyle, unit: String) {
    val h = size.height - BOTTOM
    for (i in 0..4) {
        val y = h - h * i / 4
        drawLine(style.gridColor, Offset(LEFT, y), Offset(size.width, y))
        val v = max * i / 4
        drawText(tm, if (v >= 1000) "%.1fk".format(v / 1000) else "%.0f".format(v), Offset(4f, y - 14f), TextStyle(fontSize = 9.sp, color = style.textColor))
    }
    drawText(tm, unit, Offset(4f, -2f), TextStyle(fontSize = 9.sp, color = style.textColor))
}

/** Підказка (tooltip) біля вибраної точки. */
private fun DrawScope.tooltip(tm: TextMeasurer, at: Offset, text: String, style: ChartStyle) {
    val layout = tm.measure(text, TextStyle(fontSize = 11.sp, color = Color.White))
    val w = layout.size.width + 20f
    val hgt = layout.size.height + 12f
    val x = (at.x - w / 2).coerceIn(0f, size.width - w)
    val y = (at.y - hgt - 14f).coerceAtLeast(0f)
    drawRoundRect(style.selectedColor, Offset(x, y), Size(w, hgt), CornerRadius(10f))
    drawText(layout, topLeft = Offset(x + 10f, y + 6f))
}

/**
 * Масштаб і зсув по осі X: zoom ≥ 1 показує частину ряду, offset — початок вікна (0..1).
 * Повертає індекси видимих точок.
 */
fun visibleRange(count: Int, zoom: Float, offset: Float): IntRange {
    if (count == 0) return IntRange.EMPTY
    val visible = (count / zoom).roundToInt().coerceIn(2.coerceAtMost(count), count)
    val start = ((count - visible) * offset).roundToInt().coerceIn(0, count - visible)
    return start until start + visible
}

/**
 * Лінійний графік з підказкою при натисканні і масштабуванням жестом «щипок» (pinch).
 * @param selected індекс вибраної точки (null — немає)
 * @param onZoom (новий zoom, новий offset) — викликається при жестах
 */
@Composable
fun LineChart(
    labels: List<String>,
    values: List<Double>,
    modifier: Modifier = Modifier,
    height: Dp = 200.dp,
    unit: String = "кВт·год",
    selected: Int? = null,
    onSelect: (Int?) -> Unit = {},
    zoom: Float = 1f,
    offset: Float = 0f,
    onZoom: ((Float, Float) -> Unit)? = null,
    average: Double? = null,
    style: ChartStyle = ChartStyle()
) {
    val tm = rememberTextMeasurer()
    val range = visibleRange(values.size, zoom, offset)
    val shown = range.map { values[it] }
    val max = (values.maxOrNull() ?: 1.0).coerceAtLeast(1.0) * 1.1
    var gestures = modifier.fillMaxWidth().height(height).pointerInput(values.size, zoom, offset) {
        detectTapGestures { p ->
            if (shown.isEmpty()) return@detectTapGestures
            val step = (size.width - LEFT) / (shown.size - 1).coerceAtLeast(1)
            val i = ((p.x - LEFT) / step).roundToInt().coerceIn(0, shown.size - 1)
            onSelect(range.first + i)
        }
    }
    if (onZoom != null) gestures = gestures.pointerInput(values.size) {
        detectTransformGestures { _, pan, gestureZoom, _ ->
            val z = (zoom * gestureZoom).coerceIn(1f, 8f)
            onZoom(z, (offset - pan.x / size.width / z).coerceIn(0f, 1f))
        }
    }
    Canvas(gestures) {
        axes(tm, max, style, unit)
        if (shown.size < 2) return@Canvas
        val h = size.height - BOTTOM
        val step = (size.width - LEFT) / (shown.size - 1)
        fun pt(i: Int) = Offset(LEFT + i * step, (h - shown[i] / max * h).toFloat())
        // Заливка під лінією та сама лінія
        val path = Path().apply { shown.indices.forEach { i -> if (i == 0) moveTo(pt(i).x, pt(i).y) else lineTo(pt(i).x, pt(i).y) } }
        val fill = Path().apply { addPath(path); lineTo(pt(shown.size - 1).x, h); lineTo(LEFT, h); close() }
        drawPath(fill, style.lineColor.copy(alpha = 0.12f))
        drawPath(path, style.lineColor, style = Stroke(4f))
        average?.let {
            val y = (h - it / max * h).toFloat()
            drawLine(Color(0xFF2E7D32), Offset(LEFT, y), Offset(size.width, y), 2f, pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 8f)))
        }
        // Підписи осі X (не більше 6)
        val every = (shown.size / 6).coerceAtLeast(1)
        shown.indices.filter { it % every == 0 }.forEach { i ->
            drawText(tm, labels[range.first + i], Offset(pt(i).x - 14f, h + 6f), TextStyle(fontSize = 9.sp, color = style.textColor))
        }
        selected?.takeIf { it in range }?.let { sel ->
            val p = pt(sel - range.first)
            drawLine(style.selectedColor, Offset(p.x, 0f), Offset(p.x, h), 2f)
            drawCircle(Color.White, 9f, p); drawCircle(style.selectedColor, 6f, p)
            tooltip(tm, p, "${labels[sel]}: %.1f $unit".format(values[sel]), style)
        }
    }
}

/**
 * Стовпчиковий графік з підказкою при натисканні на стовпчик.
 * @param line необов'язкова лінія поверх стовпчиків (для комбінованого графіка)
 */
@Composable
fun BarChart(
    labels: List<String>,
    values: List<Double>,
    modifier: Modifier = Modifier,
    height: Dp = 200.dp,
    unit: String = "кВт·год",
    selected: Int? = null,
    onSelect: (Int?) -> Unit = {},
    line: List<Double>? = null,
    details: (Int) -> String = { "${labels[it]}: %.1f $unit".format(values[it]) },
    style: ChartStyle = ChartStyle()
) {
    val tm = rememberTextMeasurer()
    val max = ((values + line.orEmpty()).maxOrNull() ?: 1.0).coerceAtLeast(1.0) * 1.15
    Canvas(modifier.fillMaxWidth().height(height).pointerInput(values.size) {
        detectTapGestures { p ->
            val slot = (size.width - LEFT) / values.size.coerceAtLeast(1)
            val i = ((p.x - LEFT) / slot).toInt()
            onSelect(if (i in values.indices) i else null)
        }
    }) {
        axes(tm, max, style, unit)
        if (values.isEmpty()) return@Canvas
        val h = size.height - BOTTOM
        val slot = (size.width - LEFT) / values.size
        val barW = slot * 0.62f
        values.forEachIndexed { i, v ->
            val bh = (v / max * h).toFloat()
            val x = LEFT + i * slot + (slot - barW) / 2
            drawRoundRect(if (i == selected) style.selectedColor else style.barColor, Offset(x, h - bh), Size(barW, bh), CornerRadius(6f))
            val every = (values.size / 8).coerceAtLeast(1)
            if (i % every == 0) drawText(tm, labels[i], Offset(x, h + 6f), TextStyle(fontSize = 9.sp, color = style.textColor))
        }
        line?.takeIf { it.size == values.size && it.size > 1 }?.let { l ->
            val path = Path()
            l.forEachIndexed { i, v ->
                val p = Offset(LEFT + i * slot + slot / 2, (h - v / max * h).toFloat())
                if (i == 0) path.moveTo(p.x, p.y) else path.lineTo(p.x, p.y)
                drawCircle(style.lineColor, 4f, p)
            }
            drawPath(path, style.lineColor, style = Stroke(3f))
        }
        selected?.takeIf { it in values.indices }?.let { sel ->
            val at = Offset(LEFT + sel * slot + slot / 2, (h - values[sel] / max * h).toFloat())
            tooltip(tm, at, details(sel), style)
        }
    }
}
