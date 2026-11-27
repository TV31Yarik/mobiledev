package ua.kpi.practical_8.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Button
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import ua.kpi.practical_8.data.repository.StationRepository
import ua.kpi.practical_8.ui.components.ActionButtons
import ua.kpi.practical_8.ui.components.Header
import ua.kpi.practical_8.ui.components.InputField
import ua.kpi.practical_8.ui.components.ListItemCard
import ua.kpi.practical_8.viewmodel.StationViewModel

/**
 * Середній рівень: дві таблиці (турбіни, вимірювання), два джерела даних
 * (Room + віддалений API), розширений DAO (пошук, оновлення, видалення).
 * Список оновлюється в реальному часі через Flow → collectAsState.
 */
@Composable
fun MediumTurbinesScreen(repository: StationRepository, vm: StationViewModel = viewModel(key = "station") { StationViewModel(repository) }) {
    val query by vm.query.collectAsState()
    val turbines by vm.turbines.collectAsState(initial = emptyList())
    val form by vm.form.collectAsState()
    val status by vm.status.collectAsState()
    val loading by vm.loading.collectAsState()

    Column(Modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Header("Турбіни станції", "Room + сервер диспетчерської")
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(onClick = { vm.refresh(force = false) }, enabled = !loading, modifier = Modifier.weight(1f)) { Text("Оновити") }
            OutlinedButton(onClick = { vm.refresh(force = true) }, enabled = !loading, modifier = Modifier.weight(1f)) { Text("З сервера") }
        }
        if (loading) LinearProgressIndicator(Modifier.fillMaxWidth())
        status?.let { Text(it, color = MaterialTheme.colorScheme.secondary, style = MaterialTheme.typography.bodySmall) }

        // Форма додавання / редагування
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            InputField(form.name, { vm.onFormChange(form.copy(name = it)) }, "Назва", Modifier.weight(2f))
            InputField(form.sector, { vm.onFormChange(form.copy(sector = it)) }, "Сектор", Modifier.weight(1f))
            InputField(form.rated, { vm.onFormChange(form.copy(rated = it)) }, "кВт", Modifier.weight(1f), number = true)
        }
        ActionButtons(if (form.editing == null) "Додати турбіну" else "Зберегти зміни", vm::save)

        InputField(query, vm::onQueryChange, "Пошук за назвою або сектором")
        Text("Знайдено: ${turbines.size}", style = MaterialTheme.typography.labelLarge)
        LazyColumn(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            items(turbines, key = { it.id }) { t ->
                ListItemCard(t.name, "Сектор ${t.sector} · %.0f кВт".format(t.ratedPowerKw), onEdit = { vm.edit(t) }, onDelete = { vm.delete(t) })
            }
        }
    }
}
