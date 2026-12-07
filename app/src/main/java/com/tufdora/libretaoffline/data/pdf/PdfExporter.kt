package com.tufdora.libretaoffline.data.pdf

import com.tufdora.libretaoffline.model.Ficha
import com.tufdora.libretaoffline.model.FichaDetail
import com.tufdora.libretaoffline.model.Registro

/**
 * Resultado de la generación local de un PDF listo para abrir o compartir vía `FileProvider`.
 */
data class PdfExportResult(
    val fileName: String,
    val contentUriString: String,
    val shareSubject: String,
)

/**
 * Contrato para exportar comprobantes de registros o resúmenes de fichas a formato PDF.
 */
interface PdfExporter {

    suspend fun exportRegistroPdf(ficha: Ficha, registro: Registro): PdfExportResult

    suspend fun exportFichaPdf(detail: FichaDetail): PdfExportResult
}
