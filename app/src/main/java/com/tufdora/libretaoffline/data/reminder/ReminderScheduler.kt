package com.tufdora.libretaoffline.data.reminder

import kotlinx.coroutines.flow.Flow

/**
 * Contrato para programar, observar y cancelar recordatorios locales por ficha.
 */
interface ReminderScheduler {

    fun observeFichaReminder(fichaId: Long): Flow<Boolean>

    fun scheduleFichaReminder(
        fichaId: Long,
        fichaTitle: String,
        delaySeconds: Long,
        note: String,
    )

    fun cancelFichaReminder(fichaId: Long)
}
