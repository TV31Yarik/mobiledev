package ua.kpi.practical_5

import app.cash.paparazzi.DeviceConfig
import app.cash.paparazzi.Paparazzi
import org.junit.Rule
import org.junit.Test
import ua.kpi.core.DisplayFor
import ua.kpi.core.ScreenshotHost
import ua.kpi.core.ui.theme.WindAppTheme
import ua.kpi.practical_5.navigation.Routes
import ua.kpi.practical_5.screens.AdvancedNavApp
import ua.kpi.practical_5.screens.HomeworkNavApp
import ua.kpi.practical_5.screens.MediumNavApp

/** Знімки екранів (Paparazzi): головні меню рівнів та окремі екрани навігаційних графів. */
class ScreenshotTest {
    @get:Rule
    val paparazzi = Paparazzi(deviceConfig = DeviceConfig.PIXEL_5, theme = "android:Theme.Material.Light.NoActionBar")

    @Test fun a_homework() = paparazzi.snapshot { ScreenshotHost { AppContent(DisplayFor.HOMEWORK) } }
    @Test fun b_basic() = paparazzi.snapshot { ScreenshotHost { AppContent(DisplayFor.BASIC_LEVEL) } }
    @Test fun c_medium() = paparazzi.snapshot { ScreenshotHost { AppContent(DisplayFor.MIDDLE_LEVEL) } }
    @Test fun d_advanced() = paparazzi.snapshot { ScreenshotHost { AppContent(DisplayFor.ADVANCED_LEVEL) } }

    @Test fun e_medium_forecast() = paparazzi.snapshot {
        ScreenshotHost { WindAppTheme { MediumNavApp(startDestination = Routes.FORECAST) } }
    }
    @Test fun f_medium_input() = paparazzi.snapshot {
        ScreenshotHost { WindAppTheme { MediumNavApp(startDestination = Routes.INPUT) } }
    }
    @Test fun g_advanced_settings() = paparazzi.snapshot {
        ScreenshotHost { WindAppTheme { AdvancedNavApp(startDestination = Routes.SETTINGS) } }
    }
    @Test fun h_homework_home() = paparazzi.snapshot {
        ScreenshotHost { WindAppTheme { HomeworkNavApp(startDestination = Routes.HOME) } }
    }
}
