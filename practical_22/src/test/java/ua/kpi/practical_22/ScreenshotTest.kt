package ua.kpi.practical_22

import app.cash.paparazzi.DeviceConfig
import app.cash.paparazzi.Paparazzi
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import ua.kpi.core.DisplayFor
import ua.kpi.core.ScreenshotHost
import ua.kpi.npp.data.NppTime
import ua.kpi.npp.data.UnitStatus
import ua.kpi.npp.ui.NppTheme
import ua.kpi.practical_22.data.DemoJournal
import ua.kpi.practical_22.data.FileFormat
import ua.kpi.practical_22.data.JournalRecord
import ua.kpi.practical_22.data.JournalRepository
import ua.kpi.practical_22.data.Period
import ua.kpi.practical_22.data.SortField
import ua.kpi.practical_22.ui.AdvancedAnalyticsScreen
import ua.kpi.practical_22.ui.BasicCsvScreen
import ua.kpi.practical_22.ui.HomeworkJournalScreen
import ua.kpi.practical_22.ui.MediumJsonScreen
import ua.kpi.practical_22.viewmodel.JournalViewModel

/** Знімки екранів на реальних файлах у тимчасовій теці (CSV/JSON записуються й читаються). */
class ScreenshotTest {
    @get:Rule val paparazzi = Paparazzi(deviceConfig = DeviceConfig.PIXEL_5, theme = "android:Theme.Material.Light.NoActionBar")
    @get:Rule val tmp = TemporaryFolder()

    private fun repo(): JournalRepository = JournalRepository(tmp.newFolder())
    private fun vm(r: JournalRepository, f: FileFormat, setup: JournalViewModel.() -> Unit = {}) =
        JournalViewModel(r, f, autoLoad = false).apply { reloadNow(); setup() }

    private val manual = listOf(
        JournalRecord(NppTime.DEMO_START + 8 * NppTime.HOUR, 1, 992.5, 54.1, 0.158),
        JournalRecord(NppTime.DEMO_START + 9 * NppTime.HOUR, 2, 978.0, 53.6, 0.171),
        JournalRecord(NppTime.DEMO_START + 10 * NppTime.HOUR, 4, 741.2, 41.0, 0.149, UnitStatus.REDUCED, "Обмеження диспетчера")
    )

    @Test fun a_homework() {
        val r = repo(); r.save(FileFormat.CSV, DemoJournal.generate(days = 3) + manual)
        val v = vm(r, FileFormat.CSV) { setSort(SortField.DOSE); editForm { it.copy(unit = 2, power = "981.5", dose = "0,165") } }
        paparazzi.snapshot { ScreenshotHost { NppTheme { HomeworkJournalScreen(r, vm = v) } } }
    }

    @Test fun b_basic() {
        val r = repo(); manual.forEach { r.append(FileFormat.CSV, it) }
        val v = vm(r, FileFormat.CSV) { editForm { it.copy(unit = 3, power = "0", dose = "abc") }; validate(false) }
        paparazzi.snapshot { ScreenshotHost { NppTheme { BasicCsvScreen(r, vm = v) } } }
    }

    @Test fun c_basic_errors() {
        val r = repo(); manual.forEach { r.append(FileFormat.CSV, it) }; r.corrupt(FileFormat.CSV)
        val v = vm(r, FileFormat.CSV)
        paparazzi.snapshot { ScreenshotHost { NppTheme { BasicCsvScreen(r, vm = v) } } }
    }

    @Test fun d_medium() {
        val r = repo(); r.save(FileFormat.JSON, manual + DemoJournal.generate(days = 1))
        val v = vm(r, FileFormat.JSON) { editForm { it.copy(unit = 4, power = "745", ownNeeds = "41.2", dose = "0.151", status = UnitStatus.REDUCED) } }
        paparazzi.snapshot { ScreenshotHost { NppTheme { MediumJsonScreen(r, vm = v) } } }
    }

    @Test fun e_medium_badJson() {
        val r = repo(); r.save(FileFormat.JSON, manual); r.corrupt(FileFormat.JSON)
        val v = vm(r, FileFormat.JSON)
        paparazzi.snapshot { ScreenshotHost { NppTheme { MediumJsonScreen(r, vm = v) } } }
    }

    @Test fun f_advanced() {
        val r = repo(); r.save(FileFormat.JSON, DemoJournal.generate())
        val v = vm(r, FileFormat.JSON) { setPeriod(Period.WEEK); setUnitFilter(1) }
        paparazzi.snapshot { ScreenshotHost { NppTheme { AdvancedAnalyticsScreen(r, vm = v) } } }
    }

    @Test fun g_selector() {
        val r = repo()
        paparazzi.snapshot { ScreenshotHost { AppContent(r, DisplayFor.MIDDLE_LEVEL, autoLoad = false) } }
    }
}
