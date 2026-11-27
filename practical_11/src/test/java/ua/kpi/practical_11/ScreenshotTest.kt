package ua.kpi.practical_11

import app.cash.paparazzi.DeviceConfig
import app.cash.paparazzi.Paparazzi
import org.junit.Rule
import org.junit.Test
import ua.kpi.core.DisplayFor
import ua.kpi.core.ScreenshotHost
import ua.kpi.core.ui.theme.WindAppTheme
import ua.kpi.network.ApiFactory
import ua.kpi.network.api.SecureReportDto
import ua.kpi.network.auth.MockJwt
import ua.kpi.practical_11.data.AuthRepository
import ua.kpi.practical_11.data.InMemoryTokenStorage
import ua.kpi.practical_11.data.Session
import ua.kpi.practical_11.ui.AdvancedAuthScreen
import ua.kpi.practical_11.ui.HomeworkAuthScreen
import ua.kpi.practical_11.ui.MediumAuthScreen
import ua.kpi.practical_11.viewmodel.AuthUiState
import ua.kpi.practical_11.viewmodel.AuthViewModel

class ScreenshotTest {
    @get:Rule
    val paparazzi = Paparazzi(deviceConfig = DeviceConfig.PIXEL_5, theme = "android:Theme.Material.Light.NoActionBar")

    private val repo = AuthRepository(ApiFactory.stationApi(), InMemoryTokenStorage())
    private fun session(login: String, name: String, role: String, ttl: Long = 3600) =
        MockJwt.create(login, name, role, ttl).let { Session(it, MockJwt.decode(it)!!) }
    private val report = SecureReportDto(1_764_252_000_000, "ВЕС «Вітер-4»", 612.4, 96.5,
        listOf("Т-07: вібрація гондоли вище норми", "Т-12: очікує огляду лопатей"), "Черговий оператор (operator)")

    @Test fun a_homework() = paparazzi.snapshot { ScreenshotHost { AppContent(repo, DisplayFor.HOMEWORK) } }
    @Test fun b_basic() = paparazzi.snapshot { ScreenshotHost { AppContent(repo, DisplayFor.BASIC_LEVEL) } }
    @Test fun c_medium() = paparazzi.snapshot { ScreenshotHost { AppContent(repo, DisplayFor.MIDDLE_LEVEL) } }
    @Test fun d_advanced() = paparazzi.snapshot { ScreenshotHost { AppContent(repo, DisplayFor.ADVANCED_LEVEL) } }

    @Test fun e_medium_report() {
        val vm = AuthViewModel(repo, AuthUiState(session("operator", "Черговий оператор", "operator", 30), report, message = "Звіт отримано з захищеного ресурсу"))
        paparazzi.snapshot { ScreenshotHost { WindAppTheme { MediumAuthScreen(repo, vm) } } }
    }
    @Test fun f_medium_expired() {
        val vm = AuthViewModel(repo, AuthUiState(message = "Термін дії токена минув. Увійдіть повторно", isError = true))
        paparazzi.snapshot { ScreenshotHost { WindAppTheme { MediumAuthScreen(repo, vm) } } }
    }
    @Test fun g_advanced_admin() {
        val vm = AuthViewModel(repo, AuthUiState(session("admin", "Головний інженер", "admin"), adminResult = "Турбіну Т-7 зупинено для обслуговування",
            message = "Турбіну Т-7 зупинено для обслуговування"))
        paparazzi.snapshot { ScreenshotHost { WindAppTheme { AdvancedAuthScreen(repo, vm) } } }
    }
    @Test fun h_advanced_operator_403() {
        val vm = AuthViewModel(repo, AuthUiState(session("operator", "Черговий оператор", "operator"), report,
            message = "[403] Дія доступна лише адміністратору (ваша роль: operator)", isError = true))
        paparazzi.snapshot { ScreenshotHost { WindAppTheme { AdvancedAuthScreen(repo, vm) } } }
    }
    @Test fun i_advanced_viewer() {
        val vm = AuthViewModel(repo, AuthUiState(session("viewer", "Спостерігач", "viewer")))
        paparazzi.snapshot { ScreenshotHost { WindAppTheme { AdvancedAuthScreen(repo, vm) } } }
    }
    @Test fun j_homework_wrong_password() {
        val vm = AuthViewModel(repo, AuthUiState(message = "Невірний логін або пароль", isError = true))
        paparazzi.snapshot { ScreenshotHost { WindAppTheme { HomeworkAuthScreen(repo, vm) } } }
    }
    @Test fun k_homework_operator() {
        val vm = AuthViewModel(repo, AuthUiState(session("operator", "Черговий оператор", "operator"), report, message = "Вітаємо, Черговий оператор!"))
        paparazzi.snapshot { ScreenshotHost { WindAppTheme { HomeworkAuthScreen(repo, vm) } } }
    }
}
