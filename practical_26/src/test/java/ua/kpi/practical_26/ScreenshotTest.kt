package ua.kpi.practical_26

import app.cash.paparazzi.DeviceConfig
import app.cash.paparazzi.Paparazzi
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import ua.kpi.core.DisplayFor
import ua.kpi.core.ScreenshotHost
import ua.kpi.npp.ui.NppTheme
import ua.kpi.practical_26.monitor.Load
import ua.kpi.practical_26.monitor.MemoryThemeStore
import ua.kpi.practical_26.monitor.SimulatedResourceSource
import ua.kpi.practical_26.monitor.ThemeMode
import ua.kpi.practical_26.ui.AdvancedResourceScreen
import ua.kpi.practical_26.ui.BasicResourceScreen
import ua.kpi.practical_26.ui.HomeworkResourceScreen
import ua.kpi.practical_26.ui.MediumResourceScreen
import ua.kpi.practical_26.viewmodel.ResourceViewModel

/** Знімки екранів на імітованих показниках (у тестовому середовищі немає реального пристрою). */
class ScreenshotTest {
    @get:Rule val paparazzi = Paparazzi(deviceConfig = DeviceConfig.PIXEL_5, theme = "android:Theme.Material.Light.NoActionBar")

    private val sim = SimulatedResourceSource()
    private fun vm(theme: ThemeMode, heavy: Boolean = false) = SimulatedResourceSource(heavy).let { src ->
        ResourceViewModel(src, MemoryThemeStore(theme), ResourceViewModel.preset(src, theme))
    }

    @Test fun load_thresholds() {
        assertEquals(Load.LOW, Load.of(10.0)); assertEquals(Load.MEDIUM, Load.of(50.0)); assertEquals(Load.HIGH, Load.of(95.0))
        val store = MemoryThemeStore(ThemeMode.LIGHT)
        ResourceViewModel(sim, store).setTheme(ThemeMode.DARK)
        assertEquals(ThemeMode.DARK, ResourceViewModel(sim, store).state.value.theme)   // вибір збережено
    }

    @Test fun a_homework() = paparazzi.snapshot { ScreenshotHost { NppTheme { HomeworkResourceScreen(vm(ThemeMode.LIGHT), false) } } }
    @Test fun b_basic() = paparazzi.snapshot { ScreenshotHost { NppTheme { BasicResourceScreen(vm(ThemeMode.LIGHT), false) } } }
    @Test fun c_medium() = paparazzi.snapshot { ScreenshotHost { NppTheme { MediumResourceScreen(vm(ThemeMode.LIGHT), false) } } }
    @Test fun d_medium_dark() = paparazzi.snapshot { ScreenshotHost { NppTheme(dark = true) { MediumResourceScreen(vm(ThemeMode.DARK), false) } } }
    @Test fun e_advanced() = paparazzi.snapshot { ScreenshotHost { NppTheme { AdvancedResourceScreen(vm(ThemeMode.LIGHT), false) } } }
    @Test fun f_advanced_dark_heavy() = paparazzi.snapshot { ScreenshotHost { NppTheme(dark = true) { AdvancedResourceScreen(vm(ThemeMode.DARK, heavy = true), false) } } }
    @Test fun g_homework_dark_heavy() = paparazzi.snapshot { ScreenshotHost { NppTheme(dark = true) { HomeworkResourceScreen(vm(ThemeMode.DARK, heavy = true), false) } } }
    @Test fun h_selector_dark() {
        val v = vm(ThemeMode.DARK)
        paparazzi.snapshot { ScreenshotHost { AppContent(sim, MemoryThemeStore(ThemeMode.DARK), DisplayFor.MIDDLE_LEVEL, autoStart = false, vm = v) } }
    }
}
