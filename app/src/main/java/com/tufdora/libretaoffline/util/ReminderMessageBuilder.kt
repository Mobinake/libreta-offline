package com.tufdora.libretaoffline.util

/**
 * Intervalos disponibles para programar un recordatorio local de ficha.
 */
enum class ReminderDelayOption(
    val delaySeconds: Long,
    val label: String,
) {
    TEN_SECONDS(10L, "En 10 segundos (prueba)"),
    ONE_MINUTE(60L, "En 1 minuto"),
    FIFTEEN_MINUTES(15L * 60L, "En 15 minutos"),
    ONE_HOUR(60L * 60L, "En 1 hora"),
}

/**
 * Contenido textual formateado de una notificación de recordatorio.
 */
data class ReminderNotificationContent(
    val title: String,
    val body: String,
)

/**
 * Utilidades puras JVM para nombres únicos de trabajo, IDs de notificación y mensajes.
 */
object ReminderMessageBuilder {

    private const val NOTIFICATION_ID_OFFSET = 10_000
    private const val NOTIFICATION_ID_MOD = 1_000_000L

    fun uniqueWorkName(fichaId: Long): String = "ficha_reminder_$fichaId"

    fun notificationIdForFicha(fichaId: Long): Int {
        val positive = (fichaId and 0x7FFF_FFFFL) % NOTIFICATION_ID_MOD
        return positive.toInt().coerceAtLeast(1) + NOTIFICATION_ID_OFFSET
    }

    fun buildNotificationContent(
        fichaTitle: String,
        note: String,
    ): ReminderNotificationContent {
        val cleanTitle = fichaTitle.trim()
        val cleanNote = note.trim()
        val title = if (cleanTitle.isNotEmpty()) {
            "Recordatorio: $cleanTitle"
        } else {
            "Recordatorio de ficha"
        }
        val body = cleanNote.ifEmpty {
            "Revisá los registros y comprobantes de esta ficha."
        }
        return ReminderNotificationContent(
            title = title,
            body = body,
        )
    }
}
