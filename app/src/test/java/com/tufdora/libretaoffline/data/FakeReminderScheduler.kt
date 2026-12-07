package com.tufdora.libretaoffline.data

import com.tufdora.libretaoffline.data.reminder.ReminderScheduler
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update

/**
 * Implementación fake en memoria de [ReminderScheduler] para tests unitarios JVM.
 */
class FakeReminderScheduler : ReminderScheduler {

    data class ScheduledCall(
        val fichaId: Long,
        val fichaTitle: String,
        val delaySeconds: Long,
        val note: String,
    )

    private val activeFichaIds = MutableStateFlow<Set<Long>>(emptySet())
    val scheduledCalls: MutableList<ScheduledCall> = mutableListOf()
    val cancelledFichaIds: MutableList<Long> = mutableListOf()

    override fun observeFichaReminder(fichaId: Long): Flow<Boolean> =
        activeFichaIds.map { fichaId in it }

    override fun scheduleFichaReminder(
        fichaId: Long,
        fichaTitle: String,
        delaySeconds: Long,
        note: String,
    ) {
        scheduledCalls.add(
            ScheduledCall(
                fichaId = fichaId,
                fichaTitle = fichaTitle,
                delaySeconds = delaySeconds,
                note = note,
            ),
        )
        activeFichaIds.update { it + fichaId }
    }

    override fun cancelFichaReminder(fichaId: Long) {
        cancelledFichaIds.add(fichaId)
        activeFichaIds.update { it - fichaId }
    }
}
