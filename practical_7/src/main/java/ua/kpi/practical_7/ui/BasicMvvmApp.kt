package ua.kpi.practical_7.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import ua.kpi.practical_7.ui.components.MetricTile
import ua.kpi.practical_7.ui.components.NumberInput
import ua.kpi.practical_7.ui.components.ScreenHeader
import ua.kpi.practical_7.viewmodel.BasicWindViewModel

/**
 * Базовий рівень: проста ViewModel із двома значеннями, підключена до UI через StateFlow.
 * Два екрани (введення і перегляд) отримують ту саму ViewModel, тому дані,
 * введені на першому екрані, одразу доступні на другому.
 */
@Composable
fun BasicMvvmApp(vm: BasicWindViewModel = viewModel(), startDestination: String = "input") {
    val navController = rememberNavController()
    // collectAsState перетворює StateFlow у Compose State: UI оновлюється при кожній зміні
    val name by vm.turbineName.collectAsState()
    val speed by vm.windSpeed.collectAsState()

    NavHost(navController, startDestination = startDestination) {
        composable("input") {
            Column(Modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                ScreenHeader("Введення даних", "Значення зберігаються у ViewModel")
                OutlinedTextField(name, vm::onNameChange, label = { Text("Назва турбіни") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                NumberInput(speed, vm::onSpeedChange, "Швидкість вітру, м/с")
                Text("Ви ввели: $name, $speed м/с")
                Button(onClick = { navController.navigate("view") }, modifier = Modifier.fillMaxWidth()) { Text("Переглянути") }
            }
        }
        composable("view") {
            Column(Modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                ScreenHeader(name, "Дані з тієї ж ViewModel")
                MetricTile("Швидкість вітру", "$speed м/с", Modifier.fillMaxWidth())
                MetricTile("Потужність турбіни", vm.powerText(), Modifier.fillMaxWidth())
                OutlinedButton(onClick = { navController.popBackStack() }) { Text("Назад") }
            }
        }
    }
}
