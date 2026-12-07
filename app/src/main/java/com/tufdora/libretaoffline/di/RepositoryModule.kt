package com.tufdora.libretaoffline.di

import com.tufdora.libretaoffline.data.LibretaRepository
import com.tufdora.libretaoffline.data.RoomLibretaRepository
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

/**
 * Módulo Hilt que vincula [LibretaRepository] con su implementación local en Room.
 */
@Module
@InstallIn(SingletonComponent::class)
abstract class RepositoryModule {

    @Binds
    @Singleton
    abstract fun bindLibretaRepository(
        implementation: RoomLibretaRepository,
    ): LibretaRepository
}
