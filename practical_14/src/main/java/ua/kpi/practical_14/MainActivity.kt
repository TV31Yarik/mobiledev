package ua.kpi.practical_14

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.Composable
import ua.kpi.core.DisplayFor
import ua.kpi.core.PracticalApp
import ua.kpi.geo.MapMode
import ua.kpi.geo.initOsm
import ua.kpi.practical_14.ui.AdvancedListMapScreen
import ua.kpi.practical_14.ui.BasicListScreen
import ua.kpi.practical_14.ui.HomeworkListScreen
import ua.kpi.practical_14.ui.MediumListScreen

/** Практичне заняття №14: динамічні списки (LazyColumn) і мапа енергетичних об'єктів. */
class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        initOsm(this)
        setContent { AppContent() }
    }
}

@Composable
fun AppContent(initialMode: DisplayFor = DisplayFor.HOMEWORK, mapMode: MapMode = MapMode.OSM) {
    PracticalApp(initialMode = initialMode) { mode ->
        when (mode) {
            DisplayFor.HOMEWORK -> HomeworkListScreen()
            DisplayFor.BASIC_LEVEL -> BasicListScreen()
            DisplayFor.MIDDLE_LEVEL -> MediumListScreen()
            DisplayFor.ADVANCED_LEVEL -> AdvancedListMapScreen(initialMapMode = mapMode)
        }
    }
}
