package com.tufdora.libretaoffline.util

import com.tufdora.libretaoffline.model.Ficha
import com.tufdora.libretaoffline.model.FichaDetail
import com.tufdora.libretaoffline.model.Registro
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.ZoneOffset

class PdfContentBuilderTest {

    private val ficha = Ficha(
        id = 7L,
        title = "Depto 2B — Alquiler",
        subtitle = "Inquilino: Juan Pérez",
        createdAtEpochMillis = 1_765_100_000_000L,
        updatedAtEpochMillis = 1_765_120_000_000L,
    )

    @Test
    fun buildRegistroPdfModel_formatsFieldsAndSafeFileName() {
        val registro = Registro(
            id = 12L,
            fichaId = 7L,
            title = "Pago luz / Edenor!",
            amountCents = 24_550_50L,
            observation = "Factura abonada.",
            photoPath = "photos/recibo.jpg",
            occurredAtEpochMillis = 1_765_120_000_000L,
            createdAtEpochMillis = 1_765_120_000_000L,
            category = "Comprobante",
        )

        val model = PdfContentBuilder.buildRegistroPdfModel(ficha, registro, ZoneOffset.UTC)

        assertEquals("comprobante_registro_12_pago_luz_edenor.pdf", model.fileName)
        assertEquals("Comprobante", model.category)
        assertEquals("$ 24.550,50", model.amountFormatted)
        assertTrue(model.hasPhoto)
        assertEquals("Comprobante: Pago luz / Edenor! (Depto 2B — Alquiler)", model.shareSubject)
    }

    @Test
    fun buildFichaPdfModel_summarizesCountTotalAndEntries() {
        val registros = listOf(
            Registro(1L, 7L, "Alquiler", 100_000_00L, "", null, 1_765_120_000_000L, 1_765_120_000_000L),
            Registro(2L, 7L, "Nota sin monto", null, "Revisión", "photos/a.jpg", 1_765_110_000_000L, 1_765_110_000_000L),
        )
        val model = PdfContentBuilder.buildFichaPdfModel(
            detail = FichaDetail(ficha, registros),
            generatedAtEpochMillis = 1_765_130_000_000L,
            zoneId = ZoneOffset.UTC,
        )

        assertEquals("ficha_7_depto_2b_alquiler.pdf", model.fileName)
        assertEquals("2 registros", model.registroCountLabel)
        assertEquals("$ 100.000,00", model.totalAmountFormatted)
        assertEquals(2, model.entries.size)
        assertEquals("General", model.entries[0].category)
        assertFalse(model.entries[0].hasPhoto)
        assertNull(model.entries[1].amountFormatted)
        assertTrue(model.entries[1].hasPhoto)
    }

    @Test
    fun sanitizeFileToken_fallsBackWhenNoAlphanumericChars() {
        assertEquals("comprobante", PdfContentBuilder.sanitizeFileToken("/// --- !!!"))
    }
}
