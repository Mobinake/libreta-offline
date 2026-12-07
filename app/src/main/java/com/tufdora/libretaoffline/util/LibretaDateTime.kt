package com.tufdora.libretaoffline.util

import java.time.Instant
import java.time.LocalTime
import java.time.ZoneId
import java.time.ZoneOffset
import java.time.ZonedDateTime
import java.time.format.DateTimeFormatter
import java.util.Locale

private val DATE_FORMATTER: DateTimeFormatter =
    DateTimeFormatter.ofPattern("dd/MM/yyyy", Locale.ROOT)

private val TIME_FORMATTER: DateTimeFormatter =
    DateTimeFormatter.ofPattern("HH:mm", Locale.ROOT)

private val DATE_TIME_FORMATTER: DateTimeFormatter =
    DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm", Locale.ROOT)

/**
 * Utilidades de fecha y hora con manejo explícito de UTC para Material 3 `DatePicker`.
 */
object LibretaDateTime {

    /**
     * Formatea un instante en milisegundos como `dd/MM/yyyy HH:mm`.
     */
    fun formatDateTime(
        epochMillis: Long,
        zoneId: ZoneId = ZoneId.systemDefault(),
    ): String = Instant.ofEpochMilli(epochMillis)
        .atZone(zoneId)
        .format(DATE_TIME_FORMATTER)

    /**
     * Formatea un instante en milisegundos como `dd/MM/yyyy`.
     */
    fun formatDate(
        epochMillis: Long,
        zoneId: ZoneId = ZoneId.systemDefault(),
    ): String = Instant.ofEpochMilli(epochMillis)
        .atZone(zoneId)
        .format(DATE_FORMATTER)

    /**
     * Formatea un instante en milisegundos como `HH:mm`.
     */
    fun formatTime(
        epochMillis: Long,
        zoneId: ZoneId = ZoneId.systemDefault(),
    ): String = Instant.ofEpochMilli(epochMillis)
        .atZone(zoneId)
        .format(TIME_FORMATTER)

    /**
     * Combina la fecha en medianoche UTC devuelta por `DatePicker` con una hora local
     * sin sufrir corrimientos de día por zona horaria.
     */
    fun combineUtcDateAndTime(
        utcDateMillis: Long,
        hour: Int,
        minute: Int,
        zoneId: ZoneId = ZoneId.systemDefault(),
    ): Long {
        val localDate = Instant.ofEpochMilli(utcDateMillis).atZone(ZoneOffset.UTC).toLocalDate()
        val localTime = LocalTime.of(hour, minute)
        return ZonedDateTime.of(localDate, localTime, zoneId).toInstant().toEpochMilli()
    }

    /**
     * Convierte un instante local a milisegundos en medianoche UTC para inicializar `DatePicker`.
     */
    fun toUtcDatePickerMillis(
        epochMillis: Long,
        zoneId: ZoneId = ZoneId.systemDefault(),
    ): Long {
        val localDate = Instant.ofEpochMilli(epochMillis).atZone(zoneId).toLocalDate()
        return localDate.atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli()
    }

    /**
     * Extrae el par `(hora, minuto)` en la zona horaria indicada.
     */
    fun extractHourMinute(
        epochMillis: Long,
        zoneId: ZoneId = ZoneId.systemDefault(),
    ): Pair<Int, Int> {
        val zoned = Instant.ofEpochMilli(epochMillis).atZone(zoneId)
        return zoned.hour to zoned.minute
    }
}
