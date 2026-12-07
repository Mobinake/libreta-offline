package com.tufdora.libretaoffline.di

import com.tufdora.libretaoffline.data.media.LocalPhotoStorage
import com.tufdora.libretaoffline.data.media.PhotoStorage
import com.tufdora.libretaoffline.data.pdf.AndroidPdfExporter
import com.tufdora.libretaoffline.data.pdf.PdfExporter
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

/**
 * Módulo Hilt que vincula almacenamiento de fotos y exportación PDF con sus implementaciones locales.
 */
@Module
@InstallIn(SingletonComponent::class)
abstract class MediaModule {

    @Binds
    @Singleton
    abstract fun bindPhotoStorage(
        implementation: LocalPhotoStorage,
    ): PhotoStorage

    @Binds
    @Singleton
    abstract fun bindPdfExporter(
        implementation: AndroidPdfExporter,
    ): PdfExporter
}
