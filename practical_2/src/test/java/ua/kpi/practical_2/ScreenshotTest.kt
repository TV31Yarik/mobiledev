package ua.kpi.practical_2

import app.cash.paparazzi.DeviceConfig
import app.cash.paparazzi.Paparazzi
import org.junit.Rule
import org.junit.Test
import ua.kpi.core.DisplayFor

/**
 * Знімки екранів (Paparazzi): рендерять Compose-екрани у PNG без емулятора.
 * Запуск: gradle recordPaparazziDebug → зображення у src/test/snapshots/images.
 */
class ScreenshotTest {
    @get:Rule
    val paparazzi = Paparazzi(
        deviceConfig = DeviceConfig.PIXEL_5,
        theme = "android:Theme.Material.Light.NoActionBar"
    )

    @Test
    fun a_homework() = paparazzi.snapshot { AppContent(DisplayFor.HOMEWORK) }

    @Test
    fun b_basic() = paparazzi.snapshot { AppContent(DisplayFor.BASIC_LEVEL) }

    @Test
    fun c_medium() = paparazzi.snapshot { AppContent(DisplayFor.MIDDLE_LEVEL) }

    @Test
    fun d_advanced() = paparazzi.snapshot { AppContent(DisplayFor.ADVANCED_LEVEL) }
}
