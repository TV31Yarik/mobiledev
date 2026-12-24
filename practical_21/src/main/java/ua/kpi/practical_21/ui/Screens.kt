package ua.kpi.practical_21.ui

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.Crossfade
import androidx.compose.animation.animateColor
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDp
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.animateOffsetAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.core.updateTransition
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import ua.kpi.npp.data.NppTime
import ua.kpi.npp.data.RadiationAnalyzer
import ua.kpi.npp.data.RadiationLevel
import ua.kpi.npp.data.RadiationNorms
import ua.kpi.npp.ui.DoseGauge
import ua.kpi.npp.ui.LevelAlarm
import ua.kpi.npp.ui.LevelChip
import ua.kpi.npp.ui.LevelElevated
import ua.kpi.npp.ui.LevelNormal
import ua.kpi.npp.ui.SimpleLineChart
import ua.kpi.npp.ui.color
import ua.kpi.npp.ui.doseFraction
import ua.kpi.practical_21.viewmodel.DashboardSettings
import ua.kpi.practical_21.viewmodel.DoseFeed
import ua.kpi.practical_21.viewmodel.DosimeterViewModel
import ua.kpi.practical_21.viewmodel.MotionValues
import ua.kpi.practical_21.viewmodel.MotionViewModel
import ua.kpi.practical_21.viewmodel.PostLive
import ua.kpi.practical_21.viewmodel.SeismicState
import ua.kpi.sensors.SensorSource
import kotlin.math.cos
import kotlin.math.sin

/** Палітра, з якої користувач обирає колір векторів на дашборді. */
val PALETTE = listOf(Color(0xFF0B6E80), Color(0xFF6A4FB3), Color(0xFFE07A1F), Color(0xFF2E9D5B), Color(0xFFC2185B))

private fun SeismicState.color() = when (this) {
    SeismicState.CALM -> LevelNormal
    SeismicState.TREMOR -> LevelElevated
    SeismicState.ALARM -> LevelAlarm
}

@Composable
private fun Header(title: String, subtitle: String) {
    Text(title, style = MaterialTheme.typography.headlineSmall, color = MaterialTheme.colorScheme.primary)
    Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    Spacer(Modifier.height(8.dp))
}

/** Запуск збору сенсорів при показі екрана і зупинка при закритті. */
@Composable
private fun SensorLifecycle(vm: MotionViewModel, autoStart: Boolean) {
    DisposableEffect(vm) {
        if (autoStart) vm.start()
        onDispose { vm.stop() }
    }
}

@Composable
private fun StartStop(running: Boolean, onStart: () -> Unit, onStop: () -> Unit) {
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        if (running) OutlinedButton(onClick = onStop) { Text("Зупинити") } else Button(onClick = onStart) { Text("Старт") }
    }
}

// ---------------------------------------------------------------------------
// Базовий рівень: індикатор нахилу з пружинною анімацією зміщення
// ---------------------------------------------------------------------------

@Composable
fun BasicAnimationScreen(source: SensorSource, autoStart: Boolean = true, vm: MotionViewModel = viewModel { MotionViewModel(source) }) {
    SensorLifecycle(vm, autoStart)
    val v by vm.values.collectAsStateWithLifecycle()
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Column(Modifier.fillMaxWidth()) {
            Header("Вирівнювання дозиметра", "Для точного виміру фону переносний дозиметр має лежати горизонтально. Бульбашка зміщується за нахилом телефону.")
        }
        TiltIndicator(v, Modifier.size(260.dp))
        Spacer(Modifier.height(12.dp))
        val level = v.tiltDeg < 3f
        // AnimatedContent: плавна заміна підпису зі зсувом при зміні стану «рівно / нахил»
        AnimatedContent(targetState = level, transitionSpec = {
            (slideInVertically { it } + fadeIn()) togetherWith (slideOutVertically { -it } + fadeOut())
        }, label = "levelText") { ok ->
            Text(if (ok) "Положення горизонтальне ✓" else "Вирівняйте прилад", style = MaterialTheme.typography.titleMedium,
                color = if (ok) LevelNormal else LevelElevated)
        }
        Text("Нахил %.1f° · X %.2f · Y %.2f м/с²".format(v.tiltDeg, v.accel[0], v.accel[1]), style = MaterialTheme.typography.bodyMedium)
        Spacer(Modifier.height(8.dp))
        StartStop(v.running, vm::start, vm::stop)
    }
}

/**
 * Індикатор нахилу. Цільова позиція бульбашки обчислюється з проєкцій g на осі X/Y,
 * а animateOffsetAsState з пружиною (spring) робить рух плавним і «фізичним».
 * Колір змінюється через animateColorAsState.
 */
@Composable
fun TiltIndicator(v: MotionValues, modifier: Modifier = Modifier) {
    val target = Offset((-v.accel[0] / 9.81f).coerceIn(-1f, 1f), (v.accel[1] / 9.81f).coerceIn(-1f, 1f))
    val pos by animateOffsetAsState(target, spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessLow), label = "bubble")
    val color by animateColorAsState(if (v.tiltDeg < 3f) LevelNormal else if (v.tiltDeg < 15f) LevelElevated else LevelAlarm, label = "bubbleColor")
    val ring = MaterialTheme.colorScheme.outline
    val bg = MaterialTheme.colorScheme.primaryContainer
    Canvas(modifier) {
        val r = size.minDimension / 2
        drawCircle(bg, r)
        drawCircle(ring, r, style = Stroke(2.dp.toPx()))
        drawCircle(ring, r * 0.5f, style = Stroke(1.dp.toPx()))
        drawCircle(LevelNormal, r * 0.12f, style = Stroke(2.dp.toPx()))
        drawLine(ring, Offset(center.x - r, center.y), Offset(center.x + r, center.y))
        drawLine(ring, Offset(center.x, center.y - r), Offset(center.x, center.y + r))
        val b = Offset(center.x + pos.x * r * 0.8f, center.y + pos.y * r * 0.8f)
        drawCircle(color.copy(alpha = 0.25f), r * 0.16f, b)
        drawCircle(color, r * 0.1f, b)
    }
}

// ---------------------------------------------------------------------------
// Середній рівень: сейсмоконтроль — шкала + кругова діаграма, updateTransition
// ---------------------------------------------------------------------------

@Composable
fun MediumAnimationScreen(source: SensorSource, autoStart: Boolean = true, vm: MotionViewModel = viewModel { MotionViewModel(source) }) {
    SensorLifecycle(vm, autoStart)
    val v by vm.values.collectAsStateWithLifecycle()
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp)) {
        Header("Сейсмоконтроль енергоблока", "Телефон імітує сейсмодатчик: відхилення прискорення від g у реальному часі")
        SeismicGauge(v)
        Spacer(Modifier.height(12.dp))
        Text("Вертикальна шкала прискорення", style = MaterialTheme.typography.titleMedium)
        AccelBars(v)
        Spacer(Modifier.height(8.dp))
        Text("Історія вібрації (60 вимірів)", style = MaterialTheme.typography.titleMedium)
        SimpleLineChart(v.vibrationHistory.map { it.toDouble() }, color = v.seismic.color(), height = 110.dp,
            thresholds = listOf(0.3 to LevelElevated, 1.5 to LevelAlarm), maxY = 2.0)
        StartStop(v.running, vm::start, vm::stop)
    }
}

/**
 * Кругова діаграма вібрації. updateTransition синхронно анімує кілька властивостей
 * (колір, товщину, масштаб і радіус «ореолу») при переході між станами Спокій/Поштовх/Тривога,
 * а animateFloatAsState — безперервне значення дуги.
 */
@Composable
fun SeismicGauge(v: MotionValues) {
    val transition = updateTransition(targetState = v.seismic, label = "seismic")
    val color by transition.animateColor({ tween(500) }, label = "c") { it.color() }
    val thickness by transition.animateDp({ tween(500) }, label = "t") { if (it == SeismicState.CALM) 14.dp else 22.dp }
    val scale by transition.animateFloat({ spring(dampingRatio = 0.4f) }, label = "s") { if (it == SeismicState.ALARM) 1.06f else 1f }
    val sweep by animateFloatAsState((v.vibration / 2f).coerceIn(0f, 1f) * 300f, tween(300, easing = FastOutSlowInEasing), label = "sweep")
    val track = MaterialTheme.colorScheme.surfaceVariant
    Card(Modifier.fillMaxWidth()) {
        Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(150.dp).scale(scale), contentAlignment = Alignment.Center) {
                Canvas(Modifier.size(140.dp)) {
                    drawArc(track, 120f, 300f, false, style = Stroke(thickness.toPx(), cap = StrokeCap.Round))
                    drawArc(color, 120f, sweep, false, style = Stroke(thickness.toPx(), cap = StrokeCap.Round))
                }
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("%.2f".format(v.vibration), fontSize = 26.sp, fontWeight = FontWeight.Bold, color = color)
                    Text("м/с²", style = MaterialTheme.typography.labelSmall)
                }
            }
            Spacer(Modifier.width(12.dp))
            Column {
                // Crossfade — плавна заміна тексту стану
                Crossfade(v.seismic, label = "state") { s ->
                    Column {
                        Text(s.title, style = MaterialTheme.typography.headlineSmall, color = s.color())
                        Text(s.hint, style = MaterialTheme.typography.bodySmall)
                    }
                }
                Spacer(Modifier.height(6.dp))
                Text("|a| = %.2f м/с²".format(v.accelMagnitude), style = MaterialTheme.typography.bodySmall)
                Text("Пороги: 0.3 і 1.5 м/с²", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}

/** Три стовпчики осей X/Y/Z: висота анімується animateFloatAsState. */
@Composable
private fun AccelBars(v: MotionValues) {
    Row(Modifier.fillMaxWidth().height(110.dp).padding(vertical = 6.dp), horizontalArrangement = Arrangement.SpaceEvenly, verticalAlignment = Alignment.Bottom) {
        listOf("X", "Y", "Z").forEachIndexed { i, axis ->
            val f by animateFloatAsState((kotlin.math.abs(v.accel[i]) / 12f).coerceIn(0.02f, 1f), spring(stiffness = Spring.StiffnessMediumLow), label = "bar$i")
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Box(Modifier.width(38.dp).height(80.dp * f).clip(RoundedCornerShape(6.dp)).background(PALETTE[i]))
                Text("$axis %.1f".format(v.accel[i]), style = MaterialTheme.typography.labelSmall)
            }
        }
    }
}

// ---------------------------------------------------------------------------
// Просунутий рівень: дашборд кількох сенсорів, синхронізація анімацій
// ---------------------------------------------------------------------------

@Composable
fun AdvancedAnimationScreen(source: SensorSource, autoStart: Boolean = true, vm: MotionViewModel = viewModel { MotionViewModel(source) }) {
    SensorLifecycle(vm, autoStart)
    val v by vm.values.collectAsStateWithLifecycle()
    val st by vm.settings.collectAsStateWithLifecycle()
    // Один спільний «пульс» для всіх карток: під час тривоги вони блимають синхронно
    val pulse = rememberInfiniteTransition(label = "pulse")
    val pulseAlpha by pulse.animateFloat(0.25f, 1f, infiniteRepeatable(tween(700), RepeatMode.Reverse), label = "a")
    val border = if (v.seismic == SeismicState.ALARM) LevelAlarm.copy(alpha = pulseAlpha) else Color.Transparent
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp)) {
        Header("Дашборд датчиків руху", "Акселерометр + гіроскоп + магнітометр: вектори на компасі, спільний стан тривоги")
        Card(Modifier.fillMaxWidth(), border = BorderStroke(3.dp, border)) {
            Column(Modifier.padding(12.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                VectorCompass(v, st, Modifier.size(250.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    Legend(PALETTE[st.colorIndex], "прискорення XY")
                    Legend(PALETTE[(st.colorIndex + 2) % PALETTE.size], "обертання ×10")
                }
            }
        }
        Spacer(Modifier.height(8.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            MetricCard("Курс", v.headingDeg, "°", border, Modifier.weight(1f))
            MetricCard("Вібрація", v.vibration, "м/с²", border, Modifier.weight(1f))
            MetricCard("Гіро", v.gyroMagnitude, "рад/с", border, Modifier.weight(1f))
        }
        Spacer(Modifier.height(8.dp))
        Text("Налаштування відображення", style = MaterialTheme.typography.titleMedium)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            Text("Колір:")
            PALETTE.forEachIndexed { i, c ->
                val s by animateDpAsStateCompat(if (i == st.colorIndex) 34 else 26)
                Box(Modifier.size(s).clip(CircleShape).background(c).clickable { vm.setColor(i) })
            }
        }
        Text("Масштаб векторів ×%.1f".format(st.scale))
        Slider(st.scale, vm::setScale, valueRange = 0.5f..2.5f)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            FilterChip(st.showAccel, { vm.toggleAccel() }, { Text("Прискорення") })
            FilterChip(st.showGyro, { vm.toggleGyro() }, { Text("Гіроскоп") })
        }
        StartStop(v.running, vm::start, vm::stop)
    }
}

@Composable
private fun animateDpAsStateCompat(target: Int) = androidx.compose.animation.core.animateDpAsState(target.dp, spring(dampingRatio = 0.5f), label = "dot")

@Composable
private fun Legend(c: Color, text: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.size(10.dp).background(c, CircleShape)); Spacer(Modifier.width(4.dp))
        Text(text, style = MaterialTheme.typography.labelSmall)
    }
}

/**
 * Картка показника. Число «перетікає» від старого значення до нового: Animatable
 * анімує проміжні значення, тож видно не стрибок, а плавну зміну.
 */
@Composable
private fun MetricCard(title: String, value: Float, unit: String, border: Color, modifier: Modifier) {
    val anim = remember { Animatable(value) }
    LaunchedEffect(value) { anim.animateTo(value, tween(400)) }
    Card(modifier, border = BorderStroke(2.dp, border)) {
        Column(Modifier.padding(8.dp)) {
            Text(title, style = MaterialTheme.typography.labelMedium)
            Text("%.1f".format(anim.value), style = MaterialTheme.typography.titleMedium)
            Text(unit, style = MaterialTheme.typography.labelSmall)
        }
    }
}

/**
 * Векторний компас: шкала повертається за магнітним курсом (Animatable з вибором
 * найкоротшого шляху через 0/360°), стрілки векторів прискорення і обертання
 * анімуються animateFloatAsState; масштаб і колір задає користувач.
 */
@Composable
fun VectorCompass(v: MotionValues, st: DashboardSettings, modifier: Modifier = Modifier) {
    val heading = remember { Animatable(v.headingDeg) }
    LaunchedEffect(v.headingDeg) {
        val delta = ((v.headingDeg - heading.value + 540) % 360) - 180   // найкоротший поворот
        heading.animateTo(heading.value + delta, tween(400))
    }
    val ax by animateFloatAsState(v.accel[0], label = "ax"); val ay by animateFloatAsState(v.accel[1], label = "ay")
    val gx by animateFloatAsState(v.gyro[0], label = "gx"); val gy by animateFloatAsState(v.gyro[1], label = "gy")
    val accelColor = PALETTE[st.colorIndex]; val gyroColor = PALETTE[(st.colorIndex + 2) % PALETTE.size]
    val ring = MaterialTheme.colorScheme.outline; val text = MaterialTheme.colorScheme.onSurface
    Canvas(modifier) {
        val r = size.minDimension / 2 * 0.92f
        drawCircle(ring, r, style = Stroke(2.dp.toPx()))
        rotate(-heading.value) {
            for (d in 0 until 360 step 30) {
                val a = Math.toRadians(d.toDouble() - 90)
                val inner = if (d % 90 == 0) r * 0.82f else r * 0.9f
                drawLine(if (d == 0) LevelAlarm else ring, Offset(center.x + (inner * cos(a)).toFloat(), center.y + (inner * sin(a)).toFloat()),
                    Offset(center.x + (r * cos(a)).toFloat(), center.y + (r * sin(a)).toFloat()), strokeWidth = if (d == 0) 5f else 2f)
            }
        }
        val k = r / 10f * st.scale
        if (st.showAccel) arrow(accelColor, Offset(center.x - ax * k, center.y + ay * k), 4.dp.toPx())
        if (st.showGyro) arrow(gyroColor, Offset(center.x + gx * k * 10, center.y - gy * k * 10), 3.dp.toPx())
        drawCircle(text, 4.dp.toPx())
    }
}

private fun DrawScope.arrow(c: Color, end: Offset, w: Float) {
    drawLine(c, center, end, strokeWidth = w, cap = StrokeCap.Round)
    drawCircle(c, w * 1.4f, end)
}

// ---------------------------------------------------------------------------
// Домашнє завдання: анімований дозиметричний дашборд постів ПРК
// ---------------------------------------------------------------------------

@Composable
fun HomeworkAnimationScreen(feed: DoseFeed, autoStart: Boolean = true, vm: DosimeterViewModel = viewModel { DosimeterViewModel(feed) }) {
    DisposableEffect(vm) {
        if (autoStart) vm.start()
        onDispose { vm.stop() }
    }
    val s by vm.state.collectAsStateWithLifecycle()
    val sel = s.selected
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp)) {
        Header("Радіаційний моніторинг АЕС", "Потужність дози на постах ПРК оновлюється через StateFlow; натисніть на пост, щоб побачити деталі")
        if (sel != null) {
            SelectedPostPanel(sel)
            Spacer(Modifier.height(8.dp))
        }
        s.posts.forEach { p ->
            PostCard(p, selected = p.post.id == s.selectedId, expanded = p.post.id == s.expandedId,
                onClick = { vm.select(p.post.id); vm.toggleExpanded(p.post.id) })
            Spacer(Modifier.height(6.dp))
        }
        StartStop(s.running, vm::start, vm::stop)
    }
}

/**
 * Панель обраного поста: шкала дозиметра (пружинна стрілка, плавна зміна кольору),
 * число з анімованою зміною напрямку (AnimatedContent: вгору — при зростанні, вниз — при спаданні),
 * стрілка тенденції, що повертається, і «пульсуючий» ореол при небезпечному рівні.
 */
@Composable
private fun SelectedPostPanel(p: PostLive) {
    val level = RadiationLevel.of(p.current)
    val pulse = rememberInfiniteTransition(label = "alarm")
    val halo by pulse.animateFloat(1f, 1.12f, infiniteRepeatable(tween(600), RepeatMode.Reverse), label = "halo")
    val trendAngle by animateFloatAsState(when (p.trend) {
        RadiationAnalyzer.Trend.RISING -> -45f; RadiationAnalyzer.Trend.FALLING -> 45f; else -> 0f
    }, spring(dampingRatio = 0.5f), label = "trend")
    Card(Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer)) {
        Column(Modifier.padding(12.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Text(p.post.name, style = MaterialTheme.typography.titleMedium)
            Box(contentAlignment = Alignment.Center) {
                if (level == RadiationLevel.ALARM) Box(Modifier.size(212.dp).scale(halo).background(LevelAlarm.copy(alpha = 0.15f), CircleShape))
                DoseGauge(p.current, size = 200.dp)
            }
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                LevelChip(level)
                Text("→", fontSize = 26.sp, modifier = Modifier.rotate(trendAngle), color = level.color())
                Text(p.trend.title, style = MaterialTheme.typography.bodyMedium)
                AnimatedContent(targetState = p.current, transitionSpec = {
                    val up = targetState > initialState
                    (slideInVertically { if (up) it else -it } + fadeIn()) togetherWith (slideOutVertically { if (up) -it else it } + fadeOut())
                }, label = "delta") { cur ->
                    val d = cur - p.previous
                    Text("%+.3f".format(d), color = if (d > 0) LevelElevated else LevelNormal, style = MaterialTheme.typography.labelLarge)
                }
            }
            SimpleLineChart(p.history, color = level.color(), height = 100.dp,
                thresholds = listOf(RadiationNorms.ELEVATED_FROM to LevelElevated, RadiationNorms.ALARM_FROM to LevelAlarm))
        }
    }
}

/**
 * Картка поста. Ширина смуги і колір анімуються при кожному новому вимірі;
 * натискання розгортає деталі (AnimatedVisibility + animateContentSize).
 */
@Composable
private fun PostCard(p: PostLive, selected: Boolean, expanded: Boolean, onClick: () -> Unit) {
    val level = RadiationLevel.of(p.current)
    val fraction by animateFloatAsState(doseFraction(p.current), tween(700, easing = FastOutSlowInEasing), label = "w")
    val color by animateColorAsState(level.color(), tween(700), label = "c")
    Card(Modifier.fillMaxWidth().animateContentSize().clickable(onClick = onClick),
        border = if (selected) BorderStroke(2.dp, MaterialTheme.colorScheme.primary) else null) {
        Column(Modifier.padding(10.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(p.post.name, Modifier.weight(1f), style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                Text("%.3f".format(p.current), color = color, fontWeight = FontWeight.Bold)
            }
            Box(Modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(4.dp)).background(MaterialTheme.colorScheme.surfaceVariant)) {
                Box(Modifier.fillMaxWidth(fraction).height(8.dp).clip(RoundedCornerShape(4.dp)).background(color))
            }
            AnimatedVisibility(expanded, enter = expandVertically() + fadeIn(), exit = shrinkVertically() + fadeOut()) {
                val st = RadiationAnalyzer.stats(p.history)
                Column(Modifier.padding(top = 6.dp)) {
                    if (st != null) {
                        Text("Середнє %.3f · мін %.3f · макс %.3f мкЗв/год".format(st.average, st.min, st.max), style = MaterialTheme.typography.bodySmall)
                        Text("≈ %.0f мкР/год · відстань від реактора %.1f км · %s".format(RadiationAnalyzer.toMicroRoentgen(p.current), p.post.distanceKm, p.post.type.title),
                            style = MaterialTheme.typography.bodySmall)
                    }
                    Text("Тенденція: ${p.trend.title} ${p.trend.arrow}", style = MaterialTheme.typography.bodySmall)
                }
            }
        }
    }
}
