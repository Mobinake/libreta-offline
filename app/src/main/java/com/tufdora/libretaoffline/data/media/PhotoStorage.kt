package com.tufdora.libretaoffline.data.media

import java.io.File

/**
 * Destino temporal preparado para recibir una captura de cámara vía `FileProvider`.
 */
data class CameraCaptureTarget(
    val relativePath: String,
    val contentUriString: String,
)

/**
 * Abstracción para almacenar y resolver fotos adjuntas en el almacenamiento privado de la app.
 */
interface PhotoStorage {

    suspend fun importFromContentUri(uriString: String): String

    fun createCameraCaptureTarget(): CameraCaptureTarget

    fun resolveFile(relativePath: String?): File?

    fun deletePhoto(relativePath: String?)
}
