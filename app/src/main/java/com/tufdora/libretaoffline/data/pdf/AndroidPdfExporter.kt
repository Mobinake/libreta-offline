package com.tufdora.libretaoffline.data.pdf

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.ImageDecoder
import android.graphics.Paint
import android.graphics.Rect
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import androidx.core.content.FileProvider
import com.tufdora.libretaoffline.data.media.PhotoStorage
import com.tufdora.libretaoffline.model.Ficha
import com.tufdora.libretaoffline.model.FichaDetail
import com.tufdora.libretaoffline.model.Registro
import com.tufdora.libretaoffline.util.PdfContentBuilder
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.math.min
import kotlin.math.roundToInt

/**
 * Implementación de [PdfExporter] basada en [PdfDocument] y almacenamiento privado vía [FileProvider].
 */
@Singleton
class AndroidPdfExporter @Inject constructor(
    @param:ApplicationContext private val context: Context,
    private val photoStorage: PhotoStorage,
) : PdfExporter {

    private val pdfsDir: File
        get() = File(context.filesDir, PDFS_DIR).apply { mkdirs() }

    private val fileProviderAuthority: String
        get() = "${context.packageName}.fileprovider"

    override suspend fun exportRegistroPdf(
        ficha: Ficha,
        registro: Registro,
    ): PdfExportResult = withContext(Dispatchers.IO) {
        val model = PdfContentBuilder.buildRegistroPdfModel(ficha, registro)
        val targetFile = File(pdfsDir, model.fileName)
        val document = PdfDocument()

        try {
            val writer = PdfPageWriter(document)
            writer.drawHeader(model.headerTitle, model.fichaTitle, model.fichaSubtitle)
            writer.drawDivider()
            writer.drawSectionTitle(model.registroTitle)
            writer.drawBody("Categoría: ${model.category}")
            writer.drawBody("Fecha y hora: ${model.occurredAtFormatted}")
            model.amountFormatted?.let { formatted ->
                writer.drawHighlight("Importe: $formatted")
            }
            if (model.observation.isNotBlank()) {
                writer.drawSpace(6f)
                writer.drawLabel("Observación")
                writer.drawBody(model.observation)
            }

            val photoFile = photoStorage.resolveFile(registro.photoPath)
            if (photoFile != null) {
                writer.drawSpace(12f)
                writer.drawLabel("Foto adjunta")
                writer.drawSpace(4f)
                decodeSoftwareBitmapForPdf(photoFile)?.let { bitmap ->
                    try {
                        writer.drawBitmap(bitmap)
                    } finally {
                        bitmap.recycle()
                    }
                }
            }

            writer.finish()
            writeDocumentToFile(document, targetFile)
        } finally {
            document.close()
        }

        val uri = FileProvider.getUriForFile(context, fileProviderAuthority, targetFile)
        PdfExportResult(
            fileName = model.fileName,
            contentUriString = uri.toString(),
            shareSubject = model.shareSubject,
        )
    }

    override suspend fun exportFichaPdf(
        detail: FichaDetail,
    ): PdfExportResult = withContext(Dispatchers.IO) {
        val model = PdfContentBuilder.buildFichaPdfModel(
            detail = detail,
            generatedAtEpochMillis = System.currentTimeMillis(),
        )
        val targetFile = File(pdfsDir, model.fileName)
        val document = PdfDocument()

        try {
            val writer = PdfPageWriter(document)
            writer.drawHeader(model.headerTitle, model.fichaTitle, model.fichaSubtitle)
            writer.drawBody("Generado: ${model.generatedAtFormatted}")
            writer.drawHighlight("${model.registroCountLabel}  •  Total acumulado: ${model.totalAmountFormatted}")
            writer.drawDivider()

            if (model.entries.isEmpty()) {
                writer.drawBody("No hay registros cargados en esta ficha.")
            } else {
                model.entries.forEachIndexed { index, entry ->
                    writer.ensureSpace(72f)
                    writer.drawSectionTitle("${index + 1}. ${entry.title}")
                    val meta = buildString {
                        append("[${entry.category}]  •  ")
                        append(entry.occurredAtFormatted)
                        entry.amountFormatted?.let { append("  •  $it") }
                        if (entry.hasPhoto) append("  •  [Foto adjunta]")
                    }
                    writer.drawMuted(meta)
                    if (entry.observation.isNotBlank()) {
                        writer.drawBody(entry.observation)
                    }
                    writer.drawSpace(8f)
                }
            }

            writer.finish()
            writeDocumentToFile(document, targetFile)
        } finally {
            document.close()
        }

        val uri = FileProvider.getUriForFile(context, fileProviderAuthority, targetFile)
        PdfExportResult(
            fileName = model.fileName,
            contentUriString = uri.toString(),
            shareSubject = model.shareSubject,
        )
    }

    private fun decodeSoftwareBitmapForPdf(photoFile: File): Bitmap? = runCatching {
        val source = ImageDecoder.createSource(photoFile)
        ImageDecoder.decodeBitmap(source) { decoder, info, _ ->
            // PdfDocument dibuja en Canvas de software; Hardware Bitmaps lanzan excepción.
            decoder.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
            val srcWidth = info.size.width.coerceAtLeast(1)
            val srcHeight = info.size.height.coerceAtLeast(1)
            val scale = min(
                MAX_DECODED_IMAGE_PX / srcWidth.toFloat(),
                MAX_DECODED_IMAGE_PX / srcHeight.toFloat(),
            ).coerceAtMost(1f)
            val targetWidth = (srcWidth * scale).roundToInt().coerceAtLeast(1)
            val targetHeight = (srcHeight * scale).roundToInt().coerceAtLeast(1)
            decoder.setTargetSize(targetWidth, targetHeight)
        }
    }.getOrNull()

    private fun writeDocumentToFile(document: PdfDocument, targetFile: File) {
        try {
            targetFile.outputStream().use { stream ->
                document.writeTo(stream)
            }
        } catch (e: Exception) {
            if (targetFile.exists()) {
                targetFile.delete()
            }
            throw e
        }
    }

    private class PdfPageWriter(
        private val document: PdfDocument,
    ) {
        private val pageWidth = A4_WIDTH_PTS
        private val pageHeight = A4_HEIGHT_PTS
        private val margin = PAGE_MARGIN_PTS
        private val contentWidth = (pageWidth - (margin * 2)).toInt()
        private val contentBottom = pageHeight - margin

        private var pageNumber = 0
        private var currentPage: PdfDocument.Page? = null
        private var cursorY = margin

        private val headerTagPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(15, 107, 110)
            textSize = 11f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        private val titlePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(20, 24, 28)
            textSize = 18f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        private val sectionPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(28, 32, 36)
            textSize = 13.5f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        private val highlightPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(15, 107, 110)
            textSize = 12.5f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        private val labelPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(75, 85, 95)
            textSize = 10.5f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        private val bodyPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(45, 50, 56)
            textSize = 11.5f
        }
        private val mutedPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(100, 110, 120)
            textSize = 10.5f
        }
        private val dividerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(210, 218, 224)
            strokeWidth = 1f
        }

        init {
            startNewPage()
        }

        fun drawHeader(headerTag: String, title: String, subtitle: String) {
            drawTextBlock(headerTag, headerTagPaint, spacingAfter = 4f)
            drawTextBlock(title, titlePaint, spacingAfter = 4f)
            if (subtitle.isNotBlank()) {
                drawTextBlock(subtitle, mutedPaint, spacingAfter = 6f)
            }
        }

        fun drawSectionTitle(text: String) {
            drawTextBlock(text, sectionPaint, spacingAfter = 4f)
        }

        fun drawHighlight(text: String) {
            drawTextBlock(text, highlightPaint, spacingAfter = 4f)
        }

        fun drawLabel(text: String) {
            drawTextBlock(text, labelPaint, spacingAfter = 2f)
        }

        fun drawBody(text: String) {
            drawTextBlock(text, bodyPaint, spacingAfter = 4f)
        }

        fun drawMuted(text: String) {
            drawTextBlock(text, mutedPaint, spacingAfter = 3f)
        }

        fun drawDivider() {
            ensureSpace(16f)
            cursorY += 6f
            canvas().drawLine(margin, cursorY, pageWidth - margin, cursorY, dividerPaint)
            cursorY += 10f
        }

        fun drawSpace(height: Float) {
            cursorY += height
        }

        fun ensureSpace(neededHeight: Float) {
            if (cursorY + neededHeight > contentBottom) {
                startNewPage()
            }
        }

        fun drawBitmap(bitmap: Bitmap) {
            val maxDrawHeight = 320f
            val availableOnPage = contentBottom - cursorY
            if (availableOnPage < 160f) {
                startNewPage()
            }
            val effectiveMaxHeight = min(maxDrawHeight, contentBottom - cursorY)
            val scale = min(
                contentWidth / bitmap.width.toFloat(),
                effectiveMaxHeight / bitmap.height.toFloat(),
            ).coerceAtMost(1f)

            val drawWidth = (bitmap.width * scale).roundToInt().coerceAtLeast(1)
            val drawHeight = (bitmap.height * scale).roundToInt().coerceAtLeast(1)
            val left = margin.roundToInt()
            val top = cursorY.roundToInt()
            val destRect = Rect(left, top, left + drawWidth, top + drawHeight)
            canvas().drawBitmap(bitmap, null, destRect, null)
            cursorY += drawHeight + 10f
        }

        fun finish() {
            currentPage?.let { page ->
                document.finishPage(page)
                currentPage = null
            }
        }

        private fun drawTextBlock(
            text: String,
            paint: TextPaint,
            spacingAfter: Float,
        ) {
            val layout = StaticLayout.Builder
                .obtain(text, 0, text.length, paint, contentWidth)
                .setAlignment(Layout.Alignment.ALIGN_NORMAL)
                .setLineSpacing(2f, 1f)
                .build()

            ensureSpace(layout.height.toFloat() + spacingAfter)
            val canvas = canvas()
            canvas.save()
            canvas.translate(margin, cursorY)
            layout.draw(canvas)
            canvas.restore()
            cursorY += layout.height.toFloat() + spacingAfter
        }

        private fun startNewPage() {
            currentPage?.let { document.finishPage(it) }
            pageNumber += 1
            val pageInfo = PdfDocument.PageInfo.Builder(pageWidth, pageHeight, pageNumber).create()
            currentPage = document.startPage(pageInfo)
            cursorY = margin
        }

        private fun canvas(): Canvas =
            requireNotNull(currentPage).canvas
    }

    companion object {
        const val PDFS_DIR = "pdfs"
        private const val A4_WIDTH_PTS = 595
        private const val A4_HEIGHT_PTS = 842
        private const val PAGE_MARGIN_PTS = 44f
        private const val MAX_DECODED_IMAGE_PX = 1024f
    }
}
