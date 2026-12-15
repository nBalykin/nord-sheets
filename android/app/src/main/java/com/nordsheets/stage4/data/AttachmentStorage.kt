package com.nordsheets.stage4.data

import android.content.ContentResolver
import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import com.nordsheets.stage4.model.AttachmentMeta
import com.nordsheets.stage4.model.DemoData
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

class AttachmentStorage(context: Context) {
    private val dir = File(context.applicationContext.filesDir, "attachments")

    init {
        if (!dir.exists()) dir.mkdirs()
    }

    fun getFile(id: String): File? {
        if (id.isBlank() || id.contains('/') || id.contains('\\')) return null
        val file = File(dir, id)
        return if (file.exists()) file else null
    }

    suspend fun importFromUri(contentResolver: ContentResolver, uri: Uri): AttachmentMeta =
        withContext(Dispatchers.IO) {
            if (!dir.exists()) dir.mkdirs()
            val id = DemoData.uid("att")
            var displayName = "Файл"
            var reportedSize = 0L

            contentResolver.query(uri, null, null, null, null)?.use { cursor ->
                if (cursor.moveToFirst()) {
                    val nameIdx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                    if (nameIdx != -1) {
                        displayName = cursor.getString(nameIdx) ?: displayName
                    }
                    val sizeIdx = cursor.getColumnIndex(OpenableColumns.SIZE)
                    if (sizeIdx != -1) {
                        reportedSize = cursor.getLong(sizeIdx)
                    }
                }
            }

            val mimeType = contentResolver.getType(uri).orEmpty().ifBlank {
                val lower = displayName.lowercase()
                when {
                    lower.endsWith(".pdf") -> "application/pdf"
                    lower.endsWith(".png") -> "image/png"
                    lower.endsWith(".jpg") || lower.endsWith(".jpeg") -> "image/jpeg"
                    lower.endsWith(".webp") -> "image/webp"
                    else -> "application/octet-stream"
                }
            }

            val destFile = File(dir, id)
            var copiedBytes = 0L
            contentResolver.openInputStream(uri)?.use { input ->
                destFile.outputStream().use { output ->
                    copiedBytes = input.copyTo(output)
                }
            } ?: error("Не удалось открыть выбранный файл")

            AttachmentMeta(
                id = id,
                name = displayName,
                type = mimeType,
                size = if (copiedBytes > 0L) copiedBytes else reportedSize
            )
        }

    suspend fun deleteAttachment(id: String) = withContext(Dispatchers.IO) {
        getFile(id)?.delete()
    }

    suspend fun pruneOrphans(referencedIds: Set<String>) = withContext(Dispatchers.IO) {
        if (!dir.exists()) return@withContext
        dir.listFiles()?.forEach { file ->
            if (file.name !in referencedIds) {
                file.delete()
            }
        }
    }
}
