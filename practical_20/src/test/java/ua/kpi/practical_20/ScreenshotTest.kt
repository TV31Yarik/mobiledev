package ua.kpi.practical_20

import app.cash.paparazzi.DeviceConfig
import app.cash.paparazzi.Paparazzi
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import ua.kpi.core.DisplayFor
import ua.kpi.core.ScreenshotHost
import ua.kpi.core.ui.theme.WindAppTheme
import ua.kpi.practical_20.components.MeterStyle
import ua.kpi.practical_20.ui.AdvancedComponentScreen
import ua.kpi.practical_20.ui.BasicComponentScreen
import ua.kpi.practical_20.ui.HomeworkComponentScreen
import ua.kpi.practical_20.ui.MediumComponentScreen
import ua.kpi.practical_20.viewmodel.ComponentSettings
import ua.kpi.practical_20.viewmodel.ComponentsViewModel
import ua.kpi.practical_20.viewmodel.SensorValues
import ua.kpi.sensors.SimulatedSensorSource
import kotlin.math.sin

class ScreenshotTest {
    @get:Rule
    val paparazzi = Paparazzi(deviceConfig = DeviceConfig.PIXEL_5, theme = "android:Theme.Material.Light.NoActionBar")

    private val sim = SimulatedSensorSource()
    // Телефон нахилено приблизно на 20° (значення як від акселерометра)
    private val tilted = SensorValues(accel = listOf(2.4f, -2.2f, 8.95f), gyro = listOf(0.25f, -0.15f, 0.05f), mag = listOf(14f, 26f, -38f),
        vibrationHistory = (0 until 50).map { (0.6 + 0.5 * sin(it / 4.0) + (it % 5) * 0.08).toFloat() }, running = true)

    @Test fun tilt_isComputed() = assertEquals(0f, SensorValues(accel = listOf(0f, 0f, 9.81f)).tiltDeg, 0.01f)

    @Test fun a_homework() = paparazzi.snapshot {
        ScreenshotHost { WindAppTheme { HomeworkComponentScreen(sim, false, ComponentsViewModel(sim, tilted.copy(accel = listOf(2.4f, -2.2f, 10.9f)), ComponentSettings(colorIndex = 4, style = MeterStyle.ARC, alarm = 2f))) } }
    }
    @Test fun b_basic() = paparazzi.snapshot { ScreenshotHost { WindAppTheme { BasicComponentScreen(sim, false, ComponentsViewModel(sim, tilted)) } } }
    @Test fun c_medium() = paparazzi.snapshot { ScreenshotHost { WindAppTheme { MediumComponentScreen(sim, false, ComponentsViewModel(sim, tilted)) } } }
    @Test fun d_advanced() = paparazzi.snapshot {
        ScreenshotHost { WindAppTheme { AdvancedComponentScreen(sim, false, ComponentsViewModel(sim, tilted, ComponentSettings(colorIndex = 2, scale = 1.5f))) } }
    }
    @Test fun e_homework_bar() = paparazzi.snapshot {
        ScreenshotHost { WindAppTheme { HomeworkComponentScreen(sim, false, ComponentsViewModel(sim, tilted, ComponentSettings(colorIndex = 1, style = MeterStyle.BAR, sizeDp = 280))) } }
    }
    @Test fun f_homework_digital() = paparazzi.snapshot {
        ScreenshotHost { WindAppTheme { HomeworkComponentScreen(sim, false, ComponentsViewModel(sim, tilted.copy(accel = listOf(4.4f, -3.2f, 11.9f)), ComponentSettings(colorIndex = 3, style = MeterStyle.DIGITAL, alarm = 2f))) } }
    }
    @Test fun g_selector() = paparazzi.snapshot { ScreenshotHost { AppContent(sim, DisplayFor.BASIC_LEVEL, autoStart = false) } }
}
