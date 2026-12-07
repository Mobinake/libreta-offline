package com.tufdora.libretaoffline.data.reminder

import android.content.Context
import androidx.hilt.work.HiltWorker
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.tufdora.libretaoffline.data.LibretaRepository
import com.tufdora.libretaoffline.util.ReminderMessageBuilder
import dagger.assisted.Assisted
import dagger.assisted.AssistedInject

/**
 * Worker de WorkManager inyectado con Hilt que verifica la ficha en Room y dispara la notificación.
 */
@HiltWorker
class FichaReminderWorker @AssistedInject constructor(
    @Assisted appContext: Context,
    @Assisted workerParams: WorkerParameters,
    private val repository: LibretaRepository,
) : CoroutineWorker(appContext, workerParams) {

    override suspend fun doWork(): Result {
        val fichaId = inputData.getLong(KEY_FICHA_ID, -1L)
        if (fichaId <= 0L) return Result.failure()

        val ficha = repository.getFicha(fichaId) ?: return Result.success()
        val note = inputData.getString(KEY_NOTE).orEmpty()
        val content = ReminderMessageBuilder.buildNotificationContent(
            fichaTitle = ficha.title,
            note = note,
        )
        ReminderNotificationHelper.showReminderNotification(
            context = applicationContext,
            fichaId = fichaId,
            content = content,
        )
        return Result.success()
    }

    companion object {
        const val KEY_FICHA_ID = "ficha_id"
        const val KEY_FALLBACK_TITLE = "fallback_title"
        const val KEY_NOTE = "note"
    }
}
