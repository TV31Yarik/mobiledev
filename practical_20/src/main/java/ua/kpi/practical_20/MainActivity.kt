package ua.kpi.practical_20

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.Composable
import ua.kpi.core.DisplayFor
import ua.kpi.core.PracticalApp
import ua.kpi.practical_20.ui.AdvancedComponentScreen
import ua.kpi.practical_20.ui.BasicComponentScreen
import ua.kpi.practical_20.ui.HomeworkComponentScreen
import ua.kpi.practical_20.ui.MediumComponentScreen
import ua.kpi.sensors.AndroidSensorSource
import ua.kpi.sensors.SensorSource

/** Практичне заняття №20: користувацькі Compose-компоненти для сенсорів телефону. */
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
            DisplayFor.HOMEWORK -> HomeworkComponentScreen(source, autoStart)
            DisplayFor.BASIC_LEVEL -> BasicComponentScreen(source, autoStart)
            DisplayFor.MIDDLE_LEVEL -> MediumComponentScreen(source, autoStart)
            DisplayFor.ADVANCED_LEVEL -> AdvancedComponentScreen(source, autoStart)
        }
    }
}
