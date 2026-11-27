package ua.kpi.practical_5

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.Composable
import ua.kpi.core.DisplayFor
import ua.kpi.core.PracticalApp
import ua.kpi.practical_5.screens.AdvancedNavApp
import ua.kpi.practical_5.screens.BasicNavApp
import ua.kpi.practical_5.screens.HomeworkNavApp
import ua.kpi.practical_5.screens.MediumNavApp

/**
 * Практичне заняття №5: головне меню застосунку ВЕС і навігація між екранами
 * за допомогою Jetpack Navigation Component (NavController + NavHost).
 */
class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent { AppContent() }
    }
}

/** Перемикач рівнів і відповідний навігаційний граф (кожен рівень має свій NavHost). */
@Composable
fun AppContent(initialMode: DisplayFor = DisplayFor.HOMEWORK) {
    PracticalApp(initialMode = initialMode) { mode ->
        when (mode) {
            DisplayFor.HOMEWORK -> HomeworkNavApp()
            DisplayFor.BASIC_LEVEL -> BasicNavApp()
            DisplayFor.MIDDLE_LEVEL -> MediumNavApp()
            DisplayFor.ADVANCED_LEVEL -> AdvancedNavApp()
        }
    }
}
