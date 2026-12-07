package com.tufdora.libretaoffline.data

import com.tufdora.libretaoffline.data.media.CameraCaptureTarget
import com.tufdora.libretaoffline.data.media.PhotoStorage
import java.io.File

/**
 * Implementación fake en memoria de [PhotoStorage] para tests unitarios JVM.
 */
class FakePhotoStorage(
    initialFiles: Set<String> = emptySet(),
) : PhotoStorage {

    val existingPaths: MutableSet<String> = initialFiles.toMutableSet()
    val deletedPaths: MutableList<String> = mutableListOf()
    val importedUris: MutableList<String> = mutableListOf()

    var shouldThrowOnImport: Boolean = false
    var cameraFileCreatedEmpty: Boolean = false
    private var counter: Int = 0

    override suspend fun importFromContentUri(uriString: String): String {
        if (shouldThrowOnImport) {
            throw IllegalStateException("Fallo simulado al importar foto")
        }
        importedUris.add(uriString)
        counter += 1
        val path = "photos/imported_$counter.jpg"
        existingPaths.add(path)
        return path
    }

    override fun createCameraCaptureTarget(): CameraCaptureTarget {
        counter += 1
        val path = "photos/cam_$counter.jpg"
        if (!cameraFileCreatedEmpty) {
            existingPaths.add(path)
        }
        return CameraCaptureTarget(
            relativePath = path,
            contentUriString = "content://com.tufdora.libretaoffline.fileprovider/$path",
        )
    }

    override fun resolveFile(relativePath: String?): File? {
        if (relativePath.isNullOrBlank() || relativePath !in existingPaths) return null
        return File("/virtual/$relativePath")
    }

    override fun deletePhoto(relativePath: String?) {
        if (relativePath.isNullOrBlank()) return
        existingPaths.remove(relativePath)
        deletedPaths.add(relativePath)
    }
}
