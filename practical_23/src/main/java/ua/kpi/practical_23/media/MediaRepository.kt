package ua.kpi.practical_23.media

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import java.io.File
import java.io.InputStream
import java.util.UUID

/**
 * Сховище фото й документів у внутрішній пам'яті застосунку (filesDir/media/<об'єкт>/).
 * Інші застосунки до неї доступу не мають, дозволи не потрібні. Метадані — у файлі index.tsv.
 * Усі функції блокувальні — ViewModel викликає їх у Dispatchers.IO.
 */
class MediaRepository(private val root: File, private val clock: () -> Long = System::currentTimeMillis) {
    private val index = File(root, "index.tsv")
    private val tmpDir = File(root, ".tmp")

    sealed interface ImportResult {
        data class Ok(val item: MediaItem) : ImportResult
        data class Rejected(val reason: String) : ImportResult
    }

    fun items(): List<MediaItem> =
        if (!index.exists()) emptyList() else index.readLines().mapNotNull { if (it.isBlank()) null else MediaItem.fromLine(it) }

    private fun writeIndex(items: List<MediaItem>) {
        root.mkdirs()
        val tmp = File(root, "index.tsv.tmp")
        tmp.writeText(items.joinToString("\n") { it.toLine() })
        if (!tmp.renameTo(index)) { index.writeText(tmp.readText()); tmp.delete() }
    }

    fun file(item: MediaItem) = File(File(root, item.objectId), item.fileName)

    /**
     * Імпорт файлу з потоку (ContentResolver.openInputStream(uri) або asset).
     * 1) копія в тимчасовий файл, 2) перевірка типу за вмістом, 3) для фото — оптимізація розміру,
     * 4) переміщення в теку об'єкта і запис у індекс.
     */
    fun import(objectId: String, displayName: String, mime: String?, open: () -> InputStream?): ImportResult {
        tmpDir.mkdirs()
        val tmp = File(tmpDir, UUID.randomUUID().toString())
        try {
            val input = open() ?: return ImportResult.Rejected("«$displayName»: не вдалося відкрити файл")
            input.use { inp -> tmp.outputStream().use { inp.copyTo(it) } }
            val head = tmp.inputStream().use { s -> ByteArray(16).let { b -> val n = s.read(b); if (n <= 0) ByteArray(0) else b.copyOf(n) } }
            val type = when (val d = FileTypeDetector.detect(displayName, mime, head)) {
                is FileTypeDetector.Result.Rejected -> return ImportResult.Rejected(d.reason)
                is FileTypeDetector.Result.Ok -> d.type
            }
            val id = UUID.randomUUID().toString().take(8)
            val title = displayName.substringBeforeLast('.').ifBlank { type.title }
            val dir = File(root, objectId).apply { mkdirs() }
            val fileName = "${sanitize(title)}_$id.${type.ext}"
            val dest = File(dir, fileName)
            val originalBytes = tmp.length()
            var item = MediaItem(id, objectId, title, fileName, type, clock(), originalBytes, originalBytes)
            if (type == MediaType.PHOTO) {
                val r = ImageOptimizer.optimize(tmp, dest) ?: return ImportResult.Rejected("«$displayName»: пошкоджене зображення")
                item = item.copy(sizeBytes = dest.length(), width = r.width, height = r.height, originalWidth = r.originalWidth, originalHeight = r.originalHeight)
            } else {
                tmp.copyTo(dest, overwrite = true)
            }
            writeIndex(items() + item)
            return ImportResult.Ok(item)
        } catch (e: Exception) {
            return ImportResult.Rejected("«$displayName»: помилка збереження (${e.message})")
        } finally {
            tmp.delete()
        }
    }

    /** Знімок з камери (TakePicturePreview повертає Bitmap). */
    fun importBitmap(objectId: String, bitmap: Bitmap, title: String): ImportResult {
        tmpDir.mkdirs()
        val tmp = File(tmpDir, "camera.jpg")
        tmp.outputStream().use { bitmap.compress(Bitmap.CompressFormat.JPEG, 92, it) }
        return import(objectId, "$title.jpg", "image/jpeg") { tmp.inputStream() }
    }

    /** Перейменування: змінюється і назва в індексі, і ім'я файлу на диску. */
    fun rename(id: String, newTitle: String): MediaItem? {
        val t = newTitle.trim()
        if (t.isEmpty()) return null
        val all = items()
        val old = all.firstOrNull { it.id == id } ?: return null
        val newName = "${sanitize(t)}_${old.id}.${old.type.ext}"
        val from = file(old); val to = File(from.parentFile, newName)
        if (from.exists() && !from.renameTo(to)) return null
        val upd = old.copy(title = t, fileName = newName)
        writeIndex(all.map { if (it.id == id) upd else it })
        return upd
    }

    fun delete(id: String) {
        val all = items()
        all.firstOrNull { it.id == id }?.let { file(it).delete() }
        writeIndex(all.filterNot { it.id == id })
    }

    companion object {
        /** Безпечне ім'я файлу: лише літери, цифри, «-» і «_». */
        fun sanitize(s: String) = s.trim().replace(Regex("[^\\p{L}\\p{N}_-]+"), "_").trim('_').take(40).ifEmpty { "file" }
    }
}

/**
 * Базова оптимізація фото: спершу читаємо лише розміри (inJustDecodeBounds), обираємо
 * inSampleSize (степінь двійки), щоб не завантажувати в пам'ять 12-мегапіксельний кадр,
 * потім зменшуємо до [maxSide] по довшій стороні і зберігаємо JPEG з якістю [quality].
 */
object ImageOptimizer {
    data class Result(val width: Int, val height: Int, val originalWidth: Int, val originalHeight: Int)

    fun sampleSize(w: Int, h: Int, target: Int): Int {
        var s = 1
        while (maxOf(w, h) / (s * 2) >= target) s *= 2
        return s
    }

    fun optimize(src: File, dest: File, maxSide: Int = 1600, quality: Int = 85): Result? {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeFile(src.path, bounds)
        if (bounds.outWidth <= 0) return null
        val opts = BitmapFactory.Options().apply { inSampleSize = sampleSize(bounds.outWidth, bounds.outHeight, maxSide) }
        val decoded = BitmapFactory.decodeFile(src.path, opts) ?: return null
        val k = maxSide.toFloat() / maxOf(decoded.width, decoded.height)
        val bmp = if (k < 1f) Bitmap.createScaledBitmap(decoded, (decoded.width * k).toInt(), (decoded.height * k).toInt(), true) else decoded
        dest.outputStream().use { bmp.compress(Bitmap.CompressFormat.JPEG, quality, it) }
        return Result(bmp.width, bmp.height, bounds.outWidth, bounds.outHeight)
    }
}
