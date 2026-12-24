package ua.kpi.practical_24

import android.graphics.Bitmap
import app.cash.paparazzi.DeviceConfig
import app.cash.paparazzi.Paparazzi
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import ua.kpi.core.DisplayFor
import ua.kpi.core.ScreenshotHost
import ua.kpi.npp.ui.NppTheme
import ua.kpi.practical_24.report.BitmapSink
import ua.kpi.practical_24.report.ReportKind
import ua.kpi.practical_24.report.ReportRenderer
import ua.kpi.practical_24.report.ReportSpec
import ua.kpi.practical_24.report.Section
import ua.kpi.practical_24.ui.AdvancedReportScreen
import ua.kpi.practical_24.ui.BasicReportScreen
import ua.kpi.practical_24.ui.HomeworkReportScreen
import ua.kpi.practical_24.ui.MediumReportScreen
import ua.kpi.practical_24.viewmodel.ReportViewModel
import java.io.File

/**
 * Знімки екранів і сторінок звіту. Сторінки малюються тим самим ReportRenderer у BitmapSink
 * (у тестовому середовищі немає нативного PdfDocument) і зберігаються як PNG у build/report-pages.
 */
class ScreenshotTest {
    @get:Rule val paparazzi = Paparazzi(deviceConfig = DeviceConfig.PIXEL_5, theme = "android:Theme.Material.Light.NoActionBar")
    @get:Rule val tmp = TemporaryFolder()
    private val out = File("build/report-pages").apply { mkdirs() }

    private fun pages(name: String, spec: ReportSpec): Int {
        val sink = BitmapSink(2f)
        val r = ReportRenderer.render(spec, sink)
        sink.pages.forEachIndexed { i, b -> File(out, "${name}_p${i + 1}.png").outputStream().use { b.compress(Bitmap.CompressFormat.PNG, 100, it) } }
        return r.pages
    }

    private val basic = ReportSpec(kind = ReportKind.BASIC, title = "Стан енергоблоків АЕС", days = 1)
    private val medium = ReportSpec(kind = ReportKind.MEDIUM, title = "Показники АЕС і радіаційний фон")
    private val advanced = ReportSpec(comment = "Підвищення фону на посту сховища ВЯП 02.12 тривало ~5 год і самоусунулося; рекомендовано перевірити вентиляцію сховища.")
    private val unit = ReportSpec(kind = ReportKind.UNIT, title = "Звіт по енергоблоку", unitNumber = 2)

    @Test fun pages_areRendered() {
        assertTrue(pages("basic", basic) >= 1)
        assertTrue(pages("medium", medium) >= 2)
        assertTrue(pages("advanced", advanced) >= 6)
        assertTrue(pages("unit", unit) >= 2)
        // Менше розділів — менше сторінок
        assertTrue(ReportRenderer.render(advanced.copy(sections = setOf(Section.SUMMARY)), BitmapSink(0.2f)).pages <= 2)
    }

    private fun vm(spec: ReportSpec) = ReportViewModel(tmp.newFolder(), spec.kind, spec).apply { previewNow(0.8f) }

    @Test fun a_homework() { val v = vm(unit); paparazzi.snapshot { ScreenshotHost { NppTheme { HomeworkReportScreen(v) {} } } } }
    @Test fun b_basic() { val v = vm(basic); paparazzi.snapshot { ScreenshotHost { NppTheme { BasicReportScreen(v) {} } } } }
    @Test fun c_medium() { val v = vm(medium); paparazzi.snapshot { ScreenshotHost { NppTheme { MediumReportScreen(v) {} } } } }
    @Test fun d_advanced() {
        val v = ReportViewModel(tmp.newFolder(), ReportKind.ADVANCED, advanced.copy(units = setOf(1, 2, 4)))
        paparazzi.snapshot { ScreenshotHost { NppTheme { AdvancedReportScreen(v) {} } } }
    }
    @Test fun e_advanced_preview() { val v = vm(advanced); paparazzi.snapshot { ScreenshotHost { NppTheme { AdvancedReportScreen(v) {} } } } }
    @Test fun g_selector() { val d = tmp.newFolder(); paparazzi.snapshot { ScreenshotHost { AppContent(d, DisplayFor.BASIC_LEVEL) } } }
}
