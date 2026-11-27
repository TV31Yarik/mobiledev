package ua.kpi.practical_6

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.Composable
import ua.kpi.core.DisplayFor
import ua.kpi.core.PracticalApp
import ua.kpi.practical_6.screens.AdvancedFormScreen
import ua.kpi.practical_6.screens.BasicFormScreen
import ua.kpi.practical_6.screens.HomeworkFormScreen
import ua.kpi.practical_6.screens.MediumFormScreen

/**
 * Практичне заняття №6: форми введення даних, валідація та підказки користувачу
 * (реєстрація турбін і операторів ВЕС).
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
            DisplayFor.HOMEWORK -> HomeworkFormScreen()
            DisplayFor.BASIC_LEVEL -> BasicFormScreen()
            DisplayFor.MIDDLE_LEVEL -> MediumFormScreen()
            DisplayFor.ADVANCED_LEVEL -> AdvancedFormScreen()
        }
    }
}
