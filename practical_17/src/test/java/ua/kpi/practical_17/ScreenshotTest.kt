package ua.kpi.practical_17

import app.cash.paparazzi.DeviceConfig
import app.cash.paparazzi.Paparazzi
import org.junit.Rule
import org.junit.Test
import ua.kpi.core.DisplayFor
import ua.kpi.core.ScreenshotHost
import ua.kpi.core.ui.theme.WindAppTheme
import ua.kpi.practical_17.ui.AdvancedSensorScreen
import ua.kpi.practical_17.ui.BasicSensorScreen
import ua.kpi.practical_17.ui.HomeworkBatteryScreen
import ua.kpi.practical_17.ui.MediumSensorScreen
import ua.kpi.practical_17.viewmodel.SensorAlert
import ua.kpi.practical_17.viewmodel.SensorState
import ua.kpi.practical_17.viewmodel.SensorViewModel
import ua.kpi.sensors.SensorKind
import ua.kpi.sensors.SimulatedSensorSource

/** Знімки ПЗ17: дані імітатора датчиків (у тестовому середовищі немає фізичних сенсорів). */
class ScreenshotTest {
    @get:Rule
    val paparazzi = Paparazzi(deviceConfig = DeviceConfig.PIXEL_5, theme = "android:Theme.Material.Light.NoActionBar")

    private val sim = SimulatedSensorSource()
    private fun state(kinds: Set<SensorKind>, n: Int = 60, extra: (SensorState) -> SensorState = { it }) =
        extra(SensorState(running = true, active = kinds, history = kinds.associateWith { sim.history(it, n) }))

    @Test fun a_homework() {
        val kinds = setOf(SensorKind.BATTERY_TEMPERATURE, SensorKind.BATTERY_VOLTAGE, SensorKind.BATTERY_CURRENT)
        val vm = SensorViewModel(sim, state(kinds) { it.copy(invalid = mapOf(SensorKind.BATTERY_CURRENT to 2)) })
        paparazzi.snapshot { ScreenshotHost { WindAppTheme { HomeworkBatteryScreen(sim, autoStart = false, vm = vm) } } }
    }
    @Test fun b_basic() {
        val vm = SensorViewModel(sim, state(setOf(SensorKind.ACCELEROMETER)))
        paparazzi.snapshot { ScreenshotHost { WindAppTheme { BasicSensorScreen(sim, autoStart = false, vm = vm) } } }
    }
    @Test fun c_medium() {
        val vm = SensorViewModel(sim, state(setOf(SensorKind.ACCELEROMETER, SensorKind.GYROSCOPE, SensorKind.LIGHT)))
        paparazzi.snapshot { ScreenshotHost { WindAppTheme { MediumSensorScreen(sim, autoStart = false, vm = vm) } } }
    }
    @Test fun d_advanced() {
        val kinds = setOf(SensorKind.ACCELEROMETER, SensorKind.BATTERY_TEMPERATURE, SensorKind.LIGHT)
        val vm = SensorViewModel(sim, state(kinds) {
            it.copy(thresholds = mapOf(SensorKind.BATTERY_TEMPERATURE to 35f, SensorKind.ACCELEROMETER to 11f, SensorKind.LIGHT to 500f),
                alerts = listOf(SensorAlert(SensorKind.BATTERY_TEMPERATURE, 35.4f, 35f, 1_766_585_011_000L), SensorAlert(SensorKind.LIGHT, 512f, 500f, 1_766_585_004_000L)))
        })
        paparazzi.snapshot { ScreenshotHost { WindAppTheme { AdvancedSensorScreen(sim, autoStart = false, vm = vm) } } }
    }
    @Test fun e_selector() = paparazzi.snapshot { ScreenshotHost { AppContent(sim, DisplayFor.BASIC_LEVEL, autoStart = false) } }
}
