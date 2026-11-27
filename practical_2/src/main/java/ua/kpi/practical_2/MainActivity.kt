package ua.kpi.practical_2

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.Composable
import ua.kpi.core.DisplayFor
import ua.kpi.core.PracticalApp
import ua.kpi.practical_2.composables.AdvancedEnergyApp
import ua.kpi.practical_2.composables.BasicEnergyApp
import ua.kpi.practical_2.composables.HomeworkEnergyApp
import ua.kpi.practical_2.composables.MediumEnergyApp

/**
 * Практичне заняття №2: налаштування Gradle-проєкту, винесення
 * бізнес-логіки (розрахунку потужності ВЕС) в окремі файли пакета data.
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
            DisplayFor.HOMEWORK -> HomeworkEnergyApp()
            DisplayFor.BASIC_LEVEL -> BasicEnergyApp()
            DisplayFor.MIDDLE_LEVEL -> MediumEnergyApp()
            DisplayFor.ADVANCED_LEVEL -> AdvancedEnergyApp()
        }
    }
}
