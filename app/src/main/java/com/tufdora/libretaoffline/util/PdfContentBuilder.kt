package com.tufdora.libretaoffline.util

import com.tufdora.libretaoffline.model.Ficha
import com.tufdora.libretaoffline.model.FichaDetail
import com.tufdora.libretaoffline.model.Registro
import java.time.ZoneId

/**
 * Modelo textual preparado para renderizar el comprobante PDF de un [Registro].
 */
data class RegistroPdfDocumentModel(
    val fileName: String,
    val shareSubject: String,
    val headerTitle: String,
    val fichaTitle: String,
    val fichaSubtitle: String,
    val registroTitle: String,
    val category: String,
    val occurredAtFormatted: String,
    val amountFormatted: String?,
    val observation: String,
    val hasPhoto: Boolean,
)

/**
 * Línea resumida de un [Registro] dentro del reporte PDF de una [Ficha].
 */
data class FichaPdfEntry(
    val title: String,
    val category: String,
    val occurredAtFormatted: String,
    val amountFormatted: String?,
    val observation: String,
    val hasPhoto: Boolean,
)

/**
 * Modelo textual preparado para renderizar el resumen PDF de una [FichaDetail].
 */
data class FichaPdfDocumentModel(
    val fileName: String,
    val shareSubject: String,
    val headerTitle: String,
    val fichaTitle: String,
    val fichaSubtitle: String,
    val generatedAtFormatted: String,
    val registroCountLabel: String,
    val totalAmountFormatted: String,
    val entries: List<FichaPdfEntry>,
)

/**
 * Constructor puro (sin dependencias Android) de los contenidos y nombres de comprobantes PDF.
 */
object PdfContentBuilder {

    fun buildRegistroPdfModel(
        ficha: Ficha,
        registro: Registro,
        zoneId: ZoneId = ZoneId.systemDefault(),
    ): RegistroPdfDocumentModel {
        val slug = sanitizeFileToken(registro.title)
        return RegistroPdfDocumentModel(
            fileName = "comprobante_registro_${registro.id}_$slug.pdf",
            shareSubject = "Comprobante: ${registro.title} (${ficha.title})",
            headerTitle = "Libreta Offline — Comprobante de registro",
            fichaTitle = ficha.title,
            fichaSubtitle = ficha.subtitle,
            registroTitle = registro.title,
            category = registro.category,
            occurredAtFormatted = LibretaDateTime.formatDateTime(
                epochMillis = registro.occurredAtEpochMillis,
                zoneId = zoneId,
            ),
            amountFormatted = registro.amountCents?.let(MoneyFormatter::formatCents),
            observation = registro.observation,
            hasPhoto = !registro.photoPath.isNullOrBlank(),
        )
    }

    fun buildFichaPdfModel(
        detail: FichaDetail,
        generatedAtEpochMillis: Long,
        zoneId: ZoneId = ZoneId.systemDefault(),
    ): FichaPdfDocumentModel {
        val slug = sanitizeFileToken(detail.ficha.title)
        val countLabel = if (detail.registros.size == 1) {
            "1 registro"
        } else {
            "${detail.registros.size} registros"
        }

        return FichaPdfDocumentModel(
            fileName = "ficha_${detail.ficha.id}_$slug.pdf",
            shareSubject = "Resumen de ficha: ${detail.ficha.title}",
            headerTitle = "Libreta Offline — Resumen de ficha",
            fichaTitle = detail.ficha.title,
            fichaSubtitle = detail.ficha.subtitle,
            generatedAtFormatted = LibretaDateTime.formatDateTime(
                epochMillis = generatedAtEpochMillis,
                zoneId = zoneId,
            ),
            registroCountLabel = countLabel,
            totalAmountFormatted = MoneyFormatter.formatCents(detail.totalAmountCents),
            entries = detail.registros.map { registro ->
                FichaPdfEntry(
                    title = registro.title,
                    category = registro.category,
                    occurredAtFormatted = LibretaDateTime.formatDateTime(
                        epochMillis = registro.occurredAtEpochMillis,
                        zoneId = zoneId,
                    ),
                    amountFormatted = registro.amountCents?.let(MoneyFormatter::formatCents),
                    observation = registro.observation,
                    hasPhoto = !registro.photoPath.isNullOrBlank(),
                )
            },
        )
    }

    fun sanitizeFileToken(raw: String): String {
        val cleaned = raw
            .lowercase()
            .replace(Regex("[^a-z0-9]+"), "_")
            .trim('_')
            .take(32)
            .trim('_')
        return cleaned.ifEmpty { "comprobante" }
    }
}
