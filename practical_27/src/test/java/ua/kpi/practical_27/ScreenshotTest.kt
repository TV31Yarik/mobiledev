package ua.kpi.practical_27

import app.cash.paparazzi.DeviceConfig
import app.cash.paparazzi.Paparazzi
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import ua.kpi.core.DisplayFor
import ua.kpi.core.ScreenshotHost
import ua.kpi.npp.ui.NppTheme
import ua.kpi.practical_27.release.BuildInfo
import ua.kpi.practical_27.release.SelfCheck
import ua.kpi.practical_27.ui.AdvancedReleaseScreen
import ua.kpi.practical_27.ui.BasicReleaseScreen
import ua.kpi.practical_27.ui.HomeworkReleaseScreen
import ua.kpi.practical_27.ui.MediumReleaseScreen
import java.io.File

/**
 * Знімки екранів (debug-варіант fullDebug). Розміри пакетів беруться з реальних файлів,
 * зібраних у CI перед тестами; підпис і розмір встановленого APK доступні лише на пристрої.
 */
class ScreenshotTest {
    @get:Rule val paparazzi = Paparazzi(deviceConfig = DeviceConfig.PIXEL_5, theme = "android:Theme.Material.Light.NoActionBar")
    @get:Rule val tmp = TemporaryFolder()

    private val info = BuildInfo.compileTime()
    private val sizes = listOf(
        "fullDebug APK" to "build/outputs/apk/full/debug/practical_27-full-debug.apk",
        "fullRelease APK (R8)" to "build/outputs/apk/full/release/practical_27-full-release.apk",
        "demoRelease APK (R8)" to "build/outputs/apk/demo/release/practical_27-demo-release.apk",
        "fullRelease AAB" to "build/outputs/bundle/fullRelease/practical_27-full-release.aab"
    ).mapNotNull { (n, p) -> File(p).takeIf { it.exists() }?.let { Triple(n, it.length(), 0L) } }

    @Test fun selfCheck_passesOnJvm() {
        val r = SelfCheck.run(tmp.root, pdfAvailable = false)
        assertTrue(r.filter { it.status != SelfCheck.Status.SKIPPED }.all { it.status == SelfCheck.Status.OK })
    }

    @Test fun a_homework() = paparazzi.snapshot { ScreenshotHost { NppTheme { HomeworkReleaseScreen(info, startHour = 33, live = false) } } }
    @Test fun b_basic() = paparazzi.snapshot { ScreenshotHost { NppTheme { BasicReleaseScreen(info) } } }
    @Test fun c_medium() = paparazzi.snapshot { ScreenshotHost { NppTheme { MediumReleaseScreen(info, sizes) } } }
    @Test fun d_advanced() {
        val checks = SelfCheck.run(tmp.root, pdfAvailable = false)
        paparazzi.snapshot { ScreenshotHost { NppTheme { AdvancedReleaseScreen(info, checks) { checks } } } }
    }
    @Test fun e_homework_demo() = paparazzi.snapshot {
        ScreenshotHost { NppTheme { HomeworkReleaseScreen(info.copy(flavor = "demo", edition = "Демо", postsLimit = 4, versionName = "1.0.0-demo"), startHour = 48, live = false) } }
    }
    @Test fun g_selector() = paparazzi.snapshot { ScreenshotHost { AppContent(info, DisplayFor.HOMEWORK, live = false) { emptyList() } } }
}
