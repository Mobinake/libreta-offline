package com.tufdora.libretaoffline

import android.app.Application
import dagger.hilt.android.HiltAndroidApp

/**
 * Punto de entrada de la aplicación requerido por Hilt para generar el grafo raíz.
 */
@HiltAndroidApp
class LibretaOfflineApplication : Application()
