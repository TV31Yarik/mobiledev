package ua.kpi.practical_20.components

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin
import kotlin.math.sqrt

/*
 * Користувацькі Compose-компоненти для даних сенсорів.
 * Кожен компонент: отримує значення як параметри (stateless), анімує їх
 * (animateFloatAsState) і малює на Canvas; вигляд налаштовується параметрами.
 */

/**
 * Рівень-«бульбашка»: зміщення точки відповідно до нахилу телефону.
 * Акселерометр у спокої показує g = 9,81 м/с² вздовж осі, що дивиться вгору;
 * проєкції X і Y пропорційні нахилу. Пружинна анімація робить рух плавним.
 */
@Composable
fun TiltBubble(ax: Float, ay: Float, modifier: Modifier = Modifier, size: Dp = 240.dp, color: Color = Color(0xFF1565C0)) {
    val x by animateFloatAsState((-ax / 9.81f).coerceIn(-1f, 1f), spring(dampingRatio = Spring.DampingRatioMediumBouncy), label = "x")
    val y by animateFloatAsState((ay / 9.81f).coerceIn(-1f, 1f), spring(dampingRatio = Spring.DampingRatioMediumBouncy), label = "y")
    Canvas(modifier.size(size)) {
        val r = min(this.size.width, this.size.height) / 2
        val c = center
        drawCircle(color.copy(alpha = 0.08f), r, c)
        drawCircle(color.copy(alpha = 0.4f), r, c, style = Stroke(3f))
        drawCircle(color.copy(alpha = 0.3f), r / 3, c, style = Stroke(2f))
        drawLine(color.copy(alpha = 0.3f), Offset(c.x - r, c.y), Offset(c.x + r, c.y))
        drawLine(color.copy(alpha = 0.3f), Offset(c.x, c.y - r), Offset(c.x, c.y + r))
        val bubble = Offset(c.x + x * (r - 24f), c.y + y * (r - 24f))
        val level = sqrt(x * x + y * y) < 0.05f
        drawCircle(if (level) Color(0xFF2E7D32) else color, 22f, bubble)
        drawCircle(Color.White.copy(alpha = 0.6f), 7f, bubble + Offset(-6f, -6f))
    }
}

/**
 * Кругова шкала (дуга 270°) з плавною анімацією значення.
 * @param warn поріг, після якого шкала стає «тривожного» кольору
 */
@Composable
fun ArcGauge(
    value: Float,
    max: Float,
    label: String,
    unit: String,
    modifier: Modifier = Modifier,
    size: Dp = 200.dp,
    color: Color = Color(0xFF1565C0),
    warn: Float? = null,
    strokeWidth: Float = 26f
) {
    val tm = rememberTextMeasurer()
    val animated by animateFloatAsState(value.coerceIn(0f, max), tween(400), label = "gauge")
    val c = if (warn != null && animated > warn) Color(0xFFC62828) else color
    Canvas(modifier.size(size)) {
        val inset = strokeWidth / 2 + 4f
        val arcSize = Size(this.size.width - 2 * inset, this.size.height - 2 * inset)
        drawArc(Color(0x1F000000), 135f, 270f, false, Offset(inset, inset), arcSize, style = Stroke(strokeWidth, cap = StrokeCap.Round))
        drawArc(c, 135f, 270f * animated / max, false, Offset(inset, inset), arcSize, style = Stroke(strokeWidth, cap = StrokeCap.Round))
        warn?.let { w ->
            val a = Math.toRadians(135.0 + 270.0 * w / max)
            val r = arcSize.width / 2
            val p = center + Offset((cos(a) * r).toFloat(), (sin(a) * r).toFloat())
            drawCircle(Color(0xFFC62828), 6f, p)
        }
        val v = tm.measure("%.1f".format(animated), TextStyle(fontSize = 30.sp, fontWeight = FontWeight.Bold, color = c))
        drawText(v, topLeft = center - Offset(v.size.width / 2f, v.size.height / 1.4f))
        val l = tm.measure("$unit · $label", TextStyle(fontSize = 11.sp, color = Color(0xFF455A64)))
        drawText(l, topLeft = center + Offset(-l.size.width / 2f, v.size.height / 3f))
    }
}

/** Вектор для компаса: назва, X, Y і колір. */
data class VectorValue(val name: String, val x: Float, val y: Float, val color: Color)

/**
 * Векторний «компас»: кілька векторів сенсорів (стрілки з центру) і напрямок на північ
 * за магнітометром. Масштаб налаштовується користувачем.
 */
@Composable
fun VectorCompass(vectors: List<VectorValue>, headingDeg: Float?, modifier: Modifier = Modifier, size: Dp = 260.dp, scale: Float = 1f, ringColor: Color = Color(0xFF455A64)) {
    val tm = rememberTextMeasurer()
    val heading by animateFloatAsState(headingDeg ?: 0f, tween(300), label = "heading")
    Box(modifier.size(size), contentAlignment = Alignment.Center) {
        Canvas(Modifier.size(size)) {
            val r = min(this.size.width, this.size.height) / 2 - 16f
            drawCircle(ringColor.copy(alpha = 0.06f), r, center)
            drawCircle(ringColor.copy(alpha = 0.5f), r, center, style = Stroke(2f))
            // Шкала компаса, повернута відповідно до магнітного курсу
            rotate(-heading, center) {
                for (deg in 0 until 360 step 30) {
                    val a = Math.toRadians(deg - 90.0)
                    val o = center + Offset((cos(a) * r).toFloat(), (sin(a) * r).toFloat())
                    val i = center + Offset((cos(a) * (r - 12)).toFloat(), (sin(a) * (r - 12)).toFloat())
                    drawLine(ringColor, i, o, if (deg % 90 == 0) 4f else 2f)
                }
                val n = tm.measure("Пн", TextStyle(fontSize = 13.sp, fontWeight = FontWeight.Bold, color = Color(0xFFC62828)))
                drawText(n, topLeft = Offset(center.x - n.size.width / 2f, center.y - r + 14f))
            }
            vectors.forEach { v -> arrow(Offset(v.x, -v.y) * (r / 12f * scale), v.color) }
            drawCircle(ringColor, 5f, center)
        }
    }
}

/** Стрілка з центру Canvas. */
private fun DrawScope.arrow(vector: Offset, color: Color) {
    val r = min(size.width, size.height) / 2 - 16f
    val len = vector.getDistance()
    val v = if (len > r) vector * (r / len) else vector
    val end = center + v
    drawLine(color, center, end, 6f, cap = StrokeCap.Round)
    if (v.getDistance() > 8f) {
        val ang = atan2(v.y, v.x)
        listOf(2.6, -2.6).forEach { d ->
            val p = end + Offset((cos(ang + d) * 18).toFloat(), (sin(ang + d) * 18).toFloat())
            drawLine(color, end, p, 6f, cap = StrokeCap.Round)
        }
    }
}

/** Стиль індикатора вібрації. */
enum class MeterStyle(val title: String) { ARC("Дуга"), BAR("Смуга"), DIGITAL("Цифри") }

/**
 * ДЗ: індикатор вібрації гондоли турбіни. Вібрація — відхилення модуля прискорення від g.
 * Налаштування: колір, розмір, стиль (дуга / смуга / цифри), поріг тривоги.
 */
@Composable
fun VibrationMeter(
    vibration: Float,
    history: List<Float>,
    modifier: Modifier = Modifier,
    style: MeterStyle = MeterStyle.ARC,
    color: Color = Color(0xFF1565C0),
    size: Dp = 220.dp,
    alarm: Float = 2f
) {
    val tm = rememberTextMeasurer()
    val v by animateFloatAsState(vibration, tween(250), label = "vibration")
    val c = if (v > alarm) Color(0xFFC62828) else color
    when (style) {
        MeterStyle.ARC -> ArcGauge(v, alarm * 2, "вібрація", "м/с²", modifier, size, color, warn = alarm)
        MeterStyle.BAR -> Canvas(modifier.size(size, size / 2)) {
            val w = this.size.width
            drawRoundRect(Color(0x1F000000), size = Size(w, 40f), cornerRadius = androidx.compose.ui.geometry.CornerRadius(20f))
            drawRoundRect(c, size = Size(w * (v / (alarm * 2)).coerceIn(0f, 1f), 40f), cornerRadius = androidx.compose.ui.geometry.CornerRadius(20f))
            drawLine(Color(0xFFC62828), Offset(w / 2, -6f), Offset(w / 2, 46f), 3f)
            // Міні-історія під смугою
            if (history.size > 1) {
                val step = w / (history.size - 1)
                history.zipWithNext().forEachIndexed { i, (a, b) ->
                    val h = this.size.height - 50f
                    drawLine(c, Offset(i * step, this.size.height - a / (alarm * 2) * h), Offset((i + 1) * step, this.size.height - b / (alarm * 2) * h), 3f)
                }
            }
        }
        MeterStyle.DIGITAL -> Canvas(modifier.size(size, size / 2)) {
            val t = tm.measure("%.2f".format(v), TextStyle(fontSize = (size.value / 4).sp, fontWeight = FontWeight.Bold, color = c))
            drawText(t, topLeft = Offset((this.size.width - t.size.width) / 2, 0f))
            val u = tm.measure(if (v > alarm) "м/с² · ТРИВОГА" else "м/с² · норма", TextStyle(fontSize = 13.sp, color = c))
            drawText(u, topLeft = Offset((this.size.width - u.size.width) / 2, t.size.height.toFloat()))
        }
    }
}
