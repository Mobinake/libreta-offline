package com.tufdora.libretaoffline.data.reminder

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.provider.Settings
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.tufdora.libretaoffline.MainActivity
import com.tufdora.libretaoffline.R
import com.tufdora.libretaoffline.util.ReminderMessageBuilder
import com.tufdora.libretaoffline.util.ReminderNotificationContent

/**
 * Gestión del canal de notificaciones, verificación de permiso runtime y publicación local.
 */
object ReminderNotificationHelper {

    const val CHANNEL_ID = "libreta_reminders"
    const val EXTRA_FICHA_ID = "com.tufdora.libretaoffline.EXTRA_FICHA_ID"

    fun ensureChannel(context: Context) {
        val manager = context.getSystemService(NotificationManager::class.java) ?: return
        val existing = manager.getNotificationChannel(CHANNEL_ID)
        if (existing != null) return

        val channel = NotificationChannel(
            CHANNEL_ID,
            "Recordatorios de fichas",
            NotificationManager.IMPORTANCE_HIGH,
        ).apply {
            description = "Recordatorios programados desde Libreta Offline"
        }
        manager.createNotificationChannel(channel)
    }

    fun canPostNotifications(context: Context): Boolean {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS,
            ) == PackageManager.PERMISSION_GRANTED
            if (!granted) return false
        }
        return NotificationManagerCompat.from(context).areNotificationsEnabled()
    }

    fun createAppNotificationSettingsIntent(context: Context): Intent =
        Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).apply {
            putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
        }

    fun showReminderNotification(
        context: Context,
        fichaId: Long,
        content: ReminderNotificationContent,
    ): Boolean {
        ensureChannel(context)
        if (!canPostNotifications(context)) return false

        val notificationId = ReminderMessageBuilder.notificationIdForFicha(fichaId)
        val tapIntent = Intent(context, MainActivity::class.java).apply {
            putExtra(EXTRA_FICHA_ID, fichaId)
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val pendingIntent = PendingIntent.getActivity(
            context,
            notificationId,
            tapIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_notification_reminder)
            .setContentTitle(content.title)
            .setContentText(content.body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(content.body))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setCategory(NotificationCompat.CATEGORY_REMINDER)
            .setAutoCancel(true)
            .setContentIntent(pendingIntent)
            .build()

        return try {
            NotificationManagerCompat.from(context).notify(notificationId, notification)
            true
        } catch (_: SecurityException) {
            false
        }
    }
}
