package ua.kpi.rgr.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import ua.kpi.rgr.ui.theme.LevelAlarm
import ua.kpi.rgr.ui.theme.LevelElevated
import ua.kpi.rgr.ui.theme.LevelNormal
import ua.kpi.rgr.domain.RadiationLevel
import ua.kpi.rgr.domain.RadiationNorms
import kotlin.math.ln

/** Колір рівня радіаційного фону. */
fun RadiationLevel.color(): Color = when (this) {
    RadiationLevel.NORMAL -> LevelNormal
    RadiationLevel.ELEVATED -> LevelElevated
    RadiationLevel.ALARM -> LevelAlarm
}

/** Невелика «пігулка» з назвою рівня. */
@Composable
fun LevelChip(level: RadiationLevel, modifier: Modifier = Modifier) {
    val c by animateColorAsState(level.color(), tween(500), label = "chip")
    Box(modifier.background(c, RoundedCornerShape(50)).padding(horizontal = 10.dp, vertical = 3.dp)) {
        Text(level.title, color = Color.White, style = MaterialTheme.typography.labelMedium)
    }
}

/**
 * Логарифмічна шкала потужності дози: 0.05 … 10 мкЗв/год → 0 … 1.
 * Логарифм потрібен, бо фон (0.1) і тривога (1.2+) відрізняються на порядок.
 */
fun doseFraction(dose: Double): Float {
    val lo = ln(0.05); val hi = ln(10.0)
    return ((ln(dose.coerceIn(0.05, 10.0)) - lo) / (hi - lo)).toFloat()
}

/**
 * Анімована шкала дозиметра (створена в ПЗ21 і винесена в спільний модуль для ПЗ27).
 * Кут стрілки — animateFloatAsState з пружиною, колір — animateColorAsState,
 * зони норма/підвищений/небезпечний намальовано на Canvas.
 */
@Composable
fun DoseGauge(dose: Double, modifier: Modifier = Modifier, size: Dp = 220.dp, accent: Color? = null) {
    val fraction by animateFloatAsState(doseFraction(dose), spring(dampingRatio = 0.55f, stiffness = Spring.StiffnessLow), label = "dose")
    val level = RadiationLevel.of(dose)
    val color by animateColorAsState(accent ?: level.color(), tween(600), label = "doseColor")
    val track = MaterialTheme.colorScheme.surfaceVariant
    val onSurface = MaterialTheme.colorScheme.onSurface
    Box(modifier.size(size), contentAlignment = Alignment.Center) {
        Canvas(Modifier.size(size)) {
            val stroke = this.size.minDimension * 0.08f
            val inset = stroke / 2 + 4
            val arcSize = Size(this.size.width - inset * 2, this.size.height - inset * 2)
            val tl = Offset(inset, inset)
            val start = 150f; val sweep = 240f
            drawArc(track, start, sweep, false, tl, arcSize, style = Stroke(stroke, cap = StrokeCap.Round))
            // Зони шкали: тонка смуга по зовнішньому краю
            val e = doseFraction(RadiationNorms.ELEVATED_FROM); val a = doseFraction(RadiationNorms.ALARM_FROM)
            val zoneInset = inset - stroke * 0.7f
            val zs = Size(this.size.width - zoneInset * 2, this.size.height - zoneInset * 2)
            val zt = Offset(zoneInset, zoneInset)
            drawArc(LevelNormal, start, sweep * e, false, zt, zs, style = Stroke(stroke * 0.22f))
            drawArc(LevelElevated, start + sweep * e, sweep * (a - e), false, zt, zs, style = Stroke(stroke * 0.22f))
            drawArc(LevelAlarm, start + sweep * a, sweep * (1 - a), false, zt, zs, style = Stroke(stroke * 0.22f))
            drawArc(color, start, sweep * fraction, false, tl, arcSize, style = Stroke(stroke, cap = StrokeCap.Round))
            // Стрілка
            val angle = Math.toRadians((start + sweep * fraction).toDouble())
            val c = center; val r = arcSize.width / 2 - stroke * 1.3f
            drawLine(onSurface, c, Offset(c.x + (r * kotlin.math.cos(angle)).toFloat(), c.y + (r * kotlin.math.sin(angle)).toFloat()), strokeWidth = stroke * 0.25f, cap = StrokeCap.Round)
            drawCircle(onSurface, stroke * 0.35f, c)
        }
        Column(Modifier.padding(top = size * 0.42f), horizontalAlignment = Alignment.CenterHorizontally) {
            Text("%.3f".format(java.util.Locale.US, dose), fontSize = (size.value / 8).sp, fontWeight = FontWeight.Bold, color = color)
            Text("мкЗв/год", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

/**
 * Простий лінійний графік на Canvas з пороговими лініями (пунктир).
 * @param thresholds пари «значення → колір»
 * @param highlight індекс точки, яку треба виділити (або -1)
 */
@Composable
fun SimpleLineChart(
    values: List<Double>,
    modifier: Modifier = Modifier,
    color: Color = MaterialTheme.colorScheme.primary,
    thresholds: List<Pair<Double, Color>> = emptyList(),
    minY: Double? = 0.0,
    maxY: Double? = null,
    highlight: Int = -1,
    height: Dp = 150.dp,
    fill: Boolean = true
) {
    val grid = MaterialTheme.colorScheme.outlineVariant
    Canvas(modifier.fillMaxWidth().height(height)) {
        if (values.size < 2) return@Canvas
        val lo = minY ?: values.min()
        val hi = maxOf(maxY ?: values.max(), thresholds.maxOfOrNull { it.first } ?: Double.MIN_VALUE, lo + 1e-6) * if (maxY == null) 1.1 else 1.0
        fun y(v: Double) = (this.size.height * (1 - (v - lo) / (hi - lo))).toFloat()
        val dx = this.size.width / (values.size - 1)
        for (i in 1..3) {
            val gy = this.size.height * i / 4
            drawLine(grid, Offset(0f, gy), Offset(this.size.width, gy), strokeWidth = 1f)
        }
        val path = Path()
        values.forEachIndexed { i, v -> if (i == 0) path.moveTo(0f, y(v)) else path.lineTo(i * dx, y(v)) }
        if (fill) {
            val area = Path().apply { addPath(path); lineTo(this@Canvas.size.width, this@Canvas.size.height); lineTo(0f, this@Canvas.size.height); close() }
            drawPath(area, color.copy(alpha = 0.14f))
        }
        drawPath(path, color, style = Stroke(width = 2.5.dp.toPx(), cap = StrokeCap.Round))
        thresholds.forEach { (v, c) ->
            if (v in lo..hi) drawLine(c, Offset(0f, y(v)), Offset(this.size.width, y(v)), strokeWidth = 1.5.dp.toPx(),
                pathEffect = PathEffect.dashPathEffect(floatArrayOf(12f, 8f)))
        }
        if (highlight in values.indices) {
            val p = Offset(highlight * dx, y(values[highlight]))
            drawLine(color.copy(alpha = 0.5f), Offset(p.x, 0f), Offset(p.x, this.size.height), strokeWidth = 1.dp.toPx())
            drawCircle(Color.White, 6.dp.toPx(), p); drawCircle(color, 4.dp.toPx(), p)
        }
    }
}
