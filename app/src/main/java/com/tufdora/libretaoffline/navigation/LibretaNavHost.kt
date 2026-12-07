package com.tufdora.libretaoffline.navigation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Modifier
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.tufdora.libretaoffline.ui.detail.FichaDetailRoute
import com.tufdora.libretaoffline.ui.fichaform.FichaFormRoute
import com.tufdora.libretaoffline.ui.fichas.FichasListRoute
import com.tufdora.libretaoffline.ui.registroform.RegistroFormRoute

/**
 * Grafo de navegación principal de Libreta Offline con rutas type-safe.
 */
@Composable
fun LibretaNavHost(
    modifier: Modifier = Modifier,
    navController: NavHostController = rememberNavController(),
    pendingFichaId: Long? = null,
    onConsumePendingFichaId: () -> Unit = {},
) {
    LaunchedEffect(pendingFichaId) {
        val targetId = pendingFichaId
        if (targetId != null && targetId > 0L) {
            navController.navigate(FichaDetailDestination(targetId)) {
                launchSingleTop = true
            }
            onConsumePendingFichaId()
        }
    }

    NavHost(
        navController = navController,
        startDestination = FichasListDestination,
        modifier = modifier,
    ) {
        composable<FichasListDestination> {
            FichasListRoute(
                onFichaClick = { fichaId ->
                    navController.navigate(FichaDetailDestination(fichaId)) {
                        launchSingleTop = true
                    }
                },
                onAddFichaClick = {
                    navController.navigate(FichaFormDestination()) {
                        launchSingleTop = true
                    }
                },
            )
        }

        composable<FichaDetailDestination> {
            FichaDetailRoute(
                onBackClick = { navController.navigateUp() },
                onEditFichaClick = { fichaId ->
                    navController.navigate(FichaFormDestination(fichaId)) {
                        launchSingleTop = true
                    }
                },
                onAddRegistroClick = { fichaId ->
                    navController.navigate(RegistroFormDestination(fichaId = fichaId)) {
                        launchSingleTop = true
                    }
                },
                onEditRegistroClick = { fichaId, registroId ->
                    navController.navigate(
                        RegistroFormDestination(
                            fichaId = fichaId,
                            registroId = registroId,
                        ),
                    ) {
                        launchSingleTop = true
                    }
                },
            )
        }

        composable<FichaFormDestination> {
            FichaFormRoute(
                onBackClick = { navController.navigateUp() },
                onSaveSuccess = { navController.navigateUp() },
            )
        }

        composable<RegistroFormDestination> {
            RegistroFormRoute(
                onBackClick = { navController.navigateUp() },
                onSaveSuccess = { navController.navigateUp() },
            )
        }
    }
}
