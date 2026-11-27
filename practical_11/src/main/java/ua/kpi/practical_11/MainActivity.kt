package ua.kpi.practical_11

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.Composable
import ua.kpi.core.DisplayFor
import ua.kpi.core.PracticalApp
import ua.kpi.network.ApiFactory
import ua.kpi.network.auth.AuthInterceptor
import ua.kpi.practical_11.data.AuthRepository
import ua.kpi.practical_11.data.PrefsTokenStorage
import ua.kpi.practical_11.ui.AdvancedAuthScreen
import ua.kpi.practical_11.ui.BasicAuthScreen
import ua.kpi.practical_11.ui.HomeworkAuthScreen
import ua.kpi.practical_11.ui.MediumAuthScreen

/**
 * Практичне заняття №11: токен-автентифікація.
 * TokenStorage (SharedPreferences) спільний для репозиторію та AuthInterceptor:
 * після входу всі наступні запити автоматично містять заголовок Authorization.
 */
class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val storage = PrefsTokenStorage(this)
        val repository = AuthRepository(ApiFactory.stationApi(AuthInterceptor { storage.get() }), storage)
        setContent { AppContent(repository) }
    }
}

@Composable
fun AppContent(repository: AuthRepository, initialMode: DisplayFor = DisplayFor.HOMEWORK) {
    PracticalApp(initialMode = initialMode) { mode ->
        when (mode) {
            DisplayFor.HOMEWORK -> HomeworkAuthScreen(repository)
            DisplayFor.BASIC_LEVEL -> BasicAuthScreen()
            DisplayFor.MIDDLE_LEVEL -> MediumAuthScreen(repository)
            DisplayFor.ADVANCED_LEVEL -> AdvancedAuthScreen(repository)
        }
    }
}
