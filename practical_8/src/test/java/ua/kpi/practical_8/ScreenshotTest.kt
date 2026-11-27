package ua.kpi.practical_8

import app.cash.paparazzi.DeviceConfig
import app.cash.paparazzi.Paparazzi
import org.junit.Rule
import org.junit.Test
import ua.kpi.core.DisplayFor
import ua.kpi.core.ScreenshotHost
import ua.kpi.core.ui.theme.WindAppTheme
import ua.kpi.practical_8.data.local.WindReading
import ua.kpi.practical_8.data.repository.DataSource
import ua.kpi.practical_8.ui.AdvancedAnalyticsScreen
import ua.kpi.practical_8.ui.HomeworkReadingsScreen
import ua.kpi.practical_8.viewmodel.AnalyticsViewModel
import ua.kpi.practical_8.viewmodel.ReadingsViewModel
import ua.kpi.practical_8.viewmodel.RefreshState

/** Знімки екранів ПЗ8 із репозиторіями-заглушками (дані в пам'яті). */
class ScreenshotTest {
    @get:Rule
    val paparazzi = Paparazzi(deviceConfig = DeviceConfig.PIXEL_5, theme = "android:Theme.Material.Light.NoActionBar")

    private fun deps() = AppDependencies(FakeReadingRepository(), FakeStationRepository())

    @Test fun a_homework() = paparazzi.snapshot { ScreenshotHost { AppContent(deps(), DisplayFor.HOMEWORK) } }
    @Test fun b_basic() = paparazzi.snapshot { ScreenshotHost { AppContent(deps(), DisplayFor.BASIC_LEVEL) } }
    @Test fun c_medium() = paparazzi.snapshot { ScreenshotHost { AppContent(deps(), DisplayFor.MIDDLE_LEVEL) } }
    @Test fun d_advanced() = paparazzi.snapshot { ScreenshotHost { AppContent(deps(), DisplayFor.ADVANCED_LEVEL) } }

    /** Домашнє завдання в режимі редагування запису. */
    @Test fun e_homework_edit() {
        val repo = FakeReadingRepository()
        val vm = ReadingsViewModel(repo)
        vm.edit(WindReading(id = 2, windSpeed = 9.8, powerKw = 1013.0, note = "денний пік", timestamp = 0))
        paparazzi.snapshot { ScreenshotHost { WindAppTheme { HomeworkReadingsScreen(repo, vm) } } }
    }

    /** Аналітика: після синхронізації, сектор А, сортування за КВВП. */
    @Test fun f_advanced_sector() {
        val repo = FakeStationRepository()
        val vm = AnalyticsViewModel(repo, initialRefresh = RefreshState.Done(DataSource.REMOTE))
        vm.onSectorChange("А")
        paparazzi.snapshot { ScreenshotHost { WindAppTheme { AdvancedAnalyticsScreen(repo, vm) } } }
    }
}
