package ua.kpi.practical_23

import app.cash.paparazzi.DeviceConfig
import app.cash.paparazzi.Paparazzi
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import ua.kpi.core.DisplayFor
import ua.kpi.core.ScreenshotHost
import ua.kpi.npp.data.NppTime
import ua.kpi.npp.ui.NppTheme
import ua.kpi.practical_23.media.FileTypeDetector
import ua.kpi.practical_23.media.ImageOptimizer
import ua.kpi.practical_23.media.MediaRepository
import ua.kpi.practical_23.media.MediaSort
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

/**
 * Знімки екранів на справжніх файлах: демо-зображення й документи з assets імпортуються
 * в тимчасову теку тим самим кодом, що й у застосунку (перевірка типу, оптимізація, індекс).
 * Мініатюри PDF підкладено в дисковий кеш заздалегідь, бо PdfRenderer — нативний і в тестовому
 * середовищі недоступний; на пристрої вони створюються автоматично.
 */
class ScreenshotTest {
    @get:Rule val paparazzi = Paparazzi(deviceConfig = DeviceConfig.PIXEL_5, theme = "android:Theme.Material.Light.NoActionBar")
    @get:Rule val tmp = TemporaryFolder()
    private val samples = File("src/main/assets/samples")

    private fun setup(initialObject: String?, files: List<Pair<String, String>> = DEMO_FILES): MediaViewModel {
        var t = NppTime.DEMO_START + 3 * NppTime.DAY
        val repo = MediaRepository(tmp.newFolder("media")) { t.also { t += 3 * NppTime.HOUR + 17 * 60_000 } }
        val thumbsDir = tmp.newFolder("thumbs")
        val thumbs = ThumbnailCache(thumbsDir, repo)
        val vm = MediaViewModel(repo, thumbs, initialObject, autoLoad = false)
        files.groupBy { it.second }.forEach { (obj, list) ->
            vm.importNow(list.map { (n, _) -> Incoming(n, mimeOf(n)) { File(samples, n).inputStream() } }, obj)
        }
        // Підкладаємо мініатюри PDF у дисковий кеш
        repo.items().filter { it.type == MediaType.PDF }.forEach { item ->
            val src = if (item.title.startsWith("act")) "thumb_act.png" else "thumb_unit2.png"
            javaClass.classLoader!!.getResourceAsStream("thumbs/$src")!!.use { i -> File(thumbsDir, "${item.id}.png").outputStream().use { i.copyTo(it) } }
        }
        vm.refreshNow()
        return vm
    }

    @Test fun typeDetector_checksContent() {
        val jpeg = byteArrayOf(0xFF.toByte(), 0xD8.toByte(), 0xFF.toByte(), 0xE0.toByte())
        assertEquals(FileTypeDetector.Result.Ok(MediaType.PHOTO), FileTypeDetector.detect("a.jpg", "image/jpeg", jpeg))
        assertTrue(FileTypeDetector.detect("fake.pdf", "application/pdf", jpeg) is FileTypeDetector.Result.Rejected)
        assertTrue(FileTypeDetector.detect("notes.txt", "text/plain", "hello".toByteArray()) is FileTypeDetector.Result.Rejected)
        assertEquals(4, ImageOptimizer.sampleSize(4000, 3000, 800))
        assertEquals("Акт_огляду_ПРК-6", MediaRepository.sanitize("Акт огляду / ПРК-6"))
    }

    @Test fun a_homework() {
        val vm = setup("PRK")
        vm.importNow(listOf(Incoming("журнал.txt", "text/plain") { "текст".byteInputStream() }), "PRK")
        vm.openNow(vm.state.value.visible.first { it.type == MediaType.DOCX })
        paparazzi.snapshot { ScreenshotHost { NppTheme { HomeworkMediaScreen(vm, Pickers.NONE) } } }
    }

    @Test fun b_basic() {
        val vm = setup(null, DEMO_FILES.filter { it.first.endsWith(".jpg") })
        paparazzi.snapshot { ScreenshotHost { NppTheme { BasicMediaScreen(vm, Pickers.NONE) } } }
    }

    @Test fun c_basic_viewer() {
        val vm = setup(null, DEMO_FILES.filter { it.first.endsWith(".jpg") })
        vm.openNow(vm.state.value.items.first { it.title == "cooling_towers" })
        paparazzi.snapshot { ScreenshotHost { NppTheme { BasicMediaScreen(vm, Pickers.NONE) } } }
    }

    @Test fun d_medium() {
        val vm = setup(null); vm.setSort(MediaSort.TYPE)
        vm.openNow(vm.state.value.items.first { it.type == MediaType.PDF })
        paparazzi.snapshot { ScreenshotHost { NppTheme { MediumMediaScreen(vm, Pickers.NONE) } } }
    }

    @Test fun e_medium_filter() {
        val vm = setup(null); vm.setFilter(MediaType.PDF)
        paparazzi.snapshot { ScreenshotHost { NppTheme { MediumMediaScreen(vm, Pickers.NONE) } } }
    }

    @Test fun f_advanced() {
        val vm = setup("U1", DEMO_FILES + listOf("act_inspection.pdf" to "U1", "dosimetry_rules.docx" to "U1"))
        vm.startRename(vm.state.value.visible.first { it.type == MediaType.PHOTO }); vm.editRename("Реакторне відділення, фасад")
        vm.refreshNow()
        paparazzi.snapshot { ScreenshotHost { NppTheme { AdvancedMediaScreen(vm, Pickers.NONE) } } }
    }

    @Test fun g_selector() {
        val repo = MediaRepository(tmp.newFolder("m2"))
        val vm = MediaViewModel(repo, ThumbnailCache(tmp.newFolder("t2"), repo), "SF", autoLoad = false)
        paparazzi.snapshot { ScreenshotHost { ua.kpi.npp.ui.NppPracticalApp(DisplayFor.ADVANCED_LEVEL) { AdvancedMediaScreen(vm, Pickers.NONE) } } }
    }
}
