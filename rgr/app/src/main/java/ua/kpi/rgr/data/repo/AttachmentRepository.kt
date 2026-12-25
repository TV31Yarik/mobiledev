package ua.kpi.rgr.data.repo

import java.io.File
import java.io.InputStream
import java.util.UUID
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import ua.kpi.rgr.data.local.AttachmentDao
import ua.kpi.rgr.data.local.AttachmentEntity
import ua.kpi.rgr.domain.Attachment
import ua.kpi.rgr.domain.AttachmentType
import ua.kpi.rgr.domain.Clock

/**
 * Фото й документи постів: файли — у внутрішньому сховищі (filesDir/attachments/<пост>/),
 * метадані — у таблиці attachments. Тип перевіряється за першими байтами файлу.
 */
class AttachmentRepository(private val root: File, private val dao: AttachmentDao, private val clock: Clock) {
    fun forPost(postId: String): Flow<List<Attachment>> = dao.observeForPost(postId).map { l -> l.map { it.toDomain() } }
    val all: Flow<List<Attachment>> = dao.observeAll().map { l -> l.map { it.toDomain() } }
    fun file(a: Attachment) = File(File(root, a.postId), a.fileName)

    sealed interface ImportResult {
        data class Ok(val attachment: Attachment) : ImportResult
        data class Rejected(val reason: String) : ImportResult
    }

    companion object {
        /** Визначення типу за «магічними» байтами: JPEG/PNG, %PDF, ZIP (DOCX). */
        fun detect(name: String, head: ByteArray): AttachmentType? {
            fun starts(vararg b: Int) = head.size >= b.size && b.indices.all { head[it] == b[it].toByte() }
            return when {
                starts(0xFF, 0xD8, 0xFF) || starts(0x89, 0x50, 0x4E, 0x47) -> AttachmentType.PHOTO
                starts(0x25, 0x50, 0x44, 0x46) -> AttachmentType.PDF
                starts(0x50, 0x4B, 0x03, 0x04) && name.lowercase().endsWith(".docx") -> AttachmentType.DOCX
                else -> null
            }
        }
        fun sanitize(s: String) = s.trim().replace(Regex("[^\\p{L}\\p{N}_-]+"), "_").trim('_').take(40).ifEmpty { "file" }
    }

    suspend fun import(postId: String, displayName: String, open: () -> InputStream?): ImportResult {
        val dir = File(root, postId).apply { mkdirs() }
        val tmp = File(dir, ".tmp_" + UUID.randomUUID())
        try {
            (open() ?: return ImportResult.Rejected("«$displayName»: не вдалося відкрити")).use { i -> tmp.outputStream().use { i.copyTo(it) } }
            val head = tmp.inputStream().use { s -> ByteArray(8).let { b -> b.copyOf(maxOf(0, s.read(b))) } }
            val type = detect(displayName, head) ?: return ImportResult.Rejected("«$displayName»: дозволено лише JPEG/PNG, PDF, DOCX")
            val title = displayName.substringBeforeLast('.')
            val fileName = "${sanitize(title)}_${UUID.randomUUID().toString().take(6)}.${type.ext}"
            val dest = File(dir, fileName)
            if (!tmp.renameTo(dest)) { tmp.copyTo(dest, true) }
            val e = AttachmentEntity(postId = postId, title = title, fileName = fileName, type = type.name, addedAt = clock.now(), sizeBytes = dest.length())
            return ImportResult.Ok(e.copy(id = dao.insert(e)).toDomain())
        } finally { tmp.delete() }
    }

    suspend fun delete(a: Attachment) { file(a).delete(); dao.delete(a.id) }
}
