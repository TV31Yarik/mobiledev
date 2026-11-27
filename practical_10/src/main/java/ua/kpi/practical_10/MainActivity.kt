package ua.kpi.practical_10

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.Composable
import java.io.File
import ua.kpi.core.DisplayFor
import ua.kpi.core.PracticalApp
import ua.kpi.network.ApiFactory
import ua.kpi.practical_10.data.FileOfflineStore
import ua.kpi.practical_10.data.OpenMeteoSource
import ua.kpi.practical_10.data.StationApiSource
import ua.kpi.practical_10.data.WindRepository
import ua.kpi.practical_10.ui.AdvancedStationsScreen
import ua.kpi.practical_10.ui.BasicForecastScreen
import ua.kpi.practical_10.ui.HomeworkForecastScreen
import ua.kpi.practical_10.ui.MediumStationsScreen

/**
 * Практичне заняття №10: REST API + Retrofit + Gson.
 * Прогноз вітру — реальне публічне API Open-Meteo, перелік станцій — API диспетчерської.
 */
class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val repository = WindRepository(
            stations = StationApiSource(ApiFactory.stationApi()),
            weather = OpenMeteoSource(ApiFactory.openMeteoApi()),
            offline = FileOfflineStore(File(filesDir, "forecast_offline.json"))
        )
        setContent { AppContent(repository) }
    }
}

@Composable
fun AppContent(repository: WindRepository, initialMode: DisplayFor = DisplayFor.HOMEWORK, autoLoad: Boolean = true) {
    PracticalApp(initialMode = initialMode) { mode ->
        when (mode) {
            DisplayFor.HOMEWORK -> HomeworkForecastScreen(repository, autoLoad)
            DisplayFor.BASIC_LEVEL -> BasicForecastScreen(repository, autoLoad)
            DisplayFor.MIDDLE_LEVEL -> MediumStationsScreen(repository, autoLoad)
            DisplayFor.ADVANCED_LEVEL -> AdvancedStationsScreen(repository, autoLoad)
        }
    }
}
