package ua.kpi.practical_16

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.Composable
import ua.kpi.core.DisplayFor
import ua.kpi.core.PracticalApp
import ua.kpi.geo.MapMode
import ua.kpi.geo.initOsm
import ua.kpi.practical_16.ui.AdvancedGeoScreen
import ua.kpi.practical_16.ui.BasicGeoScreen
import ua.kpi.practical_16.ui.HomeworkGeoScreen
import ua.kpi.practical_16.ui.MediumGeoScreen

/** Практичне заняття №16: GPS і мапа енергетичних об'єктів. */
class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        initOsm(this)
        setContent { AppContent() }
    }
}

/**
 * @param gps true — запитувати дозвіл і отримувати реальні координати (у тестах false)
 */
@Composable
fun AppContent(initialMode: DisplayFor = DisplayFor.HOMEWORK, mapMode: MapMode = MapMode.OSM, gps: Boolean = true) {
    PracticalApp(initialMode = initialMode) { mode ->
        when (mode) {
            DisplayFor.HOMEWORK -> HomeworkGeoScreen(mapMode = mapMode, gps = gps)
            DisplayFor.BASIC_LEVEL -> BasicGeoScreen(mapMode = mapMode, gps = gps)
            DisplayFor.MIDDLE_LEVEL -> MediumGeoScreen(mapMode = mapMode, gps = gps)
            DisplayFor.ADVANCED_LEVEL -> AdvancedGeoScreen(mapMode = mapMode, gps = gps)
        }
    }
}
