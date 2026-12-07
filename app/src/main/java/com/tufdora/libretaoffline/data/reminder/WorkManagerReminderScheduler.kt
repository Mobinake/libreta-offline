package com.tufdora.libretaoffline.data.reminder

import android.content.Context
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkInfo
import androidx.work.WorkManager
import androidx.work.workDataOf
import com.tufdora.libretaoffline.util.ReminderMessageBuilder
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.util.concurrent.TimeUnit
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Implementación de [ReminderScheduler] respaldada por `WorkManager` (`OneTimeWorkRequest`).
 */
@Singleton
class WorkManagerReminderScheduler @Inject constructor(
    @param:ApplicationContext private val context: Context,
) : ReminderScheduler {

    private val workManager: WorkManager
        get() = WorkManager.getInstance(context)

    override fun observeFichaReminder(fichaId: Long): Flow<Boolean> =
        workManager.getWorkInfosForUniqueWorkFlow(ReminderMessageBuilder.uniqueWorkName(fichaId))
            .map { infos ->
                infos.any { info ->
                    info.state == WorkInfo.State.ENQUEUED || info.state == WorkInfo.State.RUNNING
                }
            }

    override fun scheduleFichaReminder(
        fichaId: Long,
        fichaTitle: String,
        delaySeconds: Long,
        note: String,
    ) {
        val data = workDataOf(
            FichaReminderWorker.KEY_FICHA_ID to fichaId,
            FichaReminderWorker.KEY_FALLBACK_TITLE to fichaTitle.trim(),
            FichaReminderWorker.KEY_NOTE to note.trim(),
        )
        val request = OneTimeWorkRequestBuilder<FichaReminderWorker>()
            .setInitialDelay(delaySeconds.coerceAtLeast(1L), TimeUnit.SECONDS)
            .addTag(TAG_FICHA_REMINDER)
            .setInputData(data)
            .build()

        workManager.enqueueUniqueWork(
            ReminderMessageBuilder.uniqueWorkName(fichaId),
            ExistingWorkPolicy.REPLACE,
            request,
        )
    }

    override fun cancelFichaReminder(fichaId: Long) {
        workManager.cancelUniqueWork(ReminderMessageBuilder.uniqueWorkName(fichaId))
    }

    companion object {
        const val TAG_FICHA_REMINDER = "ficha_reminder"
    }
}
