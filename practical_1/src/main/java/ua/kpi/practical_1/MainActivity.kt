package ua.kpi.practical_1

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.Composable
import ua.kpi.core.DisplayFor
import ua.kpi.core.PracticalApp
import ua.kpi.practical_1.composables.WindHomeworkScreen
import ua.kpi.practical_1.composables.WindAppLevel1
import ua.kpi.practical_1.composables.WindAppLevel2
import ua.kpi.practical_1.composables.WindAppLevel3

/**
 * Практичне заняття №1: перший застосунок на Jetpack Compose.
 * Тема варіанту: моніторинг вітрової електростанції (ВЕС).
 */
class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        // setContent замінює XML-розмітку: інтерфейс описується Composable-функціями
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
        // Відображаємо екран відповідно до обраного режиму
        when (mode) {
            DisplayFor.HOMEWORK -> WindHomeworkScreen()
            DisplayFor.BASIC_LEVEL -> WindAppLevel1()
            DisplayFor.MIDDLE_LEVEL -> WindAppLevel2()
            DisplayFor.ADVANCED_LEVEL -> WindAppLevel3()
        }
    }
}
