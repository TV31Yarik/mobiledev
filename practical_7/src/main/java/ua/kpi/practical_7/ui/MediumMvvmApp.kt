package ua.kpi.practical_7.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.livedata.observeAsState
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import ua.kpi.practical_7.ui.components.MetricTile
import ua.kpi.practical_7.ui.components.NumberInput
import ua.kpi.practical_7.ui.components.ScreenHeader
import ua.kpi.practical_7.viewmodel.MediumWindViewModel
import ua.kpi.practical_7.viewmodel.PowerResult

/**
 * Середній рівень: ViewModel з валідацією та обчисленням похідних величин.
 * StateFlow (значення, результат) + LiveData (помилка). Зміни видно
 * на двох екранах і в різних компонентах (поле, плитки, кнопка).
 */
@Composable
fun MediumMvvmApp(vm: MediumWindViewModel = viewModel(), startDestination: String = "input") {
    val navController = rememberNavController()
    val speed by vm.speed.collectAsState()
    val diameter by vm.diameter.collectAsState()
    val result by vm.result.collectAsState()
    // observeAsState — адаптер LiveData → Compose State
    val error by vm.error.observeAsState()

    NavHost(navController, startDestination = startDestination) {
        composable("input") {
            Column(Modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                ScreenHeader("Параметри турбіни", "Результат перераховується під час введення")
                NumberInput(speed, vm::onSpeedChange, "Швидкість вітру, м/с", hint = "0–60 м/с")
                NumberInput(diameter, vm::onDiameterChange, "Діаметр ротора, м", hint = "10–250 м")
                error?.let { Text(it, color = MaterialTheme.colorScheme.error) }
                ResultTiles(result)
                // Кнопка активна лише за коректних даних — ще одна залежність від стану
                Button(onClick = { navController.navigate("details") }, enabled = result != null, modifier = Modifier.fillMaxWidth()) {
                    Text("Детальніше")
                }
            }
        }
        composable("details") {
            Column(Modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                ScreenHeader("Детальний розрахунок", "v = $speed м/с, D = $diameter м")
                result?.let { r ->
                    MetricTile("Площа ротора", "%.0f м²".format(r.sweptArea), Modifier.fillMaxWidth())
                    MetricTile("Потужність потоку (Cp = 0,4)", "%.0f кВт".format(r.powerKw), Modifier.fillMaxWidth())
                    MetricTile("За характеристикою турбіни 2,5 МВт", "%.0f кВт".format(r.turbinePowerKw), Modifier.fillMaxWidth())
                    MetricTile("Стан", r.status, Modifier.fillMaxWidth())
                }
                OutlinedButton(onClick = { navController.popBackStack() }) { Text("Назад") }
            }
        }
    }
}

/** Плитки з короткими результатами. */
@Composable
private fun ResultTiles(result: PowerResult?) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        MetricTile("Потужність", result?.let { "%.0f кВт".format(it.turbinePowerKw) } ?: "—", Modifier.weight(1f))
        MetricTile("Стан", result?.status ?: "—", Modifier.weight(1f))
    }
}
