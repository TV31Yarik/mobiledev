package ua.kpi.practical_13

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.Composable
import ua.kpi.core.DisplayFor
import ua.kpi.core.PracticalApp
import ua.kpi.practical_13.ui.AdvancedFlowScreen
import ua.kpi.practical_13.ui.BasicFlowScreen
import ua.kpi.practical_13.ui.HomeworkFlowScreen
import ua.kpi.practical_13.ui.MediumFlowScreen

/** Практичне заняття №13: Flow та Coroutines для асинхронної обробки даних датчиків ВЕС. */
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
            DisplayFor.HOMEWORK -> HomeworkFlowScreen()
            DisplayFor.BASIC_LEVEL -> BasicFlowScreen()
            DisplayFor.MIDDLE_LEVEL -> MediumFlowScreen()
            DisplayFor.ADVANCED_LEVEL -> AdvancedFlowScreen()
        }
    }
}
