package ua.kpi.practical_25

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.Composable
import androidx.lifecycle.viewmodel.compose.viewModel
import ua.kpi.core.DisplayFor
import ua.kpi.npp.data.DoseReading
import ua.kpi.npp.data.NppData
import ua.kpi.npp.ui.NppPracticalApp
import ua.kpi.practical_25.data.FileReadingsRepository
import ua.kpi.practical_25.data.ReadingsRepository
import ua.kpi.practical_25.ui.CalculatorScreen
import ua.kpi.practical_25.ui.ConverterScreen
import ua.kpi.practical_25.ui.JournalNav
import ua.kpi.practical_25.ui.MonitoringScreen
import ua.kpi.practical_25.viewmodel.CalculatorViewModel
import ua.kpi.practical_25.viewmodel.JournalViewModel
import ua.kpi.practical_25.viewmodel.MonitoringViewModel
import java.io.File

/** Практичне заняття №25: застосунок, функції якого покрито unit-, інтеграційними та UI-тестами. */
class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val journal = FileReadingsRepository(File(filesDir, "readings.csv"))
        setContent { AppContent(journal, LiveSimulatedRepository()) }
    }
}

/** Імітація мережі ПРК для моніторингу: кожне опитування «відкриває» ще одну годину архіву. */
class LiveSimulatedRepository(private val startHour: Int = 26) : ReadingsRepository {
    private val all = NppData.readings(72)
    private var hour = startHour
    override suspend fun all(): List<DoseReading> { hour++; return all.filter { it.timeMillis < all.first().timeMillis + hour * 3_600_000L } }
    override suspend fun add(r: DoseReading) = Unit
}

@Composable
fun AppContent(journal: ReadingsRepository, live: ReadingsRepository, initialMode: DisplayFor = DisplayFor.HOMEWORK) {
    NppPracticalApp(initialMode = initialMode) { mode ->
        when (mode) {
            DisplayFor.HOMEWORK -> CalculatorScreen(viewModel { CalculatorViewModel() })
            DisplayFor.BASIC_LEVEL -> ConverterScreen()
            DisplayFor.MIDDLE_LEVEL -> JournalNav(viewModel { JournalViewModel(journal) })
            DisplayFor.ADVANCED_LEVEL -> MonitoringScreen(viewModel { MonitoringViewModel(live, 2_000) })
        }
    }
}
