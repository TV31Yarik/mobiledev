package ua.kpi.practical_12

import app.cash.paparazzi.DeviceConfig
import app.cash.paparazzi.Paparazzi
import java.net.SocketTimeoutException
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import ua.kpi.core.DisplayFor
import ua.kpi.core.ScreenshotHost
import ua.kpi.core.ui.theme.WindAppTheme
import ua.kpi.network.ApiFactory
import ua.kpi.network.mock.FailureMode
import ua.kpi.network.mock.MockData
import ua.kpi.network.mock.MockServerConfig
import ua.kpi.practical_12.data.DemoNetworkMonitor
import ua.kpi.practical_12.data.StationDataRepository
import ua.kpi.practical_12.errors.AppError
import ua.kpi.practical_12.errors.ErrorHandler
import ua.kpi.practical_12.errors.InMemoryErrorLogger
import ua.kpi.practical_12.errors.toAppError
import ua.kpi.practical_12.ui.AdvancedErrorsScreen
import ua.kpi.practical_12.ui.BasicErrorsScreen
import ua.kpi.practical_12.ui.HomeworkErrorsScreen
import ua.kpi.practical_12.ui.MediumErrorsScreen
import ua.kpi.practical_12.viewmodel.ErrorsUiState
import ua.kpi.practical_12.viewmodel.ErrorsViewModel
import ua.kpi.practical_12.viewmodel.UiMessage

class ScreenshotTest {
    @get:Rule
    val paparazzi = Paparazzi(deviceConfig = DeviceConfig.PIXEL_5, theme = "android:Theme.Material.Light.NoActionBar")

    private val journalSample = listOf(
        "27.11 18:42:10 | GET /stations | Server | HTTP 503",
        "27.11 18:42:09 | GET /stations (спроба 2) | Server | HTTP 503",
        "27.11 18:41:55 | GET /stations | Unauthorized | HTTP 401",
        "27.11 18:41:30 | GET /stations | Timeout | java.net.SocketTimeoutException: timeout",
        "27.11 18:40:12 | введення | InvalidInput | validation",
        "27.11 18:39:47 | GET /stations/1 | NoConnection | offline"
    )
    private val logger = InMemoryErrorLogger(journalSample)
    private val monitor = DemoNetworkMonitor(null)
    private val repo = StationDataRepository(ApiFactory.stationApi(), monitor, ErrorHandler(logger))
    private val deps = AppDependencies(repo, monitor)
    private fun vm(state: ErrorsUiState) = ErrorsViewModel(repo, monitor, state)

    // ---------- Unit-тести обробки помилок (через справжній Retrofit і mock-сервер) ----------
    @Test fun retry_recoversAfterTransientErrors() = runBlocking {
        MockServerConfig.latencyMs = 0
        MockServerConfig.setMode(FailureMode.FLAKY) // перші 2 відповіді — 503
        var attempts = 0
        val r = repo.stations(retry = true, onAttempt = { attempts = it }, baseDelayMs = 1)
        MockServerConfig.setMode(FailureMode.NONE)
        assertTrue(r.isSuccess); assertEquals(3, attempts)
    }

    @Test fun httpCodes_mappedToDifferentErrors() = runBlocking {
        MockServerConfig.latencyMs = 0
        MockServerConfig.setMode(FailureMode.HTTP_404)
        val e404 = repo.stations(false).exceptionOrNull()!!.toAppError()
        MockServerConfig.setMode(FailureMode.HTTP_401)
        val e401 = repo.stations(false).exceptionOrNull()!!.toAppError()
        MockServerConfig.setMode(FailureMode.NONE)
        assertTrue(e404 is AppError.NotFound); assertTrue(e401 is AppError.Unauthorized)
        assertTrue(ErrorHandler(logger).map(SocketTimeoutException()) is AppError.Timeout)
    }

    // ---------- Знімки екранів ----------
    @Test fun a_homework() = paparazzi.snapshot {
        ScreenshotHost { WindAppTheme { HomeworkErrorsScreen(deps, vm(ErrorsUiState(
            stations = MockData.stations, failureMode = FailureMode.FLAKY,
            snackbar = UiMessage("Завантажено станцій: 5", false, isError = false)))) } }
    }
    @Test fun b_basic() = paparazzi.snapshot { ScreenshotHost { AppContent(deps, DisplayFor.BASIC_LEVEL) } }
    @Test fun c_medium() = paparazzi.snapshot {
        ScreenshotHost { WindAppTheme { MediumErrorsScreen(deps, vm(ErrorsUiState(failureMode = FailureMode.HTTP_500,
            snackbar = UiMessage("Сервер тимчасово недоступний (код 500)", canRetry = true)))) } }
    }
    @Test fun d_advanced() = paparazzi.snapshot {
        ScreenshotHost { WindAppTheme { AdvancedErrorsScreen(deps, vm(ErrorsUiState(failureMode = FailureMode.HTTP_503, loading = true, attempt = 2))) } }
    }
    @Test fun e_basic_offline() = paparazzi.snapshot {
        ScreenshotHost { WindAppTheme { BasicErrorsScreen(deps, vm(ErrorsUiState(offline = true,
            inlineError = "Немає підключення до Інтернету. Перевірте Wi-Fi або мобільні дані"))) } }
    }
    @Test fun f_basic_invalid() = paparazzi.snapshot {
        ScreenshotHost { WindAppTheme { BasicErrorsScreen(deps, vm(ErrorsUiState(inlineError = "Номер станції — від 1 до 99")), initialId = "150") } }
    }
    @Test fun g_advanced_success() = paparazzi.snapshot {
        ScreenshotHost { WindAppTheme { AdvancedErrorsScreen(deps, vm(ErrorsUiState(failureMode = FailureMode.FLAKY, stations = MockData.stations,
            snackbar = UiMessage("Завантажено станцій: 5 (з 3-ї спроби)", false, isError = false)))) } }
    }
}
