package ua.kpi.practical_24

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.FileProvider
import androidx.lifecycle.viewmodel.compose.viewModel
import ua.kpi.core.DisplayFor
import ua.kpi.npp.ui.NppPracticalApp
import ua.kpi.practical_24.report.ReportKind
import ua.kpi.practical_24.report.ReportSpec
import ua.kpi.practical_24.ui.AdvancedReportScreen
import ua.kpi.practical_24.ui.BasicReportScreen
import ua.kpi.practical_24.ui.HomeworkReportScreen
import ua.kpi.practical_24.ui.MediumReportScreen
import ua.kpi.practical_24.viewmodel.ReportViewModel
import ua.kpi.practical_24.viewmodel.SavedReport
import java.io.File

/** Практичне заняття №24: генерація PDF-звітів про стан АЕС і радіаційну обстановку. */
class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val dir = File(filesDir, "reports")
        setContent { AppContent(dir) }
    }
}

@Composable
fun AppContent(dir: File, initialMode: DisplayFor = DisplayFor.HOMEWORK) {
    val ctx = LocalContext.current
    // Відкрити PDF у зовнішньому переглядачі через FileProvider (content:// з тимчасовим дозволом читання)
    val open: (SavedReport) -> Unit = { r ->
        val uri = FileProvider.getUriForFile(ctx, ctx.packageName + ".files", r.file)
        runCatching { ctx.startActivity(Intent(Intent.ACTION_VIEW).setDataAndType(uri, "application/pdf").addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)) }
    }
    NppPracticalApp(initialMode = initialMode) { mode ->
        when (mode) {
            DisplayFor.HOMEWORK -> HomeworkReportScreen(viewModel(key = "hw") { ReportViewModel(dir, ReportKind.UNIT, ReportSpec(kind = ReportKind.UNIT, title = "Звіт по енергоблоку")) }, open)
            DisplayFor.BASIC_LEVEL -> BasicReportScreen(viewModel(key = "b") { ReportViewModel(dir, ReportKind.BASIC, ReportSpec(kind = ReportKind.BASIC, title = "Стан енергоблоків АЕС", days = 1)) }, open)
            DisplayFor.MIDDLE_LEVEL -> MediumReportScreen(viewModel(key = "m") { ReportViewModel(dir, ReportKind.MEDIUM, ReportSpec(kind = ReportKind.MEDIUM, title = "Показники АЕС і радіаційний фон")) }, open)
            DisplayFor.ADVANCED_LEVEL -> AdvancedReportScreen(viewModel(key = "a") { ReportViewModel(dir, ReportKind.ADVANCED) }, open)
        }
    }
}
