package com.tufdora.libretaoffline.di

import android.content.Context
import androidx.room.Room
import com.tufdora.libretaoffline.data.local.FichaDao
import com.tufdora.libretaoffline.data.local.LibretaDatabase
import com.tufdora.libretaoffline.data.local.LibretaDatabaseMigrations
import com.tufdora.libretaoffline.data.local.RegistroDao
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

/**
 * Módulo Hilt que provee la instancia única de [LibretaDatabase] y sus DAOs.
 */
@Module
@InstallIn(SingletonComponent::class)
object DatabaseModule {

    @Provides
    @Singleton
    fun provideLibretaDatabase(
        @ApplicationContext context: Context,
    ): LibretaDatabase = Room.databaseBuilder(
        context,
        LibretaDatabase::class.java,
        "libreta_offline.db",
    )
        .addMigrations(LibretaDatabaseMigrations.MIGRATION_1_2)
        .build()

    @Provides
    fun provideFichaDao(database: LibretaDatabase): FichaDao = database.fichaDao()

    @Provides
    fun provideRegistroDao(database: LibretaDatabase): RegistroDao = database.registroDao()
}
