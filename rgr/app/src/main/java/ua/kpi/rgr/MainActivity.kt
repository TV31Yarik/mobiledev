package ua.kpi.rgr

import android.Manifest
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.OpenableColumns
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.FileProvider
import ua.kpi.rgr.domain.AttachmentType
import ua.kpi.rgr.ui.DocumentsViewModel
import ua.kpi.rgr.ui.Incoming
import ua.kpi.rgr.ui.NppRoot
import ua.kpi.rgr.ui.screens.DocActions

/**
 * Єдина Activity застосунку. Під час показу на екрані запускає моніторинг у реальному часі
 * (onStart/onStop), запитує дозвіл на сповіщення і геолокацію, відкриває системні вікна вибору файлів.
 */
class MainActivity : ComponentActivity() {
    private val container get() = (application as NppApp).container

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val start = intent?.getStringExtra("route") ?: "dashboard"
        setContent {
            val locationPermission = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { recreate() }
            val notifPermission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { }
            LaunchedEffect(Unit) { if (Build.VERSION.SDK_INT >= 33) notifPermission.launch(Manifest.permission.POST_NOTIFICATIONS) }
            NppRoot(container, start, docActions = { vm -> rememberDocActions(vm) },
                requestLocation = { locationPermission.launch(arrayOf(Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION)) })
        }
    }

    override fun onStart() { super.onStart(); container.monitor.start() }
    override fun onStop() { container.monitor.stop(); super.onStop() }
}

private fun displayName(ctx: android.content.Context, uri: Uri) =
    ctx.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { c -> if (c.moveToFirst()) c.getString(0) else null } ?: "file"

@Composable
private fun rememberDocActions(vm: DocumentsViewModel): DocActions {
    val ctx = LocalContext.current
    val files = rememberLauncherForActivityResult(ActivityResultContracts.OpenMultipleDocuments()) { uris ->
        vm.import(uris.map { u -> Incoming(displayName(ctx, u)) { ctx.contentResolver.openInputStream(u) } })
    }
    val csv = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { u ->
        u?.let { ctx.contentResolver.openInputStream(it)?.bufferedReader()?.readText() }?.let(vm::importCsv)
    }
    return DocActions(
        pickFiles = { files.launch(arrayOf("image/*", AttachmentType.PDF.mime, AttachmentType.DOCX.mime)) },
        pickCsv = { csv.launch(arrayOf("text/*")) },
        openFile = { f, mime ->
            val uri = FileProvider.getUriForFile(ctx, ctx.packageName + ".files", f)
            runCatching { ctx.startActivity(Intent(Intent.ACTION_VIEW).setDataAndType(uri, mime).addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)) }
        })
}
