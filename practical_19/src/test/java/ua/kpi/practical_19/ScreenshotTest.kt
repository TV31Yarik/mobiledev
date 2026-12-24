package ua.kpi.practical_19

import app.cash.paparazzi.DeviceConfig
import app.cash.paparazzi.Paparazzi
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import ua.kpi.core.DisplayFor
import ua.kpi.core.ScreenshotHost
import ua.kpi.core.ui.theme.WindAppTheme
import ua.kpi.practical_19.charts.visibleRange
import ua.kpi.practical_19.data.EnergyGenerator
import ua.kpi.practical_19.data.Interval
import ua.kpi.practical_19.data.aggregate
import ua.kpi.practical_19.data.stats
import ua.kpi.practical_19.ui.AdvancedChartScreen
import ua.kpi.practical_19.ui.HomeworkChartScreen
import ua.kpi.practical_19.ui.MediumChartScreen
import ua.kpi.practical_19.viewmodel.ChartState
import ua.kpi.practical_19.viewmodel.EnergyViewModel

class ScreenshotTest {
    @get:Rule
    val paparazzi = Paparazzi(deviceConfig = DeviceConfig.PIXEL_5, theme = "android:Theme.Material.Light.NoActionBar")

    // ---------- Unit-тести обробки даних ----------
    @Test fun stats_peakNotBelowAverage() {
        val st = EnergyGenerator.range(0, 24).stats()
        assertTrue(st.peak >= st.avg && st.avg >= st.min)
    }
    @Test fun aggregate_weekByDays() = assertEquals(7, EnergyGenerator.range(0, 168).aggregate(Interval.WEEK).size)
    @Test fun zoom_showsPartOfSeries() = assertEquals(12, visibleRange(24, 2f, 1f).count())

    // ---------- Знімки екранів ----------
    @Test fun a_homework() = paparazzi.snapshot {
        ScreenshotHost { WindAppTheme { HomeworkChartScreen(EnergyViewModel(ChartState(selected = 14, zoom = 1f, live = true))) } }
    }
    @Test fun b_basic() = paparazzi.snapshot { ScreenshotHost { AppContent(DisplayFor.BASIC_LEVEL) } }
    @Test fun c_medium() = paparazzi.snapshot { ScreenshotHost { WindAppTheme { MediumChartScreen(EnergyViewModel(), initialSelected = 3) } } }
    @Test fun d_advanced() = paparazzi.snapshot {
        ScreenshotHost { WindAppTheme { AdvancedChartScreen(EnergyViewModel(ChartState(interval = Interval.WEEK, selected = 4))) } }
    }
    @Test fun e_advanced_zoom() = paparazzi.snapshot {
        ScreenshotHost { WindAppTheme { AdvancedChartScreen(EnergyViewModel(ChartState(interval = Interval.DAY, selected = 18, zoom = 2f, offset = 1f))) } }
    }
}
