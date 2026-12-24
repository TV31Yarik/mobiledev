package ua.kpi.practical_19

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.Composable
import ua.kpi.core.DisplayFor
import ua.kpi.core.PracticalApp
import ua.kpi.practical_19.ui.AdvancedChartScreen
import ua.kpi.practical_19.ui.BasicChartScreen
import ua.kpi.practical_19.ui.HomeworkChartScreen
import ua.kpi.practical_19.ui.MediumChartScreen

/** Практичне заняття №19: графіки й діаграми енергоспоживання власних потреб ВЕС. */
class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent { AppContent() }
    }
}

@Composable
fun AppContent(initialMode: DisplayFor = DisplayFor.HOMEWORK) {
    PracticalApp(initialMode = initialMode) { mode ->
        when (mode) {
            DisplayFor.HOMEWORK -> HomeworkChartScreen()
            DisplayFor.BASIC_LEVEL -> BasicChartScreen()
            DisplayFor.MIDDLE_LEVEL -> MediumChartScreen()
            DisplayFor.ADVANCED_LEVEL -> AdvancedChartScreen()
        }
    }
}
