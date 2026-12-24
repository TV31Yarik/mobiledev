package ua.kpi.sensors

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/** Ряд значень для графіка. */
data class ChartSeries(val values: List<Float>, val color: Color)

/**
 * Графік реального часу на Canvas: кілька рядів, автоматичний масштаб за Y,
 * необов'язкова горизонтальна лінія порогу (пунктир).
 */
@Composable
fun LiveLineChart(series: List<ChartSeries>, modifier: Modifier = Modifier, height: Dp = 120.dp, threshold: Float? = null) {
    Canvas(modifier.fillMaxWidth().height(height)) {
        val all = series.flatMap { it.values }.filter { it.isFinite() } + listOfNotNull(threshold)
        if (all.isEmpty()) return@Canvas
        var min = all.min(); var max = all.max()
        if (max - min < 1e-3f) { max += 1f; min -= 1f }
        val pad = (max - min) * 0.1f
        min -= pad; max += pad
        fun y(v: Float) = size.height - (v - min) / (max - min) * size.height
        drawLine(Color.LightGray, Offset(0f, size.height), Offset(size.width, size.height))
        threshold?.let {
            drawLine(Color(0xFFC62828), Offset(0f, y(it)), Offset(size.width, y(it)), strokeWidth = 2f,
                pathEffect = PathEffect.dashPathEffect(floatArrayOf(12f, 8f)))
        }
        series.forEach { s ->
            if (s.values.size < 2) return@forEach
            val step = size.width / (s.values.size - 1)
            val path = Path()
            var started = false
            s.values.forEachIndexed { i, v ->
                if (!v.isFinite()) { started = false; return@forEachIndexed } // розрив на некоректних значеннях
                if (!started) { path.moveTo(i * step, y(v)); started = true } else path.lineTo(i * step, y(v))
            }
            drawPath(path, s.color, style = Stroke(3f))
        }
    }
}
