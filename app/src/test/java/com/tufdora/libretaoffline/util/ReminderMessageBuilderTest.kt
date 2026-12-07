package com.tufdora.libretaoffline.util

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ReminderMessageBuilderTest {

    @Test
    fun uniqueWorkName_and_notificationId_areDeterministicAndPositive() {
        assertEquals("ficha_reminder_42", ReminderMessageBuilder.uniqueWorkName(42L))
        val id1 = ReminderMessageBuilder.notificationIdForFicha(42L)
        val id2 = ReminderMessageBuilder.notificationIdForFicha(42L)
        assertEquals(id1, id2)
        assertTrue(id1 >= 10_001)
        assertTrue(ReminderMessageBuilder.notificationIdForFicha(0L) >= 10_001)
    }

    @Test
    fun buildNotificationContent_usesCustomNoteOrDefaultBody() {
        val withNote = ReminderMessageBuilder.buildNotificationContent(
            fichaTitle = "  Depto 2B  ",
            note = "  Revisar transferencia  ",
        )
        assertEquals("Recordatorio: Depto 2B", withNote.title)
        assertEquals("Revisar transferencia", withNote.body)

        val withoutNote = ReminderMessageBuilder.buildNotificationContent(
            fichaTitle = "   ",
            note = "   ",
        )
        assertEquals("Recordatorio de ficha", withoutNote.title)
        assertEquals("Revisá los registros y comprobantes de esta ficha.", withoutNote.body)
    }
}
