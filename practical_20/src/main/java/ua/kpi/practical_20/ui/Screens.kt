package ua.kpi.practical_20.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import ua.kpi.practical_20.components.ArcGauge
import ua.kpi.practical_20.components.MeterStyle
import ua.kpi.practical_20.components.TiltBubble
import ua.kpi.practical_20.components.VectorCompass
import ua.kpi.practical_20.components.VectorValue
import ua.kpi.practical_20.components.VibrationMeter
import ua.kpi.practical_20.viewmodel.ComponentsViewModel
import ua.kpi.sensors.SensorSource

/** Палітра, з якої користувач обирає колір компонентів. */
val PALETTE = listOf(Color(0xFF1565C0), Color(0xFF2E7D32), Color(0xFF6A1B9A), Color(0xFFEF6C00), Color(0xFF00838F))

@Composable
private fun Header(title: String, subtitle: String) {
    Column(Modifier.fillMaxWidth()) {
        Text(title, style = MaterialTheme.typography.headlineSmall, color = MaterialTheme.colorScheme.primary)
        Text(subtitle, style = MaterialTheme.typography.bodySmall)
    }
}

@Composable
private fun AutoStart(vm: ComponentsViewModel, enabled: Boolean) {
    if (!enabled) return
    DisposableEffect(Unit) { vm.start(); onDispose { vm.stop() } }
}

/** Вибір кольору (кружечки палітри). */
@Composable
private fun ColorPicker(selected: Int, onSelect: (Int) -> Unit) {
    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
        Text("Колір:")
        PALETTE.forEachIndexed { i, c ->
            Box(Modifier.size(if (i == selected) 34.dp else 28.dp).background(c, CircleShape)
                .border(if (i == selected) 3.dp else 0.dp, Color.White, CircleShape).clickable { onSelect(i) })
        }
    }
}

/** Базовий рівень: індикатор нахилу — бульбашка зміщується відповідно до нахилу телефону. */
@Composable
fun BasicComponentScreen(source: SensorSource, autoStart: Boolean = true, vm: ComponentsViewModel = viewModel(key = "basic") { ComponentsViewModel(source) }) {
    val v by vm.values.collectAsState()
    AutoStart(vm, autoStart)
    Column(Modifier.fillMaxSize().padding(16.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Header("Рівень нахилу", "Акселерометр → зміщення бульбашки (TiltBubble)")
        TiltBubble(v.accel[0], v.accel[1], size = 260.dp)
        Text("Нахил: %.1f°  ·  X %.2f  Y %.2f м/с²".format(v.tiltDeg, v.accel[0], v.accel[1]), style = MaterialTheme.typography.titleMedium)
        Text("Покладіть телефон на поверхню: зелена бульбашка в центрі — горизонтально (як при монтажі обладнання).",
            style = MaterialTheme.typography.bodySmall)
    }
}

/** Середній рівень: кругові шкали нахилу і прискорення з плавною анімацією. */
@Composable
fun MediumComponentScreen(source: SensorSource, autoStart: Boolean = true, vm: ComponentsViewModel = viewModel(key = "medium") { ComponentsViewModel(source) }) {
    val v by vm.values.collectAsState()
    AutoStart(vm, autoStart)
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Header("Шкали сенсорів", "ArcGauge: Canvas + animateFloatAsState")
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            ArcGauge(v.tiltDeg, 90f, "нахил", "°", size = 160.dp, warn = 30f)
            ArcGauge(v.accelMagnitude, 20f, "прискорення", "м/с²", size = 160.dp, color = Color(0xFF2E7D32), warn = 14f)
        }
        TiltBubble(v.accel[0], v.accel[1], size = 160.dp, color = Color(0xFF6A1B9A))
        Text("Червона точка на шкалі — поріг; при його перевищенні шкала змінює колір.", style = MaterialTheme.typography.bodySmall)
    }
}

/**
 * Просунутий рівень: векторний компас — акселерометр, гіроскоп і магнітний курс одночасно;
 * налаштування кольору й масштабу.
 */
@Composable
fun AdvancedComponentScreen(source: SensorSource, autoStart: Boolean = true, vm: ComponentsViewModel = viewModel(key = "advanced") { ComponentsViewModel(source) }) {
    val v by vm.values.collectAsState()
    val s by vm.settings.collectAsState()
    AutoStart(vm, autoStart)
    val accelColor = PALETTE[s.colorIndex]
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Header("Векторний компас", "Акселерометр + гіроскоп + магнітометр")
        VectorCompass(
            listOf(
                VectorValue("Прискорення", v.accel[0], v.accel[1], accelColor),
                VectorValue("Обертання", v.gyro[0] * 10, v.gyro[1] * 10, Color(0xFFEF6C00))
            ),
            headingDeg = v.headingDeg, size = 280.dp, scale = s.scale
        )
        Text("Курс %.0f° · прискорення XY %.2f · гіроскоп Z %.2f рад/с".format(v.headingDeg, kotlin.math.hypot(v.accel[0], v.accel[1]), v.gyro[2]),
            style = MaterialTheme.typography.bodySmall)
        Text("■ прискорення   ■ обертання (×10)", color = accelColor, style = MaterialTheme.typography.labelLarge)
        ColorPicker(s.colorIndex, vm::setColor)
        Text("Масштаб векторів ×%.1f".format(s.scale))
        Slider(s.scale, vm::setScale, valueRange = 0.5f..3f)
    }
}

/**
 * ДЗ: індикатор вібрації гондоли турбіни з налаштуваннями — колір, розмір, стиль, поріг тривоги.
 */
@Composable
fun HomeworkComponentScreen(source: SensorSource, autoStart: Boolean = true, vm: ComponentsViewModel = viewModel(key = "homework") { ComponentsViewModel(source) }) {
    val v by vm.values.collectAsState()
    val s by vm.settings.collectAsState()
    AutoStart(vm, autoStart)
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Header("Вібрація гондоли", "VibrationMeter — компонент з налаштуваннями")
        VibrationMeter(v.vibration, v.vibrationHistory, style = s.style, color = PALETTE[s.colorIndex], size = s.sizeDp.dp, alarm = s.alarm)
        Text("Відхилення |a| від g: %.2f м/с² · поріг %.1f".format(v.vibration, s.alarm), style = MaterialTheme.typography.bodySmall)
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            MeterStyle.entries.forEach { st ->
                if (st == s.style) Button(onClick = { vm.setStyle(st) }) { Text(st.title) } else OutlinedButton(onClick = { vm.setStyle(st) }) { Text(st.title) }
            }
        }
        ColorPicker(s.colorIndex, vm::setColor)
        Text("Розмір: ${s.sizeDp} dp")
        Slider(s.sizeDp.toFloat(), { vm.setSize(it.toInt()) }, valueRange = 140f..300f)
        Text("Поріг тривоги: %.1f м/с²".format(s.alarm))
        Slider(s.alarm, vm::setAlarm, valueRange = 0.5f..5f)
    }
}
