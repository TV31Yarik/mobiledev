package ua.kpi.practical_2.composables

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp

/**
 * Візуалізація даних: графік залежності потужності турбіни від швидкості вітру P(v).
 * Малюється на Canvas: осі, лінія графіка та точка поточної швидкості.
 *
 * @param points пари (швидкість, потужність)
 * @param currentSpeed швидкість, яку треба виділити на графіку
 */
@Composable
fun PowerChart(points: List<Pair<Float, Float>>, currentSpeed: Float, modifier: Modifier = Modifier) {
    val lineColor = MaterialTheme.colorScheme.primary
    val axisColor = MaterialTheme.colorScheme.onSurface
    val pointColor = MaterialTheme.colorScheme.secondary

    Canvas(modifier = modifier.fillMaxWidth().height(180.dp)) {
        if (points.isEmpty()) return@Canvas
        val maxX = points.maxOf { it.first }.coerceAtLeast(1f)
        val maxY = points.maxOf { it.second }.coerceAtLeast(1f)
        val pad = 24f
        val w = size.width - 2 * pad
        val h = size.height - 2 * pad

        // Перетворення значень у координати Canvas (вісь Y спрямована вниз)
        fun toOffset(x: Float, y: Float) = Offset(pad + x / maxX * w, pad + h - y / maxY * h)

        // Осі координат
        drawLine(axisColor, Offset(pad, pad), Offset(pad, pad + h), strokeWidth = 2f)
        drawLine(axisColor, Offset(pad, pad + h), Offset(pad + w, pad + h), strokeWidth = 2f)

        // Лінія графіка
        val path = Path()
        points.forEachIndexed { i, (x, y) ->
            val o = toOffset(x, y)
            if (i == 0) path.moveTo(o.x, o.y) else path.lineTo(o.x, o.y)
        }
        drawPath(path, lineColor, style = Stroke(width = 4f))

        // Поточна точка
        val current = points.minByOrNull { kotlin.math.abs(it.first - currentSpeed) }
        if (current != null) drawCircle(pointColor, radius = 9f, center = toOffset(current.first, current.second))
    }
}
