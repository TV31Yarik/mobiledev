package ua.kpi.practical_5.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import ua.kpi.practical_5.navigation.Routes

/**
 * Базовий рівень: головне меню з заголовком і двома кнопками,
 * які ведуть на прості екрани-заглушки. Навігація — NavController + NavHost.
 */
@Composable
fun BasicNavApp(startDestination: String = Routes.MENU) {
    // NavController керує стеком екранів (back stack)
    val navController = rememberNavController()

    NavHost(navController = navController, startDestination = startDestination) {
        composable(Routes.MENU) {
            Column(
                modifier = Modifier.fillMaxSize().padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(16.dp, Alignment.CenterVertically)
            ) {
                Text("ВЕС «Вітер-4»", style = MaterialTheme.typography.headlineSmall)
                Text("Головне меню")
                Button(onClick = { navController.navigate(Routes.MONITORING) }) { Text("Моніторинг станції") }
                Button(onClick = { navController.navigate(Routes.INFO) }) { Text("Про станцію") }
            }
        }
        composable(Routes.MONITORING) {
            StubScreen("Моніторинг станції", "Тут буде відображатися поточна потужність турбін") { navController.popBackStack() }
        }
        composable(Routes.INFO) {
            StubScreen("Про станцію", "20 турбін по 2,5 МВт, встановлена потужність 50 МВт") { navController.popBackStack() }
        }
    }
}

/** Екран-заглушка: заголовок, текст і кнопка повернення до меню. */
@Composable
private fun StubScreen(title: String, text: String, onBack: () -> Unit) {
    Column(
        modifier = Modifier.fillMaxSize().padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(16.dp, Alignment.CenterVertically)
    ) {
        Text(title, style = MaterialTheme.typography.headlineSmall)
        Text(text)
        OutlinedButton(onClick = onBack) { Text("Назад до меню") }
    }
}
