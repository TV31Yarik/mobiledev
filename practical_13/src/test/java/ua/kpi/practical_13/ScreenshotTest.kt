package ua.kpi.practical_13

import app.cash.paparazzi.DeviceConfig
import app.cash.paparazzi.Paparazzi
import kotlin.math.sin
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.retry
import kotlinx.coroutines.flow.take
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import ua.kpi.core.DisplayFor
import ua.kpi.core.ScreenshotHost
import ua.kpi.core.ui.theme.WindAppTheme
import ua.kpi.practical_13.data.SensorReading
import ua.kpi.practical_13.data.WindStreams
import ua.kpi.practical_13.ui.AdvancedFlowScreen
import ua.kpi.practical_13.ui.BasicFlowScreen
import ua.kpi.practical_13.ui.HomeworkFlowScreen
import ua.kpi.practical_13.ui.MediumFlowScreen
import ua.kpi.practical_13.viewmodel.AdvancedFlowState
import ua.kpi.practical_13.viewmodel.AdvancedFlowViewModel
import ua.kpi.practical_13.viewmodel.BasicFlowState
import ua.kpi.practical_13.viewmodel.BasicFlowViewModel
import ua.kpi.practical_13.viewmodel.CombinedPoint
import ua.kpi.practical_13.viewmodel.MediumFlowState
import ua.kpi.practical_13.viewmodel.MediumFlowViewModel
import ua.kpi.practical_13.viewmodel.StationFlowState
import ua.kpi.practical_13.viewmodel.StationFlowViewModel

class ScreenshotTest {
    @get:Rule
    val paparazzi = Paparazzi(deviceConfig = DeviceConfig.PIXEL_5, theme = "android:Theme.Material.Light.NoActionBar")

    // ---------- Unit-тести операторів Flow (без затримок) ----------
    @Test fun filterAndMap_dropInvalid() = runBlocking {
        val points = WindStreams.anemometer(intervalMs = 0, glitchEvery = 5).take(20).filter { it.isValid }.map(WindStreams::toPower).toList()
        assertEquals(16, points.size)
    }

    @Test fun catch_handlesSensorFailure() = runBlocking {
        var error: String? = null
        val values = WindStreams.anemometer(intervalMs = 0, failAt = 4).catch { error = it.message }.toList()
        assertEquals(3, values.size); assertTrue(error!!.contains("втрачено зв'язок"))
    }

    @Test fun retry_restartsColdFlow() = runBlocking {
        // Після збою на 3-му кроці потік перезапускається з початку (холодний потік)
        val values = WindStreams.anemometer(intervalMs = 0, failAt = 3).retry(1).take(4).toList()
        assertEquals(listOf(1, 2, 1, 2), values.map { it.tick })
    }

    @Test fun combine_usesLatestValues() = runBlocking {
        val r = combine(WindStreams.anemometer(intervalMs = 0).take(3), WindStreams.forecastModel(intervalMs = 0).take(1)) { a, f -> a.tick to f }.toList()
        assertEquals(3, r.last().first)
    }

    // ---------- Знімки екранів зі станом «потік працює» ----------
    private fun readings(n: Int) = (1..n).map { SensorReading("Анемометр А", it, 9 + 3 * sin(it / 6.0) + (it % 3) * 0.4) }

    @Test fun a_homework() {
        val hist = (0 until 30).map { 3.2 + 1.5 * sin(it / 5.0) }
        val turb = readings(3).mapIndexed { i, r -> "Т-0${i + 1}" to WindStreams.toPower(r.copy(windSpeed = 8.0 + i * 1.3)) }.toMap()
        val vm = StationFlowViewModel(StationFlowState(true, turb, hist.last(), 3.4, hist, listOf("Т-02: втрачено зв'язок на кроці 20")))
        paparazzi.snapshot { ScreenshotHost { WindAppTheme { HomeworkFlowScreen(vm) } } }
    }
    @Test fun b_basic() {
        val vm = BasicFlowViewModel(BasicFlowState(true, readings(20)))
        paparazzi.snapshot { ScreenshotHost { WindAppTheme { BasicFlowScreen(vm) } } }
    }
    @Test fun c_medium() {
        val pts = readings(20).filter { it.windSpeed >= 7 }.map(WindStreams::toPower)
        val vm = MediumFlowViewModel(MediumFlowState(false, pts, rejected = 2, threshold = 7.0, error = "Анемометр А: втрачено зв'язок на кроці 15"), thresholdInput = "7")
        paparazzi.snapshot { ScreenshotHost { WindAppTheme { MediumFlowScreen(vm) } } }
    }
    @Test fun d_advanced() {
        val hist = (0 until 30).map { CombinedPoint(9 + 3 * sin(it / 6.0) + (it % 2) * 0.5, 8.5 + 2.5 * sin(it / 5.0), 9.5 + 2.5 * sin(it / 4.0 / 2.5)) }
        val vm = AdvancedFlowViewModel(AdvancedFlowState(true, hist, retries = 1, lastError = "Датчик А: втрачено зв'язок на кроці 12", hotSubscribers = 2, hotValue = 9.4))
        paparazzi.snapshot { ScreenshotHost { WindAppTheme { AdvancedFlowScreen(vm) } } }
    }
    @Test fun e_selector() = paparazzi.snapshot { ScreenshotHost { AppContent(DisplayFor.BASIC_LEVEL) } }
}
