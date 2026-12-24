package ua.kpi.practical_22

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.Composable
import ua.kpi.core.DisplayFor
import ua.kpi.npp.ui.NppPracticalApp
import ua.kpi.practical_22.data.JournalRepository
import ua.kpi.practical_22.ui.AdvancedAnalyticsScreen
import ua.kpi.practical_22.ui.BasicCsvScreen
import ua.kpi.practical_22.ui.HomeworkJournalScreen
import ua.kpi.practical_22.ui.MediumJsonScreen
import java.io.File

/** Практичне заняття №22: CSV і JSON для зберігання та аналізу даних АЕС. */
class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        // Внутрішнє сховище: /data/data/ua.kpi.practical_22/files/journal — доступне лише цьому застосунку
        val repo = JournalRepository(File(filesDir, "journal"))
        setContent { AppContent(repo) }
    }
}

@Composable
fun AppContent(repo: JournalRepository, initialMode: DisplayFor = DisplayFor.HOMEWORK, autoLoad: Boolean = true) {
    NppPracticalApp(initialMode = initialMode) { mode ->
        when (mode) {
            DisplayFor.HOMEWORK -> HomeworkJournalScreen(repo, autoLoad)
            DisplayFor.BASIC_LEVEL -> BasicCsvScreen(repo, autoLoad)
            DisplayFor.MIDDLE_LEVEL -> MediumJsonScreen(repo, autoLoad)
            DisplayFor.ADVANCED_LEVEL -> AdvancedAnalyticsScreen(repo, autoLoad)
        }
    }
}
