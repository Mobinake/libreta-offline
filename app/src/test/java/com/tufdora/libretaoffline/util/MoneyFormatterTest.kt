package com.tufdora.libretaoffline.util

import org.junit.Assert.assertEquals
import org.junit.Test

class MoneyFormatterTest {

    @Test
    fun parseToCents_returnsEmpty_whenInputIsBlank() {
        assertEquals(AmountParseResult.Empty, MoneyFormatter.parseToCents(""))
        assertEquals(AmountParseResult.Empty, MoneyFormatter.parseToCents("   "))
    }

    @Test
    fun parseToCents_parsesValidIntegerAndDecimalFormats() {
        assertEquals(AmountParseResult.Valid(1500_00L), MoneyFormatter.parseToCents("1500"))
        assertEquals(AmountParseResult.Valid(1500_50L), MoneyFormatter.parseToCents("1500.5"))
        assertEquals(AmountParseResult.Valid(1500_50L), MoneyFormatter.parseToCents("1500,50"))
        assertEquals(AmountParseResult.Valid(50L), MoneyFormatter.parseToCents(".5"))
        assertEquals(AmountParseResult.Valid(0L), MoneyFormatter.parseToCents("0"))
    }

    @Test
    fun parseToCents_rejectsInvalidFormatsAndOverflow() {
        assertEquals(AmountParseResult.Invalid, MoneyFormatter.parseToCents("-100"))
        assertEquals(AmountParseResult.Invalid, MoneyFormatter.parseToCents("150."))
        assertEquals(AmountParseResult.Invalid, MoneyFormatter.parseToCents("150.123"))
        assertEquals(AmountParseResult.Invalid, MoneyFormatter.parseToCents("1.500,50"))
        assertEquals(AmountParseResult.Invalid, MoneyFormatter.parseToCents("12 34"))
        assertEquals(AmountParseResult.Invalid, MoneyFormatter.parseToCents("abc"))
        assertEquals(AmountParseResult.Invalid, MoneyFormatter.parseToCents("999999999999999999"))
    }

    @Test
    fun formatCents_formatsWithDotThousandsAndCommaDecimal() {
        assertEquals("$ 0,00", MoneyFormatter.formatCents(0L))
        assertEquals("$ 0,05", MoneyFormatter.formatCents(5L))
        assertEquals("$ 1.500,50", MoneyFormatter.formatCents(150_050L))
        assertEquals("$ 1.250.000,00", MoneyFormatter.formatCents(125_000_000L))
        assertEquals("-$ 2,50", MoneyFormatter.formatCents(-250L))
    }

    @Test
    fun formatCentsForInput_omitsTrailingZeroDecimals() {
        assertEquals("1500", MoneyFormatter.formatCentsForInput(150_000L))
        assertEquals("1500.50", MoneyFormatter.formatCentsForInput(150_050L))
        assertEquals("0.05", MoneyFormatter.formatCentsForInput(5L))
    }
}
