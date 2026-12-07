package com.tufdora.libretaoffline.util

/**
 * Resultado tipado al parsear un monto ingresado por el usuario.
 */
sealed interface AmountParseResult {
    data object Empty : AmountParseResult
    data class Valid(val cents: Long) : AmountParseResult
    data object Invalid : AmountParseResult
}

/**
 * Utilidades puras para parsear y formatear montos en centavos sin depender del locale del dispositivo.
 */
object MoneyFormatter {

    /**
     * Convierte texto libre (con `.` o `,` como separador decimal y hasta 2 decimales) a centavos.
     */
    fun parseToCents(raw: String): AmountParseResult {
        val trimmed = raw.trim()
        if (trimmed.isEmpty()) return AmountParseResult.Empty
        if (trimmed.any { it.isWhitespace() || it == '-' || it == '+' }) {
            return AmountParseResult.Invalid
        }

        val normalized = trimmed.replace(',', '.')
        val parts = normalized.split('.')
        if (parts.size > 2) return AmountParseResult.Invalid

        val wholePart = parts[0]
        val fractionPart = parts.getOrElse(1) { "" }

        if (parts.size == 2 && fractionPart.isEmpty()) return AmountParseResult.Invalid
        if (wholePart.isEmpty() && fractionPart.isEmpty()) return AmountParseResult.Invalid
        if (fractionPart.length > 2) return AmountParseResult.Invalid
        if (!wholePart.all { it.isDigit() } || !fractionPart.all { it.isDigit() }) {
            return AmountParseResult.Invalid
        }

        val wholeUnits = if (wholePart.isEmpty()) {
            0L
        } else {
            wholePart.toLongOrNull() ?: return AmountParseResult.Invalid
        }
        val fractionCents = fractionPart.padEnd(2, '0').toLong()

        return try {
            val totalCents = Math.addExact(Math.multiplyExact(wholeUnits, 100L), fractionCents)
            AmountParseResult.Valid(totalCents)
        } catch (_: ArithmeticException) {
            AmountParseResult.Invalid
        }
    }

    /**
     * Formatea centavos como moneda legible con separador de miles `.` y decimales `,` (ej. `$ 1.500,50`).
     */
    fun formatCents(cents: Long): String {
        val isNegative = cents < 0L
        val absCents = if (cents == Long.MIN_VALUE) Long.MAX_VALUE else kotlin.math.abs(cents)
        val whole = absCents / 100L
        val fraction = (absCents % 100L).toString().padStart(2, '0')
        val wholeWithSeparators = whole.toString()
            .reversed()
            .chunked(3)
            .joinToString(".")
            .reversed()
        val prefix = if (isNegative) "-$ " else "$ "
        return "$prefix$wholeWithSeparators,$fraction"
    }

    /**
     * Formatea centavos para precargar un campo editable (sin separador de miles).
     */
    fun formatCentsForInput(cents: Long): String {
        val whole = cents / 100L
        val fraction = cents % 100L
        return if (fraction == 0L) {
            whole.toString()
        } else {
            "$whole.${fraction.toString().padStart(2, '0')}"
        }
    }
}
