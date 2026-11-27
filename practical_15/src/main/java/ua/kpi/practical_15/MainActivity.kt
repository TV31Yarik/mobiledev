package ua.kpi.practical_15

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.Composable
import ua.kpi.core.DisplayFor
import ua.kpi.core.PracticalApp
import ua.kpi.practical_15.ui.AdvancedFilterScreen
import ua.kpi.practical_15.ui.BasicFilterScreen
import ua.kpi.practical_15.ui.HomeworkFilterScreen
import ua.kpi.practical_15.ui.MediumFilterScreen

/** Практичне заняття №15: пошук, фільтрація і сортування динамічних списків. */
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
            DisplayFor.HOMEWORK -> HomeworkFilterScreen()
            DisplayFor.BASIC_LEVEL -> BasicFilterScreen()
            DisplayFor.MIDDLE_LEVEL -> MediumFilterScreen()
            DisplayFor.ADVANCED_LEVEL -> AdvancedFilterScreen()
        }
    }
}
