package ua.kpi.practical_6

import app.cash.paparazzi.DeviceConfig
import app.cash.paparazzi.Paparazzi
import org.junit.Rule
import org.junit.Test
import ua.kpi.core.DisplayFor
import ua.kpi.core.ui.theme.WindAppTheme
import ua.kpi.practical_6.screens.AdvancedFormScreen
import ua.kpi.practical_6.screens.BasicFormScreen
import ua.kpi.practical_6.screens.HomeworkFormScreen
import ua.kpi.practical_6.screens.MediumFormScreen
import ua.kpi.practical_6.screens.OperatorForm

/** Знімки форм: порожній стан та стан із помилками валідації. */
class ScreenshotTest {
    @get:Rule
    val paparazzi = Paparazzi(deviceConfig = DeviceConfig.PIXEL_5, theme = "android:Theme.Material.Light.NoActionBar")

    @Test fun a_homework() = paparazzi.snapshot { AppContent(DisplayFor.HOMEWORK) }
    @Test fun b_basic() = paparazzi.snapshot { AppContent(DisplayFor.BASIC_LEVEL) }
    @Test fun c_medium() = paparazzi.snapshot { AppContent(DisplayFor.MIDDLE_LEVEL) }
    @Test fun d_advanced() = paparazzi.snapshot { AppContent(DisplayFor.ADVANCED_LEVEL) }

    @Test fun e_homework_errors() = paparazzi.snapshot { WindAppTheme { HomeworkFormScreen(startWithErrors = true) } }
    @Test fun f_basic_errors() = paparazzi.snapshot { WindAppTheme { BasicFormScreen(startWithErrors = true) } }
    @Test fun g_medium_errors() = paparazzi.snapshot {
        WindAppTheme { MediumFormScreen(initialEmail = "operator@wind", initialPassword = "wind1") }
    }
    @Test fun h_advanced_errors() = paparazzi.snapshot {
        WindAppTheme {
            AdvancedFormScreen(
                initial = OperatorForm(name = "Гребенюк Ярослав", email = "yarik@wind", password = "wind2024", confirm = "wind2025", ratedPower = "20000"),
                validateOnStart = true
            )
        }
    }
}
