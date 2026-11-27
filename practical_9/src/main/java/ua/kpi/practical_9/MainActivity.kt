package ua.kpi.practical_9

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.Composable
import java.io.File
import ua.kpi.core.DisplayFor
import ua.kpi.core.PracticalApp
import ua.kpi.network.ApiFactory
import ua.kpi.practical_9.data.BasicTaskRepository
import ua.kpi.practical_9.data.TaskRepository
import ua.kpi.practical_9.data.source.JsonFileTaskDataSource
import ua.kpi.practical_9.data.source.RetrofitTaskDataSource
import ua.kpi.practical_9.ui.AdvancedTasksScreen
import ua.kpi.practical_9.ui.BasicTasksScreen
import ua.kpi.practical_9.ui.HomeworkTasksScreen
import ua.kpi.practical_9.ui.MediumTasksScreen

/**
 * Практичне заняття №9: патерн Repository та Data Source на прикладі
 * журналу технічного обслуговування турбін ВЕС.
 * Шари: UI (Compose) → ViewModel → Repository → Data Source (файл / REST API).
 */
class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val deps = AppDependencies(
            basic = BasicTaskRepository(JsonFileTaskDataSource(File(filesDir, "basic_tasks.json"))),
            tasks = TaskRepository(
                local = JsonFileTaskDataSource(File(filesDir, "tasks_cache.json")),
                remote = RetrofitTaskDataSource(ApiFactory.stationApi())
            )
        )
        setContent { AppContent(deps) }
    }
}

@Composable
fun AppContent(deps: AppDependencies, initialMode: DisplayFor = DisplayFor.HOMEWORK, autoLoad: Boolean = true) {
    PracticalApp(initialMode = initialMode) { mode ->
        when (mode) {
            DisplayFor.HOMEWORK -> HomeworkTasksScreen(deps.tasks, autoLoad)
            DisplayFor.BASIC_LEVEL -> BasicTasksScreen(deps.basic)
            DisplayFor.MIDDLE_LEVEL -> MediumTasksScreen(deps.tasks, autoLoad)
            DisplayFor.ADVANCED_LEVEL -> AdvancedTasksScreen(deps.tasks, autoLoad)
        }
    }
}
