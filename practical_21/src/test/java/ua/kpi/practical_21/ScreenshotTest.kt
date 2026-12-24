package ua.kpi.practical_21

import app.cash.paparazzi.DeviceConfig
import app.cash.paparazzi.Paparazzi
import kotlinx.coroutines.flow.flow
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import ua.kpi.core.DisplayFor
import ua.kpi.core.ScreenshotHost
import ua.kpi.npp.ui.NppTheme
import ua.kpi.practical_21.ui.AdvancedAnimationScreen
import ua.kpi.practical_21.ui.BasicAnimationScreen
import ua.kpi.practical_21.ui.HomeworkAnimationScreen
import ua.kpi.practical_21.ui.MediumAnimationScreen
import ua.kpi.practical_21.viewmodel.DashboardSettings
import ua.kpi.practical_21.viewmodel.DoseFeed
import ua.kpi.practical_21.viewmodel.DosimeterViewModel
import ua.kpi.practical_21.viewmodel.MotionValues
import ua.kpi.practical_21.viewmodel.MotionViewModel
import ua.kpi.practical_21.viewmodel.SeismicState
import ua.kpi.sensors.SimulatedSensorSource
import kotlin.math.sin

/** Знімки екранів (Paparazzi) і перевірки логіки станів. Дані — імітовані. */
class ScreenshotTest {
    @get:Rule
    val paparazzi = Paparazzi(deviceConfig = DeviceConfig.PIXEL_5, theme = "android:Theme.Material.Light.NoActionBar")

    private val sim = SimulatedSensorSource()
    private val noFeed = DoseFeed { flow { } }
    private val tilted = MotionValues(accel = listOf(1.9f, -1.4f, 9.55f), gyro = listOf(0.22f, -0.12f, 0.05f), mag = listOf(14f, 26f, -38f),
        vibrationHistory = (0 until 60).map { (0.25 + 0.2 * sin(it / 5.0) + (it % 7) * 0.03).toFloat() }, running = true)
    private val shaking = tilted.copy(accel = listOf(3.1f, -2.6f, 11.6f), vibrationHistory = tilted.vibrationHistory.mapIndexed { i, v -> if (i > 45) v + 1.3f else v })

    @Test fun seismicState_thresholds() {
        assertEquals(SeismicState.CALM, SeismicState.of(0.1f))
        assertEquals(SeismicState.TREMOR, SeismicState.of(0.8f))
        assertEquals(SeismicState.ALARM, SeismicState.of(2f))
    }

    @Test fun dosimeter_keepsPreviousValue() {
        val s = DosimeterViewModel.preset(32)
        val storage = s.posts.first { it.post.id == "S1" }
        assertEquals(30, storage.history.size)
        assertEquals(storage.history[28], storage.previous, 1e-9)
    }

    @Test fun a_homework() = paparazzi.snapshot {
        ScreenshotHost { NppTheme { HomeworkAnimationScreen(noFeed, false, DosimeterViewModel(noFeed, DosimeterViewModel.preset(33, expandedId = "S1"))) } }
    }
    @Test fun b_basic() = paparazzi.snapshot { ScreenshotHost { NppTheme { BasicAnimationScreen(sim, false, MotionViewModel(sim, tilted)) } } }
    @Test fun c_medium() = paparazzi.snapshot { ScreenshotHost { NppTheme { MediumAnimationScreen(sim, false, MotionViewModel(sim, tilted)) } } }
    @Test fun d_advanced() = paparazzi.snapshot {
        ScreenshotHost { NppTheme { AdvancedAnimationScreen(sim, false, MotionViewModel(sim, tilted, DashboardSettings(colorIndex = 1, scale = 1.6f))) } }
    }
    @Test fun e_medium_alarm() = paparazzi.snapshot { ScreenshotHost { NppTheme { MediumAnimationScreen(sim, false, MotionViewModel(sim, shaking)) } } }
    @Test fun f_homework_normal() = paparazzi.snapshot {
        ScreenshotHost { NppTheme { HomeworkAnimationScreen(noFeed, false, DosimeterViewModel(noFeed, DosimeterViewModel.preset(48, selectedId = "Z1", expandedId = "P1"))) } }
    }
    @Test fun g_selector() = paparazzi.snapshot { ScreenshotHost { AppContent(sim, noFeed, DisplayFor.BASIC_LEVEL, autoStart = false) } }
}
