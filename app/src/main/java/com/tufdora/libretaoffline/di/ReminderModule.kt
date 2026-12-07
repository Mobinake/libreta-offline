package com.tufdora.libretaoffline.di

import com.tufdora.libretaoffline.data.reminder.ReminderScheduler
import com.tufdora.libretaoffline.data.reminder.WorkManagerReminderScheduler
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

/**
 * Módulo Hilt que vincula [ReminderScheduler] con [WorkManagerReminderScheduler].
 */
@Module
@InstallIn(SingletonComponent::class)
abstract class ReminderModule {

    @Binds
    @Singleton
    abstract fun bindReminderScheduler(
        implementation: WorkManagerReminderScheduler,
    ): ReminderScheduler
}
