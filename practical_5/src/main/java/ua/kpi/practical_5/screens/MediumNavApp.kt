package ua.kpi.practical_5.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import ua.kpi.practical_5.data.forecastTurbineKw
import ua.kpi.practical_5.navigation.Routes

/**
 * Середній рівень: третій екран із формою, передача даних між екранами
 * через аргумент маршруту (forecast/{speed}) та повернення результату
 * на головний екран через SavedStateHandle — меню оновлюється автоматично.
 */
@Composable
fun MediumNavApp(startDestination: String = Routes.MENU) {
    val navController = rememberNavController()

    NavHost(navController = navController, startDestination = startDestination) {
        composable(Routes.MENU) { entry ->
            // Результат, який повертає екран прогнозу; StateFlow → State для Compose
            val lastResult by entry.savedStateHandle.getStateFlow(Routes.KEY_RESULT, "ще не розраховано").collectAsState()
            Column(Modifier.fillMaxSize().padding(24.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text("ВЕС «Вітер-4» — меню", style = MaterialTheme.typography.headlineSmall)
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("Останній прогноз:")
                    Text(lastResult, color = MaterialTheme.colorScheme.secondary)
                }
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(onClick = { navController.navigate(Routes.MONITORING) }, modifier = Modifier.weight(1f)) { Text("Моніторинг") }
                    Button(onClick = { navController.navigate(Routes.INFO) }, modifier = Modifier.weight(1f)) { Text("Інформація") }
                }
                Button(onClick = { navController.navigate(Routes.INPUT) }, modifier = Modifier.fillMaxWidth()) { Text("Прогноз потужності") }
            }
        }
        composable(Routes.MONITORING) {
            SimpleScreen("Моніторинг", listOf("Турбін у роботі" to "18 / 20", "Швидкість вітру" to "9,4 м/с")) { navController.popBackStack() }
        }
        composable(Routes.INFO) {
            SimpleScreen("Інформація", listOf("Тип турбін" to "2,5 МВт", "Діаметр ротора" to "90 м")) { navController.popBackStack() }
        }
        composable(Routes.INPUT) {
            // Третій екран: форма введення швидкості вітру
            var speed by remember { mutableStateOf("10") }
            val parsed = speed.replace(',', '.').toFloatOrNull()
            Column(Modifier.fillMaxSize().padding(24.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text("Прогноз потужності", style = MaterialTheme.typography.headlineSmall)
                OutlinedTextField(
                    value = speed, onValueChange = { speed = it },
                    label = { Text("Прогноз швидкості вітру, м/с") },
                    isError = parsed == null, singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier.fillMaxWidth()
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(onClick = { navController.popBackStack() }) { Text("Назад") }
                    // Передача даних: значення стає частиною маршруту forecast/{speed}
                    Button(onClick = { parsed?.let { navController.navigate(Routes.forecast(it)) } }, enabled = parsed != null) {
                        Text("Розрахувати")
                    }
                }
            }
        }
        composable(
            route = Routes.FORECAST,
            arguments = listOf(navArgument(Routes.ARG_SPEED) { type = NavType.FloatType; defaultValue = 10f })
        ) { entry ->
            // Отримання аргументу з маршруту
            val speed = entry.arguments?.getFloat(Routes.ARG_SPEED) ?: 0f
            val powerKw = forecastTurbineKw(speed)
            Column(Modifier.fillMaxSize().padding(24.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text("Результат прогнозу", style = MaterialTheme.typography.headlineSmall)
                Text("Швидкість вітру: %.1f м/с".format(speed))
                Text("Потужність турбіни: %.0f кВт".format(powerKw))
                Text("Потужність станції: %.1f МВт".format(powerKw * 20 / 1000))
                Button(onClick = {
                    // Повертаємо результат у меню і закриваємо екрани форми та прогнозу
                    navController.getBackStackEntry(Routes.MENU).savedStateHandle[Routes.KEY_RESULT] =
                        "%.1f МВт при %.1f м/с".format(powerKw * 20 / 1000, speed)
                    navController.popBackStack(Routes.MENU, inclusive = false)
                }) { Text("Зберегти й повернутися в меню") }
            }
        }
    }
}

/** Простий екран зі списком пар «назва — значення» та кнопкою «Назад». */
@Composable
private fun SimpleScreen(title: String, rows: List<Pair<String, String>>, onBack: () -> Unit) {
    Column(Modifier.fillMaxSize().padding(24.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text(title, style = MaterialTheme.typography.headlineSmall)
        rows.forEach { (label, value) ->
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text(label); Text(value)
            }
        }
        OutlinedButton(onClick = onBack) { Text("Назад") }
    }
}
