package ua.kpi.practical_3

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.Composable
import ua.kpi.core.DisplayFor
import ua.kpi.core.PracticalApp
import ua.kpi.practical_3.composables.AdvancedWindScreen
import ua.kpi.practical_3.composables.BasicWindScreen
import ua.kpi.practical_3.composables.HomeworkWindScreen
import ua.kpi.practical_3.composables.MediumWindScreen

/**
 * Практичне заняття №3: composable-функції, layout (Column/Row/Box),
 * текст, зображення та кнопки на прикладі ВЕС.
 */
class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            AppContent()
        }
    }
}

/**
 * Вміст застосунку: перемикач режимів і екран обраного режиму.
 * Винесено окремо, щоб використовувати і в Activity, і в тестах-скриншотах.
 */
@Composable
fun AppContent(initialMode: DisplayFor = DisplayFor.HOMEWORK) {
    PracticalApp(initialMode = initialMode) { mode ->
        when (mode) {
            DisplayFor.HOMEWORK -> HomeworkWindScreen()
            DisplayFor.BASIC_LEVEL -> BasicWindScreen()
            DisplayFor.MIDDLE_LEVEL -> MediumWindScreen()
            DisplayFor.ADVANCED_LEVEL -> AdvancedWindScreen()
        }
    }
}
