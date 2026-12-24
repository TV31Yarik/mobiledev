package ua.kpi.practical_27

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.Composable
import ua.kpi.core.DisplayFor
import ua.kpi.npp.ui.NppPracticalApp
import ua.kpi.practical_27.release.BuildInfo
import ua.kpi.practical_27.release.SelfCheck
import ua.kpi.practical_27.ui.AdvancedReleaseScreen
import ua.kpi.practical_27.ui.BasicReleaseScreen
import ua.kpi.practical_27.ui.HomeworkReleaseScreen
import ua.kpi.practical_27.ui.MediumReleaseScreen
import java.io.File

/** Практичне заняття №27: release-збірка «АЕС-Монітор» (підпис, R8, варіанти, перевірка, картка Google Play). */
class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val info = BuildInfo.read(applicationContext)
        val apk = File(applicationInfo.sourceDir)
        setContent {
            AppContent(info, sizes = listOf(Triple("Встановлений APK (${info.flavor}${info.buildType})", apk.length(), 0L))) { SelfCheck.run(cacheDir) }
        }
    }
}

@Composable
fun AppContent(
    info: BuildInfo,
    initialMode: DisplayFor = DisplayFor.HOMEWORK,
    sizes: List<Triple<String, Long, Long>> = emptyList(),
    checks: List<SelfCheck.Item> = emptyList(),
    live: Boolean = true,
    runChecks: () -> List<SelfCheck.Item>
) {
    NppPracticalApp(initialMode = initialMode) { mode ->
        when (mode) {
            DisplayFor.HOMEWORK -> HomeworkReleaseScreen(info, live = live)
            DisplayFor.BASIC_LEVEL -> BasicReleaseScreen(info)
            DisplayFor.MIDDLE_LEVEL -> MediumReleaseScreen(info, sizes)
            DisplayFor.ADVANCED_LEVEL -> AdvancedReleaseScreen(info, checks, runChecks)
        }
    }
}
