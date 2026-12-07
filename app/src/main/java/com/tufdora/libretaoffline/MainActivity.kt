package com.tufdora.libretaoffline

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.tufdora.libretaoffline.navigation.LibretaNavHost
import com.tufdora.libretaoffline.ui.theme.LibretaOfflineTheme
import dagger.hilt.android.AndroidEntryPoint

/**
 * Activity única Edge-to-Edge con inyección Hilt y grafo de navegación Compose.
 */
@AndroidEntryPoint
class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            LibretaOfflineTheme {
                LibretaNavHost()
            }
        }
    }
}
