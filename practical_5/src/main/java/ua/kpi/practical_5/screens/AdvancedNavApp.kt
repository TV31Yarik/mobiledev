package ua.kpi.practical_5.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import kotlin.random.Random
import ua.kpi.core.data.WindTurbineModel
import ua.kpi.practical_5.components.InfoCard
import ua.kpi.practical_5.components.InfoRow
import ua.kpi.practical_5.components.MenuButton
import ua.kpi.practical_5.components.ScreenTitle
import ua.kpi.practical_5.data.StationState
import ua.kpi.practical_5.navigation.Routes

/**
 * Просунутий рівень: UI поділено на окремі composable-функції (меню, екрани,
 * компоненти з пакета components), бізнес-логіка — StationState (стан оператора
 * і налаштування станції, спільні для всіх екранів), адаптивний layout.
 */
@Composable
fun AdvancedNavApp(startDestination: String = Routes.MENU, state: StationState = remember { StationState() }) {
    val navController = rememberNavController()

    NavHost(navController = navController, startDestination = startDestination) {
        composable(Routes.MENU) { MainMenu(state, navController) }
        composable(Routes.MONITORING) { MonitoringScreen(state) { navController.popBackStack() } }
        composable(Routes.SETTINGS) { SettingsScreen(state) { navController.popBackStack() } }
        composable(Routes.INFO) { InfoScreen { navController.popBackStack() } }
    }
}

/**
 * Обгортка для адаптивності: на широкому екрані (планшет, альбомна орієнтація)
 * вміст обмежується шириною 640 dp і центрується.
 */
@Composable
private fun AdaptiveScreen(content: @Composable () -> Unit) {
    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        Column(
            Modifier.widthIn(max = 640.dp).fillMaxWidth().verticalScroll(rememberScrollState()).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) { content() }
    }
}

/** Головне меню: картка стану користувача й станції та кнопки переходу. */
@Composable
private fun MainMenu(state: StationState, navController: NavHostController) {
    AdaptiveScreen {
        ScreenTitle("ВЕС «Вітер-4»", "Головне меню")
        InfoCard {
            InfoRow("Оператор", state.operatorName)
            InfoRow("Статус", if (state.isOnShift) "на зміні" else "поза зміною")
            InfoRow("Потужність станції", state.formattedPower())
        }
        val items = listOf(
            "Моніторинг" to Routes.MONITORING,
            "Налаштування" to Routes.SETTINGS,
            "Про станцію" to Routes.INFO
        )
        // На широкому екрані кнопки меню розміщуються у два стовпці
        BoxWithConstraints {
            if (maxWidth > 480.dp) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    items.chunked(2).forEach { row ->
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            row.forEach { (title, route) ->
                                MenuButton(title, Modifier.weight(1f)) { navController.navigate(route) }
                            }
                            if (row.size == 1) Box(Modifier.weight(1f))
                        }
                    }
                }
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    items.forEach { (title, route) -> MenuButton(title) { navController.navigate(route) } }
                }
            }
        }
    }
}

/** Моніторинг: показники за поточних налаштувань, кнопка «нового вимірювання». */
@Composable
private fun MonitoringScreen(state: StationState, onBack: () -> Unit) {
    AdaptiveScreen {
        ScreenTitle("Моніторинг", WindTurbineModel.status(state.lastWindSpeed))
        InfoCard {
            InfoRow("Швидкість вітру", "%.1f м/с".format(state.lastWindSpeed))
            InfoRow("Турбін у роботі", "${state.turbineCount}")
            InfoRow("Потужність", state.formattedPower())
        }
        MenuButton("Отримати нові дані") { state.lastWindSpeed = (Random.nextDouble(0.0, 20.0) * 10).toInt() / 10.0 }
        MenuButton("Назад", secondary = true, onClick = onBack)
    }
}

/** Налаштування: зміни одразу видно на інших екранах, бо StationState — спільний стан. */
@Composable
private fun SettingsScreen(state: StationState, onBack: () -> Unit) {
    AdaptiveScreen {
        ScreenTitle("Налаштування")
        OutlinedTextField(
            value = state.operatorName, onValueChange = { state.operatorName = it },
            label = { Text("Ім'я оператора") }, singleLine = true, modifier = Modifier.fillMaxWidth()
        )
        SettingSwitch("На зміні", state.isOnShift) { state.isOnShift = it }
        SettingSwitch("Показувати в МВт", state.showInMegawatts) { state.showInMegawatts = it }
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            OutlinedButton(onClick = { if (state.turbineCount > 1) state.turbineCount-- }) { Text("−") }
            Text("Турбін: ${state.turbineCount}", style = MaterialTheme.typography.titleMedium)
            OutlinedButton(onClick = { state.turbineCount++ }) { Text("+") }
        }
        MenuButton("Готово", onClick = onBack)
    }
}

/** Рядок налаштування з перемикачем. */
@Composable
private fun SettingSwitch(title: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
        Text(title)
        Switch(checked = checked, onCheckedChange = onChange)
    }
}

/** Довідковий екран. */
@Composable
private fun InfoScreen(onBack: () -> Unit) {
    AdaptiveScreen {
        ScreenTitle("Про станцію")
        InfoCard {
            InfoRow("Номінальна потужність турбіни", "2,5 МВт")
            InfoRow("Швидкість увімкнення", "3 м/с")
            InfoRow("Номінальна швидкість", "12 м/с")
            InfoRow("Швидкість вимкнення", "25 м/с")
        }
        MenuButton("Назад", secondary = true, onClick = onBack)
    }
}
