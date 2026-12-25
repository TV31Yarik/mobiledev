package ua.kpi.rgr.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import ua.kpi.rgr.domain.DoseReading
import ua.kpi.rgr.domain.RadiationAnalyzer
import ua.kpi.rgr.domain.RadiationNorms
import ua.kpi.rgr.domain.Time
import ua.kpi.rgr.ui.theme.LevelAlarm
import ua.kpi.rgr.ui.theme.LevelElevated

/**
 * Графік потужності дози: фактичні виміри (суцільна лінія з заливкою) і прогноз (пунктир),
 * порогові лінії рівнів, підписи часу, підказка зі значенням при натисканні на точку.
 */
@Composable
fun ForecastChart(history: List<DoseReading>, forecast: List<Double>, modifier: Modifier = Modifier, height: Dp = 180.dp, color: Color = MaterialTheme.colorScheme.primary) {
    var tapped by remember(history.size) { mutableIntStateOf(-1) }
    val grid = MaterialTheme.colorScheme.outlineVariant
    val label = MaterialTheme.colorScheme.onSurfaceVariant
    val values = history.map { it.doseRate }
    Column(modifier) {
        if (values.size < 2) { Text("Недостатньо даних для графіка", style = MaterialTheme.typography.bodySmall); return@Column }
        val all = values + forecast
        val hi = maxOf(all.max(), RadiationNorms.ELEVATED_FROM) * 1.15
        val n = values.size + forecast.size
        Canvas(Modifier.fillMaxWidth().height(height).pointerInput(n) {
            detectTapGestures { o -> tapped = ((o.x / size.width) * (n - 1)).toInt().coerceIn(0, values.size - 1) }
        }) {
            fun x(i: Int) = size.width * i / (n - 1)
            fun y(v: Double) = (size.height * (1 - v / hi)).toFloat()
            for (k in 1..3) drawLine(grid, Offset(0f, size.height * k / 4), Offset(size.width, size.height * k / 4), 1f)
            listOf(RadiationNorms.ELEVATED_FROM to LevelElevated, RadiationNorms.ALARM_FROM to LevelAlarm).filter { it.first < hi }.forEach { (v, c) ->
                drawLine(c, Offset(0f, y(v)), Offset(size.width, y(v)), 1.5.dp.toPx(), pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 8f)))
            }
            val p = Path(); values.forEachIndexed { i, v -> if (i == 0) p.moveTo(x(i), y(v)) else p.lineTo(x(i), y(v)) }
            val fill = Path().apply { addPath(p); lineTo(x(values.lastIndex), size.height); lineTo(0f, size.height); close() }
            drawPath(fill, color.copy(alpha = 0.12f))
            drawPath(p, color, style = Stroke(2.5.dp.toPx(), cap = StrokeCap.Round))
            if (forecast.isNotEmpty()) {
                val f = Path().apply { moveTo(x(values.lastIndex), y(values.last())); forecast.forEachIndexed { i, v -> lineTo(x(values.size + i), y(v)) } }
                drawPath(f, color, style = Stroke(2.dp.toPx(), pathEffect = PathEffect.dashPathEffect(floatArrayOf(8f, 6f))))
                drawLine(grid, Offset(x(values.lastIndex), 0f), Offset(x(values.lastIndex), size.height), 1f)
            }
            if (tapped in values.indices) {
                drawLine(color.copy(alpha = 0.4f), Offset(x(tapped), 0f), Offset(x(tapped), size.height), 1.dp.toPx())
                drawCircle(Color.White, 6.dp.toPx(), Offset(x(tapped), y(values[tapped]))); drawCircle(color, 4.dp.toPx(), Offset(x(tapped), y(values[tapped])))
            }
        }
        Row(Modifier.fillMaxWidth()) {
            Text(Time.time(history.first().timeMillis), Modifier.weight(1f), style = MaterialTheme.typography.labelSmall, color = label)
            Text(Time.time(history.last().timeMillis) + if (forecast.isNotEmpty()) " │ прогноз ${forecast.size} год" else "", Modifier.weight(2f), textAlign = TextAlign.End,
                style = MaterialTheme.typography.labelSmall, color = label)
        }
        if (tapped in history.indices) Text("${Time.dateTime(history[tapped].timeMillis)}: ${RadiationAnalyzer.format(history[tapped].doseRate)} мкЗв/год",
            style = MaterialTheme.typography.labelMedium, color = color)
    }
}
