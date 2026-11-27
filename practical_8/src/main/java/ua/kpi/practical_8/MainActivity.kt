package ua.kpi.practical_8

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.Composable
import androidx.lifecycle.lifecycleScope
import kotlinx.coroutines.launch
import ua.kpi.core.DisplayFor
import ua.kpi.core.PracticalApp
import ua.kpi.practical_8.data.local.WindDatabase
import ua.kpi.practical_8.data.remote.RemoteStationApi
import ua.kpi.practical_8.data.repository.OfflineFirstStationRepository
import ua.kpi.practical_8.data.repository.RoomReadingRepository
import ua.kpi.practical_8.ui.AdvancedAnalyticsScreen
import ua.kpi.practical_8.ui.BasicReadingsScreen
import ua.kpi.practical_8.ui.HomeworkReadingsScreen
import ua.kpi.practical_8.ui.MediumTurbinesScreen

/**
 * Практичне заняття №8: локальне сховище Room для енергетичних параметрів ВЕС.
 * Activity створює БД і репозиторії, а екрани отримують їх через AppDependencies.
 */
class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val db = WindDatabase.get(this)
        val deps = AppDependencies(
            readings = RoomReadingRepository(db.readingDao()),
            station = OfflineFirstStationRepository(db.stationDao(), RemoteStationApi())
        )
        // Початкове заповнення: якщо кеш порожній — дані завантажуються з «сервера»
        lifecycleScope.launch { deps.station.refresh(force = false) }
        setContent { AppContent(deps) }
    }
}

@Composable
fun AppContent(deps: AppDependencies, initialMode: DisplayFor = DisplayFor.HOMEWORK) {
    PracticalApp(initialMode = initialMode) { mode ->
        when (mode) {
            DisplayFor.HOMEWORK -> HomeworkReadingsScreen(deps.readings)
            DisplayFor.BASIC_LEVEL -> BasicReadingsScreen(deps.readings)
            DisplayFor.MIDDLE_LEVEL -> MediumTurbinesScreen(deps.station)
            DisplayFor.ADVANCED_LEVEL -> AdvancedAnalyticsScreen(deps.station)
        }
    }
}
