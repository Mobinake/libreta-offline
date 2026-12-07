package com.tufdora.libretaoffline.data.media

import android.content.Context
import android.net.Uri
import android.webkit.MimeTypeMap
import androidx.core.content.FileProvider
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.util.Locale
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Implementación de [PhotoStorage] sobre `context.filesDir/photos/` con URIs `FileProvider`.
 */
@Singleton
class LocalPhotoStorage @Inject constructor(
    @param:ApplicationContext private val context: Context,
) : PhotoStorage {

    private val photosDir: File
        get() = File(context.filesDir, PHOTOS_DIR).apply { mkdirs() }

    private val fileProviderAuthority: String
        get() = "${context.packageName}.fileprovider"

    override suspend fun importFromContentUri(uriString: String): String = withContext(Dispatchers.IO) {
        val sourceUri = Uri.parse(uriString)
        val extension = resolveSafeExtension(sourceUri)
        val fileName = "photo_${UUID.randomUUID()}.$extension"
        val destination = File(photosDir, fileName)

        try {
            val bytesCopied = context.contentResolver.openInputStream(sourceUri)?.use { input ->
                destination.outputStream().use { output ->
                    input.copyTo(output)
                }
            } ?: throw IllegalStateException("No se pudo abrir la imagen seleccionada.")

            if (bytesCopied <= 0L || !destination.exists() || destination.length() <= 0L) {
                destination.delete()
                throw IllegalStateException("La imagen seleccionada está vacía.")
            }
            "$PHOTOS_DIR/$fileName"
        } catch (e: Exception) {
            if (destination.exists()) {
                destination.delete()
            }
            throw e
        }
    }

    override fun createCameraCaptureTarget(): CameraCaptureTarget {
        val fileName = "cam_${UUID.randomUUID()}.jpg"
        val destination = File(photosDir, fileName)
        if (!destination.exists()) {
            destination.createNewFile()
        }
        val contentUri = FileProvider.getUriForFile(
            context,
            fileProviderAuthority,
            destination,
        )
        return CameraCaptureTarget(
            relativePath = "$PHOTOS_DIR/$fileName",
            contentUriString = contentUri.toString(),
        )
    }

    override fun resolveFile(relativePath: String?): File? {
        if (relativePath.isNullOrBlank()) return null
        val candidate = resolveSafePhotoFile(relativePath) ?: return null
        return candidate.takeIf { it.exists() && it.isFile && it.length() > 0L }
    }

    override fun deletePhoto(relativePath: String?) {
        if (relativePath.isNullOrBlank()) return
        val candidate = resolveSafePhotoFile(relativePath) ?: return
        if (candidate.exists()) {
            candidate.delete()
        }
    }

    private fun resolveSafeExtension(uri: Uri): String {
        val mimeType = context.contentResolver.getType(uri)
        val fromMime = mimeType?.let { MimeTypeMap.getSingleton().getExtensionFromMimeType(it) }
        val sanitized = fromMime
            ?.lowercase(Locale.ROOT)
            ?.filter { it.isLetterOrDigit() }
            ?.takeIf { it.isNotEmpty() }
        return sanitized ?: DEFAULT_IMAGE_EXTENSION
    }

    private fun resolveSafePhotoFile(relativePath: String): File? {
        val normalized = relativePath.trim().removePrefix("/")
        if (!normalized.startsWith("$PHOTOS_DIR/")) return null

        val rootCanonical = photosDir.canonicalFile
        val targetCanonical = File(context.filesDir, normalized).canonicalFile
        val rootPrefix = rootCanonical.path + File.separator
        return targetCanonical.takeIf { it.path.startsWith(rootPrefix) }
    }

    companion object {
        const val PHOTOS_DIR = "photos"
        private const val DEFAULT_IMAGE_EXTENSION = "jpg"
    }
}
