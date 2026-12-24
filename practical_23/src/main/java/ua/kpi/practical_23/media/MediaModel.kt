package ua.kpi.practical_23.media

/** Тип медіафайлу, з яким працює застосунок. */
enum class MediaType(val title: String, val ext: String, val mime: String) {
    PHOTO("Фото", "jpg", "image/jpeg"),
    PDF("PDF", "pdf", "application/pdf"),
    DOCX("DOCX", "docx", "application/vnd.openxmlformats-officedocument.wordprocessingml.document")
}

/** Енергетичний об'єкт АЕС, до якого прив'язуються фото й документи. */
data class EnergyObject(val id: String, val name: String)

val ENERGY_OBJECTS = listOf(
    EnergyObject("U1", "Енергоблок №1"), EnergyObject("U2", "Енергоблок №2"),
    EnergyObject("U3", "Енергоблок №3"), EnergyObject("U4", "Енергоблок №4"),
    EnergyObject("SF", "Сховище ВЯП"), EnergyObject("PRK", "Пости ПРК"), EnergyObject("TR", "ВРП-750")
)

/**
 * Запис про збережений файл. [sizeBytes] — розмір у сховищі застосунку,
 * [originalBytes] і original*-розміри — як було до оптимізації (для фото).
 */
data class MediaItem(
    val id: String,
    val objectId: String,
    val title: String,
    val fileName: String,
    val type: MediaType,
    val addedAt: Long,
    val sizeBytes: Long,
    val originalBytes: Long = sizeBytes,
    val width: Int = 0, val height: Int = 0,
    val originalWidth: Int = 0, val originalHeight: Int = 0
) {
    /** Рядок індексу (поля через табуляцію). */
    fun toLine() = listOf(id, objectId, title.replace('\t', ' ').replace('\n', ' '), fileName, type.name, addedAt, sizeBytes, originalBytes,
        width, height, originalWidth, originalHeight).joinToString("\t")

    companion object {
        fun fromLine(l: String): MediaItem? = runCatching {
            val f = l.split('\t')
            MediaItem(f[0], f[1], f[2], f[3], MediaType.valueOf(f[4]), f[5].toLong(), f[6].toLong(), f[7].toLong(),
                f[8].toInt(), f[9].toInt(), f[10].toInt(), f[11].toInt())
        }.getOrNull()
    }
}

enum class MediaSort(val title: String) { DATE("Дата"), NAME("Назва"), TYPE("Тип"), SIZE("Розмір") }

fun formatBytes(b: Long): String = when {
    b >= 1_048_576 -> "%.1f МБ".format(b / 1_048_576.0)
    b >= 1024 -> "${b / 1024} КБ"
    else -> "$b Б"
}

/**
 * Перевірка типу файлу. Довіряти лише розширенню чи MIME-типу не можна,
 * тому читаємо «магічні» перші байти: JPEG FF D8 FF, PNG 89 50 4E 47, WebP RIFF…WEBP,
 * PDF «%PDF», DOCX — ZIP-архів «PK» з розширенням/MIME документа Word.
 */
object FileTypeDetector {
    sealed interface Result {
        data class Ok(val type: MediaType) : Result
        data class Rejected(val reason: String) : Result
    }

    fun detect(name: String, mime: String?, head: ByteArray): Result {
        fun starts(vararg b: Int) = head.size >= b.size && b.indices.all { head[it] == b[it].toByte() }
        val lower = name.lowercase()
        val magic = when {
            starts(0xFF, 0xD8, 0xFF) || starts(0x89, 0x50, 0x4E, 0x47) -> MediaType.PHOTO
            starts(0x52, 0x49, 0x46, 0x46) && head.size >= 12 && String(head, 8, 4, Charsets.US_ASCII) == "WEBP" -> MediaType.PHOTO
            starts(0x25, 0x50, 0x44, 0x46) -> MediaType.PDF
            starts(0x50, 0x4B, 0x03, 0x04) && (lower.endsWith(".docx") || mime == MediaType.DOCX.mime) -> MediaType.DOCX
            else -> null
        } ?: return Result.Rejected("«$name»: непідтримуваний формат (дозволено JPEG/PNG/WebP, PDF, DOCX)")
        val mimeType = when {
            mime == null || mime == "application/octet-stream" -> null
            mime.startsWith("image/") -> MediaType.PHOTO
            mime == MediaType.PDF.mime -> MediaType.PDF
            mime == MediaType.DOCX.mime -> MediaType.DOCX
            else -> return Result.Rejected("«$name»: тип $mime не підтримується")
        }
        if (mimeType != null && mimeType != magic) return Result.Rejected("«$name»: вміст не відповідає типу $mime")
        return Result.Ok(magic)
    }
}
