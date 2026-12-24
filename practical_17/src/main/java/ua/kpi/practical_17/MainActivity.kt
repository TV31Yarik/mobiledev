package ua.kpi.practical_17

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.Composable
import ua.kpi.core.DisplayFor
import ua.kpi.core.PracticalApp
import ua.kpi.practical_17.ui.AdvancedSensorScreen
import ua.kpi.practical_17.ui.BasicSensorScreen
import ua.kpi.practical_17.ui.HomeworkBatteryScreen
import ua.kpi.practical_17.ui.MediumSensorScreen
import ua.kpi.sensors.AndroidSensorSource
import ua.kpi.sensors.SensorSource

/**
 * Практичне заняття №17: збір і обробка даних сенсорів у реальному часі.
 * Батарея телефону розглядається як енергетичний об'єкт: її температура, напруга
 * і струм — реальні кіберфізичні показники (як у інвертора чи накопичувача ВЕС).
 */
class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val source = AndroidSensorSource(applicationContext)
        setContent { AppContent(source) }
    }
}

@Composable
fun AppContent(source: SensorSource, initialMode: DisplayFor = DisplayFor.HOMEWORK, autoStart: Boolean = true) {
    PracticalApp(initialMode = initialMode) { mode ->
        when (mode) {
            DisplayFor.HOMEWORK -> HomeworkBatteryScreen(source, autoStart)
            DisplayFor.BASIC_LEVEL -> BasicSensorScreen(source, autoStart)
            DisplayFor.MIDDLE_LEVEL -> MediumSensorScreen(source, autoStart)
            DisplayFor.ADVANCED_LEVEL -> AdvancedSensorScreen(source, autoStart)
        }
    }
}
