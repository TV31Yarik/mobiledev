package ua.kpi.practical_7

import app.cash.paparazzi.DeviceConfig
import app.cash.paparazzi.Paparazzi
import org.junit.Rule
import org.junit.Test
import ua.kpi.core.DisplayFor
import ua.kpi.core.ScreenshotHost
import ua.kpi.core.ui.theme.WindAppTheme
import ua.kpi.practical_7.domain.Forecast
import ua.kpi.practical_7.domain.HourForecast
import ua.kpi.practical_7.domain.WindCalculations
import ua.kpi.practical_7.ui.AdvancedMvvmScreen
import ua.kpi.practical_7.ui.BasicMvvmApp
import ua.kpi.practical_7.ui.MediumMvvmApp
import ua.kpi.practical_7.viewmodel.BasicWindViewModel
import ua.kpi.practical_7.viewmodel.ForecastUiState
import ua.kpi.practical_7.viewmodel.ForecastViewModel
import ua.kpi.practical_7.viewmodel.MediumWindViewModel

/** Знімки екранів MVVM: стани ViewModel задаються напряму. */
class ScreenshotTest {
    @get:Rule
    val paparazzi = Paparazzi(deviceConfig = DeviceConfig.PIXEL_5, theme = "android:Theme.Material.Light.NoActionBar")

    @Test fun a_homework() = paparazzi.snapshot { ScreenshotHost { AppContent(DisplayFor.HOMEWORK) } }
    @Test fun b_basic() = paparazzi.snapshot { ScreenshotHost { AppContent(DisplayFor.BASIC_LEVEL) } }
    @Test fun c_medium() = paparazzi.snapshot { ScreenshotHost { AppContent(DisplayFor.MIDDLE_LEVEL) } }
    @Test fun d_advanced() = paparazzi.snapshot { ScreenshotHost { AppContent(DisplayFor.ADVANCED_LEVEL) } }

    @Test fun e_basic_view() = paparazzi.snapshot {
        ScreenshotHost { WindAppTheme { BasicMvvmApp(vm = BasicWindViewModel(), startDestination = "view") } }
    }
    @Test fun f_medium_details() = paparazzi.snapshot {
        ScreenshotHost { WindAppTheme { MediumMvvmApp(vm = MediumWindViewModel(), startDestination = "details") } }
    }

    @Test fun g_advanced_success() {
        val hours = (0 until 24).map { h ->
            val v = 9 + 2.5 * kotlin.math.sin(h / 24.0 * 2 * Math.PI)
            HourForecast(h, v, WindCalculations.turbinePowerKw(v) * 20 / 1000)
        }
        val forecast = Forecast(hours, hours.sumOf { it.powerMw }, hours.maxOf { it.powerMw })
        paparazzi.snapshot {
            ScreenshotHost { WindAppTheme { AdvancedMvvmScreen(vm = ForecastViewModel(initialState = ForecastUiState.Success(forecast))) } }
        }
    }
    @Test fun h_advanced_error() = paparazzi.snapshot {
        ScreenshotHost {
            WindAppTheme {
                AdvancedMvvmScreen(vm = ForecastViewModel(initialState = ForecastUiState.Error("Метеосервіс недоступний. Перевірте з'єднання")))
            }
        }
    }
    @Test fun i_advanced_loading() = paparazzi.snapshot {
        ScreenshotHost { WindAppTheme { AdvancedMvvmScreen(vm = ForecastViewModel(initialState = ForecastUiState.Loading)) } }
    }
}
