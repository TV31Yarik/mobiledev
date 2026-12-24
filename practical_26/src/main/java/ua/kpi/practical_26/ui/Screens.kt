package ua.kpi.practical_26.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.FilterChip
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import ua.kpi.npp.ui.LevelAlarm
import ua.kpi.npp.ui.LevelElevated
import ua.kpi.npp.ui.LevelNormal
import ua.kpi.npp.ui.SimpleLineChart
import ua.kpi.practical_26.monitor.Load
import ua.kpi.practical_26.monitor.ThemeMode
import ua.kpi.practical_26.viewmodel.Metric
import ua.kpi.practical_26.viewmodel.ResourceState
import ua.kpi.practical_26.viewmodel.ResourceViewModel
import java.util.Locale

private fun Load.color() = when (this) { Load.LOW -> LevelNormal; Load.MEDIUM -> LevelElevated; Load.HIGH -> LevelAlarm }
private fun f1(v: Double) = "%.1f".format(Locale.US, v)

@Composable
private fun Header(title: String, subtitle: String) {
    Text(title, style = MaterialTheme.typography.headlineSmall, color = MaterialTheme.colorScheme.primary)
    Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    Spacer(Modifier.height(8.dp))
}

/** Запуск моніторингу, поки екран видно; при виході — зупинка (без зайвого навантаження). */
@Composable
private fun Lifecycle(vm: ResourceViewModel, autoStart: Boolean) = DisposableEffect(vm) {
    if (autoStart) vm.start()
    onDispose { vm.stop() }
}

@Composable
private fun Page(content: @Composable () -> Unit) {
    Column(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background).verticalScroll(rememberScrollState()).padding(16.dp)) { content() }
}

@Composable
private fun ThemeRow(s: ResourceState, vm: ResourceViewModel, full: Boolean) {
    if (full) {
        Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
            Text("Тема:", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onBackground)
            ThemeMode.entries.forEach { m -> FilterChip(s.theme == m, { vm.setTheme(m) }, { Text(m.title) }) }
        }
    } else {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("Темна тема", Modifier.weight(1f), color = MaterialTheme.colorScheme.onBackground)
            Switch(s.theme == ThemeMode.DARK, { vm.setTheme(if (it) ThemeMode.DARK else ThemeMode.LIGHT) })
        }
    }
}

// ---------------------------------------------------------------------------
// Базовий: прогрес-бари CPU, пам'яті, батареї
// ---------------------------------------------------------------------------

@Composable
fun BasicResourceScreen(vm: ResourceViewModel, autoStart: Boolean = true) {
    Lifecycle(vm, autoStart)
    val s by vm.state.collectAsStateWithLifecycle()
    Page {
        Header("Ресурси пристрою", "Показники оновлюються у фонових корутинах щосекунди; інтерфейс не блокується")
        Bar("CPU (цей застосунок)", s.cpu?.appPercent, s.cpu?.let { "${f1(it.appPercent)}% · ядер: ${it.cores}" })
        Bar("Оперативна пам'ять", s.memory?.usedPercent, s.memory?.let { "${it.usedMb} / ${it.totalMb} МБ" })
        Bar("Заряд батареї", s.battery?.percent?.toDouble(), s.battery?.let { "${it.percent}% · ${f1(it.tempC)} °C${if (it.charging) " · заряджається" else ""}" }, inverse = true)
        Spacer(Modifier.height(8.dp))
        if (s.running) OutlinedButton(onClick = vm::stop) { Text("Зупинити") } else Button(onClick = vm::start) { Text("Почати моніторинг") }
    }
}

@Composable
private fun Bar(title: String, percent: Double?, text: String?, inverse: Boolean = false, compact: Boolean = false) {
    val p = (percent ?: 0.0)
    val load = if (inverse) Load.of(100 - p) else Load.of(p)
    val anim by animateFloatAsState((p / 100).toFloat().coerceIn(0f, 1f), tween(500), label = "bar")
    val color by animateColorAsState(load.color(), label = "barColor")
    Card(Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
        Column(Modifier.padding(12.dp)) {
            if (compact) { Text(title, fontWeight = FontWeight.SemiBold); Text(text ?: "—", style = MaterialTheme.typography.bodySmall) }
            else Row { Text(title, Modifier.weight(1f), fontWeight = FontWeight.SemiBold); Text(text ?: "—") }
            Spacer(Modifier.height(6.dp))
            LinearProgressIndicator(progress = { anim }, modifier = Modifier.fillMaxWidth().height(10.dp).clip(RoundedCornerShape(5.dp)), color = color,
                trackColor = MaterialTheme.colorScheme.surfaceVariant, drawStopIndicator = {})
        }
    }
}

// ---------------------------------------------------------------------------
// Користувацькі компоненти
// ---------------------------------------------------------------------------

/** Кругова шкала завантаження: колір і дуга анімуються, колір доріжки береться з теми (світла/темна). */
@Composable
fun ResourceGauge(title: String, percent: Double, caption: String, size: Dp = 104.dp, inverse: Boolean = false) {
    val sweep by animateFloatAsState((percent / 100 * 270).toFloat().coerceIn(0f, 270f), tween(600), label = "g")
    val color by animateColorAsState((if (inverse) Load.of(100 - percent) else Load.of(percent)).color(), tween(600), label = "gc")
    val track = MaterialTheme.colorScheme.surfaceVariant
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Box(Modifier.size(size), contentAlignment = Alignment.Center) {
            Canvas(Modifier.size(size)) {
                val st = Stroke(this.size.minDimension * 0.11f, cap = StrokeCap.Round)
                drawArc(track, 135f, 270f, false, style = st)
                drawArc(color, 135f, sweep, false, style = st)
            }
            Text("${percent.toInt()}%", fontSize = (size.value / 5).sp, fontWeight = FontWeight.Bold, color = color)
        }
        Text(title, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onBackground)
        Text(caption, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

/**
 * Кольорова шкала-«термометр» температури батареї: градієнт зелений → жовтий → червоний,
 * рівень анімується; вище 40 °C індикатор пульсує.
 */
@Composable
fun ThermoScale(tempC: Double, modifier: Modifier = Modifier) {
    val f by animateFloatAsState(((tempC - 15) / 35).toFloat().coerceIn(0f, 1f), tween(700), label = "t")
    val pulse = rememberInfiniteTransition(label = "p")
    val a by pulse.animateFloat(1f, if (tempC >= 40) 0.35f else 1f, infiniteRepeatable(tween(600), RepeatMode.Reverse), label = "a")
    val track = MaterialTheme.colorScheme.surfaceVariant
    val marker = MaterialTheme.colorScheme.onSurface
    Canvas(modifier.width(36.dp).fillMaxHeight()) {
        val w = size.width
        drawRoundRect(track, cornerRadius = androidx.compose.ui.geometry.CornerRadius(w / 2))
        val h = size.height * f
        drawRoundRect(Brush.verticalGradient(listOf(LevelAlarm, LevelElevated, LevelNormal), startY = 0f, endY = size.height),
            topLeft = Offset(0f, size.height - h), size = androidx.compose.ui.geometry.Size(w, h), alpha = a, cornerRadius = androidx.compose.ui.geometry.CornerRadius(w / 2))
        listOf(20.0, 30.0, 40.0).forEach { t ->
            val y = size.height * (1 - ((t - 15) / 35).toFloat())
            drawLine(marker, Offset(w * 0.7f, y), Offset(w, y), strokeWidth = 2f)
        }
    }
}

@Composable
private fun ChartCard(title: String, values: List<Double>, color: Color, unit: String, maxY: Double? = 100.0) {
    Card(Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
        Column(Modifier.padding(10.dp)) {
            Row { Text(title, Modifier.weight(1f), fontWeight = FontWeight.SemiBold); Text(values.lastOrNull()?.let { "${f1(it)} $unit" } ?: "—", color = color) }
            SimpleLineChart(values, color = color, height = 80.dp, maxY = maxY)
        }
    }
}

// ---------------------------------------------------------------------------
// Середній: власні компоненти + світла/темна тема
// ---------------------------------------------------------------------------

@Composable
fun MediumResourceScreen(vm: ResourceViewModel, autoStart: Boolean = true) {
    Lifecycle(vm, autoStart)
    val s by vm.state.collectAsStateWithLifecycle()
    Page {
        Header("Панель ресурсів", "Кругові шкали змінюють колір за рівнем навантаження; компоненти адаптуються до теми")
        ThemeRow(s, vm, full = false)
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
            ResourceGauge("CPU", s.cpu?.appPercent ?: 0.0, "застосунок")
            ResourceGauge("RAM", s.memory?.usedPercent ?: 0.0, s.memory?.let { "${it.usedMb} МБ" } ?: "")
            ResourceGauge("Батарея", s.battery?.percent?.toDouble() ?: 0.0, s.battery?.let { "${f1(it.tempC)} °C" } ?: "", inverse = true)
        }
        ChartCard("Завантаження CPU, %", s.cpuHistory, MaterialTheme.colorScheme.primary, "%")
        ChartCard("Використання RAM, %", s.ramHistory, Color(0xFF6A4FB3), "%")
    }
}

// ---------------------------------------------------------------------------
// Просунутий: усі показники, багатопотоковість, керування, збереження теми
// ---------------------------------------------------------------------------

@Composable
fun AdvancedResourceScreen(vm: ResourceViewModel, autoStart: Boolean = true) {
    Lifecycle(vm, autoStart)
    val s by vm.state.collectAsStateWithLifecycle()
    Page {
        Header("Монітор ресурсів", "П'ять незалежних збирачів у пулах Default/IO; тема зберігається між запусками")
        ThemeRow(s, vm, full = true)
        Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            Metric.entries.forEach { m -> FilterChip(m in s.visible, { vm.toggle(m) }, { Text(m.title) }) }
        }
        Text("Інтервал оновлення: ${s.intervalMs} мс", color = MaterialTheme.colorScheme.onBackground)
        Slider(s.intervalMs.toFloat(), { vm.setInterval(it.toLong()) }, valueRange = 250f..5_000f)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            if (s.running) OutlinedButton(onClick = vm::stop) { Text("Пауза") } else Button(onClick = vm::start) { Text("Старт") }
            if (s.stress) OutlinedButton(onClick = vm::stopStress) { Text("Зняти навантаження") } else Button(onClick = vm::startStress) { Text("Навантажити CPU") }
        }
        AnimatedVisibility(Metric.CPU in s.visible) {
            Column {
                ChartCard("CPU застосунку, %", s.cpuHistory, if (s.stress) LevelAlarm else MaterialTheme.colorScheme.primary, "%")
                s.cpu?.freqMhz?.takeIf { it.isNotEmpty() }?.let { Text("Частоти ядер: ${it.joinToString(" · ")} МГц", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant) }
            }
        }
        AnimatedVisibility(Metric.MEMORY in s.visible) {
            s.memory?.let { m ->
                ChartCard("RAM: ${m.usedMb} з ${m.totalMb} МБ · купа ${m.heapUsedMb}/${m.heapMaxMb} МБ${if (m.lowMemory) " · МАЛО ПАМ'ЯТІ" else ""}", s.ramHistory, Color(0xFF6A4FB3), "%")
            }
        }
        AnimatedVisibility(Metric.NETWORK in s.visible) {
            ChartCard("Мережа: ↓ ${f1(s.network?.rxKbps ?: 0.0)} ↑ ${f1(s.network?.txKbps ?: 0.0)} КБ/с", s.netHistory, Color(0xFFE07A1F), "КБ/с", maxY = null)
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            if (Metric.BATTERY in s.visible) s.battery?.let { b -> Box(Modifier.weight(1f)) { Bar("Батарея", b.percent.toDouble(), "${b.percent}% · ${f1(b.tempC)} °C", inverse = true, compact = true) } }
            if (Metric.STORAGE in s.visible) s.storage?.let { st -> Box(Modifier.weight(1f)) { Bar("Сховище", st.usedPercent, "вільно ${f1(st.freeGb)} ГБ", compact = true) } }
        }
        Text("Потоки збирачів:", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onBackground, modifier = Modifier.padding(top = 6.dp))
        s.threads.forEach { (m, t) -> Text("${m.title}: $t", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant) }
    }
}

// ---------------------------------------------------------------------------
// ДЗ: CPU, пам'ять, батарея з власною візуалізацією і темами
// ---------------------------------------------------------------------------

@Composable
fun HomeworkResourceScreen(vm: ResourceViewModel, autoStart: Boolean = true) {
    Lifecycle(vm, autoStart)
    val s by vm.state.collectAsStateWithLifecycle()
    Page {
        Header("Планшет чергового АЕС: стан пристрою", "Перед зміною черговий перевіряє, чи вистачить заряду й пам'яті для роботи застосунку моніторингу")
        ThemeRow(s, vm, full = false)
        Row(Modifier.fillMaxWidth().height(190.dp), verticalAlignment = Alignment.CenterVertically) {
            ThermoScale(s.battery?.tempC ?: 25.0, Modifier.padding(end = 12.dp))
            Column(Modifier.weight(1f)) {
                val b = s.battery
                Text("Батарея", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onBackground)
                Text(b?.let { "${it.percent}% · ${f1(it.tempC)} °C" } ?: "—", fontSize = 26.sp, fontWeight = FontWeight.Bold,
                    color = Load.of(100.0 - (b?.percent ?: 100)).color())
                Text(b?.let { (if (it.charging) "Заряджається" else "Розряд") + (it.currentMa?.let { c -> ", $c мА" } ?: "") } ?: "",
                    color = MaterialTheme.colorScheme.onSurfaceVariant)
                val hours = b?.let { if (!it.charging && (it.currentMa ?: 0) < 0) it.percent / 100.0 * 4500 / -(it.currentMa!!) else null }
                hours?.let { Text("Вистачить приблизно на ${f1(it)} год", color = MaterialTheme.colorScheme.onBackground) }
                if ((b?.tempC ?: 0.0) >= 40) Text("Перегрів! Зменшіть навантаження", color = LevelAlarm, fontWeight = FontWeight.Bold)
            }
            ResourceGauge("RAM", s.memory?.usedPercent ?: 0.0, s.memory?.let { "вільно ${it.availMb} МБ" } ?: "", size = 92.dp)
        }
        ChartCard("CPU застосунку, %", s.cpuHistory, MaterialTheme.colorScheme.primary, "%")
        ChartCard("Пам'ять, %", s.ramHistory, Color(0xFF6A4FB3), "%")
    }
}
