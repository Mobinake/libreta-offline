package com.tufdora.libretaoffline.data

import com.tufdora.libretaoffline.data.pdf.PdfExportResult
import com.tufdora.libretaoffline.data.pdf.PdfExporter
import com.tufdora.libretaoffline.model.Ficha
import com.tufdora.libretaoffline.model.FichaDetail
import com.tufdora.libretaoffline.model.Registro

/**
 * Implementación fake en memoria de [PdfExporter] para tests unitarios JVM.
 */
class FakePdfExporter : PdfExporter {

    var shouldThrow: Boolean = false
    var exportedFichaCount: Int = 0
        private set
    var exportedRegistroCount: Int = 0
        private set

    override suspend fun exportRegistroPdf(ficha: Ficha, registro: Registro): PdfExportResult {
        if (shouldThrow) throw IllegalStateException("Error simulado al exportar registro")
        exportedRegistroCount += 1
        val fileName = "comprobante_registro_${registro.id}.pdf"
        return PdfExportResult(
            fileName = fileName,
            contentUriString = "content://com.tufdora.libretaoffline.fileprovider/pdfs/$fileName",
            shareSubject = "Comprobante: ${registro.title}",
        )
    }

    override suspend fun exportFichaPdf(detail: FichaDetail): PdfExportResult {
        if (shouldThrow) throw IllegalStateException("Error simulado al exportar ficha")
        exportedFichaCount += 1
        val fileName = "ficha_${detail.ficha.id}.pdf"
        return PdfExportResult(
            fileName = fileName,
            contentUriString = "content://com.tufdora.libretaoffline.fileprovider/pdfs/$fileName",
            shareSubject = "Resumen: ${detail.ficha.title}",
        )
    }
}
