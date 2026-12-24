package ua.kpi.practical_23.media

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Color
import android.graphics.pdf.PdfRenderer
import android.os.ParcelFileDescriptor
import android.util.LruCache
import java.io.File
import java.util.zip.ZipFile

/**
 * Дворівневий кеш мініатюр: пам'ять (LruCache, обмеження за кілобайтами) і диск
 * (cacheDir/thumbs/<id>.png). Повторне відкриття списку не декодує фото й не рендерить PDF заново.
 */
class ThumbnailCache(private val dir: File, private val repo: MediaRepository, maxKb: Int = 8 * 1024) {
    data class Stats(val memoryHits: Int = 0, val diskHits: Int = 0, val generated: Int = 0, val memoryKb: Int = 0, val diskFiles: Int = 0)

    private val memory = object : LruCache<String, Bitmap>(maxKb) {
        override fun sizeOf(key: String, value: Bitmap) = value.byteCount / 1024
    }
    private var memoryHits = 0; private var diskHits = 0; private var generated = 0

    fun stats() = Stats(memoryHits, diskHits, generated, memory.size(), dir.listFiles()?.size ?: 0)

    @Synchronized
    fun get(item: MediaItem, side: Int = 360): Bitmap? {
        memory.get(item.id)?.let { memoryHits++; return it }
        val disk = File(dir, "${item.id}.png")
        if (disk.exists()) BitmapFactory.decodeFile(disk.path)?.let { diskHits++; memory.put(item.id, it); return it }
        val bmp = when (item.type) {
            MediaType.PHOTO -> decodeSampled(repo.file(item), side)
            MediaType.PDF -> PdfPreview.render(repo.file(item), 0, side)
            MediaType.DOCX -> null
        } ?: return null
        generated++
        memory.put(item.id, bmp)
        runCatching { dir.mkdirs(); disk.outputStream().use { bmp.compress(Bitmap.CompressFormat.PNG, 100, it) } }
        return bmp
    }

    fun evict(id: String) { memory.remove(id); File(dir, "$id.png").delete() }

    companion object {
        fun decodeSampled(f: File, side: Int): Bitmap? {
            val b = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeFile(f.path, b)
            if (b.outWidth <= 0) return null
            return BitmapFactory.decodeFile(f.path, BitmapFactory.Options().apply { inSampleSize = ImageOptimizer.sampleSize(b.outWidth, b.outHeight, side) })
        }
    }
}

/** Рендер сторінок PDF через системний PdfRenderer (Android 5+). */
object PdfPreview {
    fun pageCount(f: File): Int = runCatching {
        ParcelFileDescriptor.open(f, ParcelFileDescriptor.MODE_READ_ONLY).use { fd -> PdfRenderer(fd).use { it.pageCount } }
    }.getOrDefault(0)

    fun render(f: File, page: Int, width: Int): Bitmap? = runCatching {
        ParcelFileDescriptor.open(f, ParcelFileDescriptor.MODE_READ_ONLY).use { fd ->
            PdfRenderer(fd).use { r ->
                r.openPage(page.coerceIn(0, r.pageCount - 1)).use { p ->
                    val bmp = Bitmap.createBitmap(width, (width.toFloat() * p.height / p.width).toInt(), Bitmap.Config.ARGB_8888)
                    bmp.eraseColor(Color.WHITE)   // PDF-сторінка прозора — підкладаємо білий фон
                    p.render(bmp, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                    bmp
                }
            }
        }
    }.getOrNull()
}

/**
 * Попередній перегляд DOCX без сторонніх бібліотек: DOCX — це ZIP-архів,
 * текст документа лежить у word/document.xml у тегах <w:t>, абзаци — <w:p>.
 */
object DocxPreview {
    fun text(f: File, maxChars: Int = 600): String = runCatching {
        ZipFile(f).use { zip ->
            val entry = zip.getEntry("word/document.xml") ?: return "Документ не містить тексту"
            val xml = zip.getInputStream(entry).bufferedReader().readText()
            xml.split("</w:p>").map { p ->
                Regex("<w:t[^>]*>([^<]*)</w:t>").findAll(p).joinToString("") { it.groupValues[1] }
            }.filter { it.isNotBlank() }.joinToString("\n").let(::unescape).take(maxChars)
        }
    }.getOrElse { "Не вдалося прочитати документ: ${it.message}" }

    private fun unescape(s: String) = s.replace("&lt;", "<").replace("&gt;", ">").replace("&quot;", "\"").replace("&apos;", "'").replace("&amp;", "&")
}
