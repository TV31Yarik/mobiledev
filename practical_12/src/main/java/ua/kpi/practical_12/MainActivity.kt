package ua.kpi.practical_12

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.Composable
import java.io.File
import ua.kpi.core.DisplayFor
import ua.kpi.core.PracticalApp
import ua.kpi.network.ApiFactory
import ua.kpi.practical_12.data.AndroidNetworkMonitor
import ua.kpi.practical_12.data.DemoNetworkMonitor
import ua.kpi.practical_12.data.StationDataRepository
import ua.kpi.practical_12.errors.ErrorHandler
import ua.kpi.practical_12.errors.FileErrorLogger
import ua.kpi.practical_12.errors.HttpErrorLoggingInterceptor
import ua.kpi.practical_12.ui.AdvancedErrorsScreen
import ua.kpi.practical_12.ui.BasicErrorsScreen
import ua.kpi.practical_12.ui.HomeworkErrorsScreen
import ua.kpi.practical_12.ui.MediumErrorsScreen

/** Залежності ПЗ12. */
class AppDependencies(val repository: StationDataRepository, val monitor: DemoNetworkMonitor)

/**
 * Практичне заняття №12: обробка помилок мережевих запитів.
 * Журнал помилок пишеться у файл filesDir/network_errors.log.
 */
class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val logger = FileErrorLogger(File(filesDir, "network_errors.log"))
        val monitor = DemoNetworkMonitor(AndroidNetworkMonitor(this))
        val api = ApiFactory.stationApi(HttpErrorLoggingInterceptor(logger))
        setContent { AppContent(AppDependencies(StationDataRepository(api, monitor, ErrorHandler(logger)), monitor)) }
    }
}

@Composable
fun AppContent(deps: AppDependencies, initialMode: DisplayFor = DisplayFor.HOMEWORK) {
    PracticalApp(initialMode = initialMode) { mode ->
        when (mode) {
            DisplayFor.HOMEWORK -> HomeworkErrorsScreen(deps)
            DisplayFor.BASIC_LEVEL -> BasicErrorsScreen(deps)
            DisplayFor.MIDDLE_LEVEL -> MediumErrorsScreen(deps)
            DisplayFor.ADVANCED_LEVEL -> AdvancedErrorsScreen(deps)
        }
    }
}
