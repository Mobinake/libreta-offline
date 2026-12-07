package com.tufdora.libretaoffline.util

import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.LocalDate
import java.time.ZoneId
import java.time.ZoneOffset

class LibretaDateTimeTest {

    private val buenosAiresZone: ZoneId = ZoneId.of("America/Argentina/Buenos_Aires")

    @Test
    fun combineUtcDateAndTime_preservesCalendarDayAcrossTimezones() {
        val utcDateMillis = LocalDate.of(2026, 12, 7)
            .atStartOfDay(ZoneOffset.UTC)
            .toInstant()
            .toEpochMilli()

        val combinedMillis = LibretaDateTime.combineUtcDateAndTime(
            utcDateMillis = utcDateMillis,
            hour = 22,
            minute = 45,
            zoneId = buenosAiresZone,
        )

        assertEquals("07/12/2026", LibretaDateTime.formatDate(combinedMillis, buenosAiresZone))
        assertEquals("22:45", LibretaDateTime.formatTime(combinedMillis, buenosAiresZone))
        assertEquals("07/12/2026 22:45", LibretaDateTime.formatDateTime(combinedMillis, buenosAiresZone))
        assertEquals(utcDateMillis, LibretaDateTime.toUtcDatePickerMillis(combinedMillis, buenosAiresZone))
        assertEquals(22 to 45, LibretaDateTime.extractHourMinute(combinedMillis, buenosAiresZone))
    }
}
