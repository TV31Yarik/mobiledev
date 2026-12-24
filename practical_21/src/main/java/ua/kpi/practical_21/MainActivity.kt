package ua.kpi.practical_21

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.Composable
import ua.kpi.core.DisplayFor
import ua.kpi.npp.ui.NppPracticalApp
import ua.kpi.practical_21.ui.AdvancedAnimationScreen
import ua.kpi.practical_21.ui.BasicAnimationScreen
import ua.kpi.practical_21.ui.HomeworkAnimationScreen
import ua.kpi.practical_21.ui.MediumAnimationScreen
import ua.kpi.practical_21.viewmodel.DoseFeed
import ua.kpi.practical_21.viewmodel.SimulatedDoseFeed
import ua.kpi.sensors.AndroidSensorSource
import ua.kpi.sensors.SensorSource

/** Практичне заняття №21: анімація та динамічна візуалізація змін даних (АЕС, варіант 4). */
class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val source = AndroidSensorSource(applicationContext)
        setContent { AppContent(source, SimulatedDoseFeed()) }
    }
}

@Composable
fun AppContent(source: SensorSource, feed: DoseFeed, initialMode: DisplayFor = DisplayFor.HOMEWORK, autoStart: Boolean = true) {
    NppPracticalApp(initialMode = initialMode) { mode ->
        when (mode) {
            DisplayFor.HOMEWORK -> HomeworkAnimationScreen(feed, autoStart)
            DisplayFor.BASIC_LEVEL -> BasicAnimationScreen(source, autoStart)
            DisplayFor.MIDDLE_LEVEL -> MediumAnimationScreen(source, autoStart)
            DisplayFor.ADVANCED_LEVEL -> AdvancedAnimationScreen(source, autoStart)
        }
    }
}
