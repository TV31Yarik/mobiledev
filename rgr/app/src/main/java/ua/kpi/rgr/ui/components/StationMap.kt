package ua.kpi.rgr.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.rememberTransformableState
import androidx.compose.foundation.gestures.transformable
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.material3.MaterialTheme
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.ln
import kotlin.math.sin
import ua.kpi.rgr.domain.GeoPos
import ua.kpi.rgr.domain.Meteo
import ua.kpi.rgr.domain.Station
import ua.kpi.rgr.domain.Weather
import ua.kpi.rgr.ui.PostLive

/**
 * Схема району станції (працює без Інтернету): майданчик, кола санітарно-захисної зони
 * і зони спостереження, пости ПРК кольором рівня, сектор переносу за вітром і позиція
 * користувача. Відстань від центру показано в логарифмічному масштабі, щоб на одному екрані
 * вмістилися і пости біля енергоблоків (сотні метрів), і зона спостереження (10 км). Жест «щипок» — масштаб.
 */
@Composable
fun StationMap(posts: List<PostLive>, selected: String?, user: GeoPos?, weather: Weather?, onSelect: (String) -> Unit, modifier: Modifier = Modifier) {
    var zoom by remember { mutableFloatStateOf(1f) }
    val tr = rememberTransformableState { z, _, _ -> zoom = (zoom * z).coerceIn(0.7f, 3f) }
    val text = rememberTextMeasurer()
    val bg = MaterialTheme.colorScheme.surfaceVariant
    val line = MaterialTheme.colorScheme.outline
    val onBg = MaterialTheme.colorScheme.onSurface
    val primary = MaterialTheme.colorScheme.primary
    /** Логарифмічна радіальна шкала: r(км) → частка радіуса екрана. */
    fun scale(km: Double) = (ln(1 + km / 0.3) / ln(1 + 12 / 0.3)).toFloat()
    fun place(xKm: Double, yKm: Double, c: Offset, r: Float): Offset {
        val d = hypot(xKm, yKm); if (d < 1e-6) return c
        val k = scale(d) * r * zoom / d.toFloat()
        return Offset(c.x + xKm.toFloat() * k, c.y - yKm.toFloat() * k)
    }
    Canvas(modifier.transformable(tr).pointerInput(posts, zoom) {
        detectTapGestures { o ->
            val c = Offset(size.width / 2f, size.height / 2f); val r = minOf(size.width, size.height) / 2f * 0.95f
            posts.minByOrNull { (place(it.post.xKm, it.post.yKm, c, r) - o).getDistance() }?.takeIf { (place(it.post.xKm, it.post.yKm, c, r) - o).getDistance() < 60 }?.let { onSelect(it.post.id) }
        }
    }) {
        val c = center; val r = size.minDimension / 2 * 0.95f
        drawRect(bg)
        // Сектор можливого переносу за вітром (±30°)
        weather?.takeIf { it.windSpeedMs >= 0.5 }?.let { w ->
            val to = Meteo.downwindDeg(w)
            drawArc(Color(0x33E39B1B), (to - 90 - 30).toFloat(), 60f, true, Offset(c.x - r * zoom, c.y - r * zoom), Size(2 * r * zoom, 2 * r * zoom))
        }
        listOf(0.5 to "0,5 км", Station.SPZ_KM to "СЗЗ ${Station.SPZ_KM} км", 5.0 to "5 км", Station.OBSERVATION_KM to "ЗС ${Station.OBSERVATION_KM.toInt()} км").forEach { (km, t) ->
            val rr = scale(km) * r * zoom
            drawCircle(line, rr, c, style = Stroke(1.dp.toPx(), pathEffect = if (km == Station.SPZ_KM || km == Station.OBSERVATION_KM) null else PathEffect.dashPathEffect(floatArrayOf(8f, 8f))))
            drawText(text, t, Offset(c.x + 4, c.y - rr - 14.sp.toPx()), TextStyle(fontSize = 10.sp, color = line))
        }
        // Майданчик станції і стрілка півночі
        drawRect(primary.copy(alpha = 0.25f), Offset(c.x - 22.dp.toPx() * zoom, c.y - 12.dp.toPx() * zoom), Size(44.dp.toPx() * zoom, 24.dp.toPx() * zoom))
        drawText(text, "Пн ↑", Offset(size.width - 44.dp.toPx(), 6.dp.toPx()), TextStyle(fontSize = 11.sp, color = onBg))
        posts.forEach { p ->
            val o = place(p.post.xKm, p.post.yKm, c, r)
            val col = p.level.color()
            if (p.post.id == selected) drawCircle(col.copy(alpha = 0.3f), 16.dp.toPx(), o)
            drawCircle(Color.White, 8.dp.toPx(), o); drawCircle(col, 6.dp.toPx(), o)
            drawText(text, p.post.name.substringBefore(' '), o + Offset(9.dp.toPx(), -7.dp.toPx()), TextStyle(fontSize = 10.sp, color = onBg))
        }
        user?.let { u ->
            val yKm = (u.lat - Station.CENTER.lat) * 111.32
            val xKm = (u.lon - Station.CENTER.lon) * 111.32 * cos(Station.CENTER.lat * PI / 180)
            val o = place(xKm, yKm, c, r)
            drawCircle(Color(0x552F6FE0), 14.dp.toPx(), o); drawCircle(Color(0xFF2F6FE0), 6.dp.toPx(), o)
            drawText(text, "Ви", o + Offset(9.dp.toPx(), 2.dp.toPx()), TextStyle(fontSize = 10.sp, color = Color(0xFF2F6FE0)))
        }
        weather?.let { w ->
            val a = Math.toRadians(Meteo.downwindDeg(w) - 90)
            val s = Offset(28.dp.toPx(), size.height - 28.dp.toPx())
            val e = s + Offset((cos(a) * 20.dp.toPx()).toFloat(), (sin(a) * 20.dp.toPx()).toFloat())
            drawLine(onBg, s, e, 2.dp.toPx()); drawCircle(onBg, 3.dp.toPx(), e)
            drawText(text, "вітер %.0f м/с".format(w.windSpeedMs), s + Offset(-20.dp.toPx(), 12.dp.toPx()), TextStyle(fontSize = 10.sp, color = onBg))
        }
    }
}
