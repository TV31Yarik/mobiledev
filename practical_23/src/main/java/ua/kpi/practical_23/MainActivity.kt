package ua.kpi.practical_23

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.provider.OpenableColumns
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.FileProvider
import androidx.lifecycle.viewmodel.compose.viewModel
import ua.kpi.core.DisplayFor
import ua.kpi.npp.ui.NppPracticalApp
import ua.kpi.practical_23.media.MediaItem
import ua.kpi.practical_23.media.MediaRepository
import ua.kpi.practical_23.media.MediaType
import ua.kpi.practical_23.media.ThumbnailCache
import ua.kpi.practical_23.ui.AdvancedMediaScreen
import ua.kpi.practical_23.ui.BasicMediaScreen
import ua.kpi.practical_23.ui.HomeworkMediaScreen
import ua.kpi.practical_23.ui.MediumMediaScreen
import ua.kpi.practical_23.ui.Pickers
import ua.kpi.practical_23.viewmodel.Incoming
import ua.kpi.practical_23.viewmodel.MediaViewModel
import java.io.File

/** Практичне заняття №23: фотографії та документи енергетичних об'єктів АЕС. */
class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val repo = MediaRepository(File(filesDir, "media"))
        val thumbs = ThumbnailCache(File(cacheDir, "thumbs"), repo)
        setContent { AppContent(repo, thumbs) }
    }
}

/** Демонстраційні файли в assets/samples і об'єкти, до яких вони належать. */
val DEMO_FILES = listOf(
    "reactor_building.jpg" to "U1", "turbine_hall.jpg" to "U1", "cooling_towers.jpg" to "U2",
    "monitoring_post.jpg" to "PRK", "transformer_yard.jpg" to "TR",
    "act_inspection.pdf" to "PRK", "unit2_maintenance.pdf" to "U2", "dosimetry_rules.docx" to "PRK"
)

fun mimeOf(name: String) = when (name.substringAfterLast('.')) {
    "jpg", "jpeg" -> "image/jpeg"; "png" -> "image/png"; "pdf" -> MediaType.PDF.mime; "docx" -> MediaType.DOCX.mime; else -> null
}

@Composable
fun AppContent(repo: MediaRepository, thumbs: ThumbnailCache, initialMode: DisplayFor = DisplayFor.HOMEWORK) {
    NppPracticalApp(initialMode = initialMode) { mode ->
        val vm = when (mode) {
            DisplayFor.HOMEWORK -> viewModel(key = "hw") { MediaViewModel(repo, thumbs, "PRK") }
            DisplayFor.BASIC_LEVEL -> viewModel(key = "basic") { MediaViewModel(repo, thumbs) }
            DisplayFor.MIDDLE_LEVEL -> viewModel(key = "medium") { MediaViewModel(repo, thumbs) }
            DisplayFor.ADVANCED_LEVEL -> viewModel(key = "adv") { MediaViewModel(repo, thumbs, "U1") }
        }
        val pickers = rememberPickers(vm, repo)
        when (mode) {
            DisplayFor.HOMEWORK -> HomeworkMediaScreen(vm, pickers)
            DisplayFor.BASIC_LEVEL -> BasicMediaScreen(vm, pickers)
            DisplayFor.MIDDLE_LEVEL -> MediumMediaScreen(vm, pickers)
            DisplayFor.ADVANCED_LEVEL -> AdvancedMediaScreen(vm, pickers)
        }
    }
}

/** Ім'я файлу за content:// URI (OpenableColumns.DISPLAY_NAME). */
private fun displayName(ctx: Context, uri: Uri): String =
    ctx.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { c ->
        if (c.moveToFirst()) c.getString(0) else null
    } ?: uri.lastPathSegment ?: "file"

private fun incoming(ctx: Context, uris: List<Uri>) = uris.map { uri ->
    Incoming(displayName(ctx, uri), ctx.contentResolver.getType(uri)) { ctx.contentResolver.openInputStream(uri) }
}

/**
 * Системні вікна вибору: PickVisualMedia (Photo Picker, без дозволів), OpenMultipleDocuments
 * (Storage Access Framework з фільтром MIME), TakePicturePreview (камера), ACTION_VIEW через FileProvider.
 */
@Composable
fun rememberPickers(vm: MediaViewModel, repo: MediaRepository): Pickers {
    val ctx = LocalContext.current
    val photos = rememberLauncherForActivityResult(ActivityResultContracts.PickMultipleVisualMedia(10)) { uris -> if (uris.isNotEmpty()) vm.import(incoming(ctx, uris)) }
    val docs = rememberLauncherForActivityResult(ActivityResultContracts.OpenMultipleDocuments()) { uris -> if (uris.isNotEmpty()) vm.import(incoming(ctx, uris)) }
    val camera = rememberLauncherForActivityResult(ActivityResultContracts.TakePicturePreview()) { bmp -> bmp?.let(vm::importCamera) }
    return remember(vm) {
        Pickers(
            pickPhotos = { photos.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
            // Фільтр MIME у вікні вибору; остаточна перевірка все одно виконується за вмістом файлу
            pickDocuments = { docs.launch(arrayOf("image/*", MediaType.PDF.mime, MediaType.DOCX.mime)) },
            takePhoto = { runCatching { camera.launch(null) } },
            addDemo = { types ->
                val selected = vm.state.value.objectId
                DEMO_FILES.filter { (name, _) -> MediaType.entries.first { t -> mimeOf(name)?.let { m -> m == t.mime || (t == MediaType.PHOTO && m.startsWith("image/")) } == true } in types }
                    .groupBy { (_, obj) -> selected ?: obj }
                    .forEach { (obj, files) -> vm.import(files.map { (name, _) -> Incoming(name, mimeOf(name)) { ctx.assets.open("samples/$name") } }, obj) }
            },
            openExternal = { item: MediaItem ->
                val uri = FileProvider.getUriForFile(ctx, ctx.packageName + ".files", repo.file(item))
                runCatching { ctx.startActivity(Intent(Intent.ACTION_VIEW).setDataAndType(uri, item.type.mime).addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)) }
            }
        )
    }
}
