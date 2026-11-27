package ua.kpi.practical_4

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.Composable
import ua.kpi.core.DisplayFor
import ua.kpi.core.PracticalApp
import ua.kpi.practical_4.composables.AdvancedAuthScreen
import ua.kpi.practical_4.composables.BasicLoginScreen
import ua.kpi.practical_4.composables.HomeworkAuthApp
import ua.kpi.practical_4.composables.MediumAuthScreen

/**
 * Практичне заняття №4: екрани авторизації та реєстрації
 * користувачів (операторів) вітрової електростанції.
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
            DisplayFor.HOMEWORK -> HomeworkAuthApp()
            DisplayFor.BASIC_LEVEL -> BasicLoginScreen()
            DisplayFor.MIDDLE_LEVEL -> MediumAuthScreen()
            DisplayFor.ADVANCED_LEVEL -> AdvancedAuthScreen()
        }
    }
}
