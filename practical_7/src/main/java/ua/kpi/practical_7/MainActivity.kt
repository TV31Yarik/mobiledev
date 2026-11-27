package ua.kpi.practical_7

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.Composable
import ua.kpi.core.DisplayFor
import ua.kpi.core.PracticalApp
import ua.kpi.practical_7.ui.AdvancedMvvmScreen
import ua.kpi.practical_7.ui.BasicMvvmApp
import ua.kpi.practical_7.ui.HomeworkStationScreen
import ua.kpi.practical_7.ui.MediumMvvmApp

/**
 * Практичне заняття №7: архітектура MVVM.
 * Пакети: ui — Composable-екрани (View), viewmodel — ViewModel (стан і дії),
 * domain — бізнес-логіка та джерела даних (Model).
 */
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
            DisplayFor.HOMEWORK -> HomeworkStationScreen()
            DisplayFor.BASIC_LEVEL -> BasicMvvmApp()
            DisplayFor.MIDDLE_LEVEL -> MediumMvvmApp()
            DisplayFor.ADVANCED_LEVEL -> AdvancedMvvmScreen()
        }
    }
}
