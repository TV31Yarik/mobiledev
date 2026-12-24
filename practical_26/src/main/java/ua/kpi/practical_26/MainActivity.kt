package ua.kpi.practical_26

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import ua.kpi.core.DisplayFor
import ua.kpi.npp.ui.NppPracticalApp
import ua.kpi.practical_26.monitor.AndroidResourceSource
import ua.kpi.practical_26.monitor.PrefsThemeStore
import ua.kpi.practical_26.monitor.ResourceSource
import ua.kpi.practical_26.monitor.ThemeMode
import ua.kpi.practical_26.monitor.ThemeStore
import ua.kpi.practical_26.ui.AdvancedResourceScreen
import ua.kpi.practical_26.ui.BasicResourceScreen
import ua.kpi.practical_26.ui.HomeworkResourceScreen
import ua.kpi.practical_26.ui.MediumResourceScreen
import ua.kpi.practical_26.viewmodel.ResourceViewModel

/** Практичне заняття №26: моніторинг ресурсів пристрою і налаштування інтерфейсу в реальному часі. */
class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val source = AndroidResourceSource(applicationContext)
        val store = PrefsThemeStore(applicationContext)
        setContent { AppContent(source, store) }
    }
}

/** Один ViewModel на весь застосунок: обрана тема діє на всі екрани одразу. */
@Composable
fun AppContent(source: ResourceSource, store: ThemeStore, initialMode: DisplayFor = DisplayFor.HOMEWORK, autoStart: Boolean = true,
               vm: ResourceViewModel = viewModel { ResourceViewModel(source, store) }) {
    val s by vm.state.collectAsStateWithLifecycle()
    val dark = when (s.theme) { ThemeMode.SYSTEM -> isSystemInDarkTheme(); ThemeMode.LIGHT -> false; ThemeMode.DARK -> true }
    NppPracticalApp(initialMode = initialMode, dark = dark) { mode ->
        when (mode) {
            DisplayFor.HOMEWORK -> HomeworkResourceScreen(vm, autoStart)
            DisplayFor.BASIC_LEVEL -> BasicResourceScreen(vm, autoStart)
            DisplayFor.MIDDLE_LEVEL -> MediumResourceScreen(vm, autoStart)
            DisplayFor.ADVANCED_LEVEL -> AdvancedResourceScreen(vm, autoStart)
        }
    }
}
