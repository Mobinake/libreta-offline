package com.tufdora.libretaoffline

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.tufdora.libretaoffline.data.reminder.ReminderNotificationHelper
import com.tufdora.libretaoffline.navigation.LibretaNavHost
import com.tufdora.libretaoffline.ui.theme.LibretaOfflineTheme
import dagger.hilt.android.AndroidEntryPoint

/**
 * Activity única Edge-to-Edge con inyección Hilt, grafo de navegación y deep-link de recordatorios.
 */
@AndroidEntryPoint
class MainActivity : ComponentActivity() {

    private var pendingFichaId by mutableStateOf<Long?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (savedInstanceState == null) {
            pendingFichaId = extractFichaId(intent)
        }
        enableEdgeToEdge()
        setContent {
            LibretaOfflineTheme {
                LibretaNavHost(
                    pendingFichaId = pendingFichaId,
                    onConsumePendingFichaId = { pendingFichaId = null },
                )
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        extractFichaId(intent)?.let { targetId ->
            pendingFichaId = targetId
        }
    }

    private fun extractFichaId(intent: Intent?): Long? {
        val raw = intent?.getLongExtra(ReminderNotificationHelper.EXTRA_FICHA_ID, -1L) ?: -1L
        return raw.takeIf { it > 0L }
    }
}
