package ua.kpi.practical_10

import app.cash.paparazzi.DeviceConfig
import app.cash.paparazzi.Paparazzi
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import ua.kpi.core.DisplayFor
import ua.kpi.core.ScreenshotHost
import ua.kpi.core.ui.theme.WindAppTheme
import ua.kpi.network.api.HourlyDto
import ua.kpi.network.api.OpenMeteoResponse
import ua.kpi.network.mock.MockData
import ua.kpi.practical_10.data.MemoryOfflineStore
import ua.kpi.practical_10.data.StationsSource
import ua.kpi.practical_10.data.WeatherSource
import ua.kpi.practical_10.data.WindRepository
import ua.kpi.practical_10.data.toForecast
import ua.kpi.practical_10.data.toStation
import ua.kpi.practical_10.ui.AdvancedStationsScreen
import ua.kpi.practical_10.ui.BasicForecastScreen
import ua.kpi.practical_10.ui.HomeworkForecastScreen
import ua.kpi.practical_10.ui.MediumStationsScreen
import ua.kpi.practical_10.viewmodel.ForecastViewModel
import ua.kpi.practical_10.viewmodel.StationsViewModel
import ua.kpi.practical_10.viewmodel.UiState
import kotlin.math.sin

/**
 * Відповідь у форматі Open-Meteo (зафіксована для відтворюваних знімків).
 * Містить одну некоректну точку (null) — її має відкинути валідація.
 */
private fun sampleResponse(lat: Double, lon: Double): OpenMeteoResponse {
    val times = (0 until 48).map { "2026-11-%02dT%02d:00".format(27 + it / 24, it % 24) }
    val base = 5 + (lat * 10 % 4)
    val speeds: List<Double?> = (0 until 48).map { i -> if (i == 5) null else (base + 4 * sin((i + lon) / 7.0)).coerceAtLeast(0.0) }
    return OpenMeteoResponse(lat, lon, "Europe/Kyiv", mapOf("wind_speed_80m" to "m/s"),
        HourlyDto(times, speeds, (0 until 48).map { (200.0 + it * 7) % 360 }, (0 until 48).map { 2.0 + 3 * sin(it / 8.0) }))
}

class ScreenshotTest {
    @get:Rule
    val paparazzi = Paparazzi(deviceConfig = DeviceConfig.PIXEL_5, theme = "android:Theme.Material.Light.NoActionBar")

    private val repo = WindRepository(
        stations = object : StationsSource { override suspend fun stations() = MockData.stations.mapNotNull { it.toStation() } },
        weather = object : WeatherSource { override suspend fun forecast(lat: Double, lon: Double) = sampleResponse(lat, lon).toForecast() },
        offline = MemoryOfflineStore(),
        clock = { 1_764_252_000_000L }
    )

    @Test fun validation_rejectsNullPoint() = assertEquals(1, sampleResponse(46.6, 32.6).toForecast().rejectedPoints)

    @Test fun a_homework() {
        val vm = ForecastViewModel(repo, UiState.Success(runBlocking { repo.forecast(46.63, 32.62) }))
        paparazzi.snapshot { ScreenshotHost { WindAppTheme { HomeworkForecastScreen(repo, autoLoad = false, vm = vm) } } }
    }
    @Test fun b_basic() {
        val vm = ForecastViewModel(repo, UiState.Success(runBlocking { repo.forecast(46.63, 32.62) }))
        paparazzi.snapshot { ScreenshotHost { WindAppTheme { BasicForecastScreen(repo, autoLoad = false, vm = vm) } } }
    }
    @Test fun c_medium() {
        val vm = StationsViewModel(repo, resilient = false, UiState.Success(runBlocking { repo.stationForecasts(true) }))
        paparazzi.snapshot { ScreenshotHost { WindAppTheme { MediumStationsScreen(repo, autoLoad = false, vm = vm) } } }
    }
    @Test fun d_advanced() {
        val vm = StationsViewModel(repo, resilient = true, UiState.Success(runBlocking { repo.stationForecastsResilient() }))
        paparazzi.snapshot { ScreenshotHost { WindAppTheme { AdvancedStationsScreen(repo, autoLoad = false, vm = vm) } } }
    }
    @Test fun e_basic_error() {
        val vm = ForecastViewModel(repo, UiState.Error("Немає підключення до Інтернету"))
        paparazzi.snapshot { ScreenshotHost { WindAppTheme { BasicForecastScreen(repo, autoLoad = false, vm = vm) } } }
    }
    @Test fun f_advanced_offline() {
        val loaded = runBlocking { repo.stationForecastsResilient() }.copy(fromCache = true, attempts = 3)
        val vm = StationsViewModel(repo, resilient = true, UiState.Success(loaded))
        paparazzi.snapshot { ScreenshotHost { WindAppTheme { AdvancedStationsScreen(repo, autoLoad = false, vm = vm) } } }
    }
    @Test fun g_selector() = paparazzi.snapshot { ScreenshotHost { AppContent(repo, DisplayFor.BASIC_LEVEL, autoLoad = false) } }
}
