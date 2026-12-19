package tech.messagelab.agent.ui.navigation

import androidx.compose.animation.*
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import tech.messagelab.agent.core.util.AppEvent
import tech.messagelab.agent.core.util.EventBus
import tech.messagelab.agent.ui.components.PermissionHandler
import tech.messagelab.agent.ui.home.HomeScreen
import tech.messagelab.agent.ui.pairing.PairingScreen
import tech.messagelab.agent.ui.settings.SettingsScreen
import kotlinx.coroutines.flow.collectLatest

@Composable
fun AppNavigation(startDestination: String) {
    val navController = rememberNavController()
    
    LaunchedEffect(Unit) {
        EventBus.events.collectLatest { event ->
            if (event is AppEvent.TokenCleared) {
                navController.navigate(Screen.Pairing.route) {
                    popUpTo(0) { inclusive = true }
                }
            }
        }
    }

    PermissionHandler {
        NavHost(
            navController = navController,
            startDestination = startDestination,
            enterTransition = {
                fadeIn(animationSpec = tween(400)) + 
                slideIntoContainer(
                    towards = AnimatedContentTransitionScope.SlideDirection.Start,
                    animationSpec = tween(400, easing = FastOutSlowInEasing),
                )
            },
            exitTransition = {
                fadeOut(animationSpec = tween(400)) +
                slideOutOfContainer(
                    towards = AnimatedContentTransitionScope.SlideDirection.Start,
                    animationSpec = tween(400, easing = FastOutSlowInEasing)
                )
            },
            popEnterTransition = {
                fadeIn(animationSpec = tween(400)) +
                slideIntoContainer(
                    towards = AnimatedContentTransitionScope.SlideDirection.End,
                    animationSpec = tween(400, easing = FastOutSlowInEasing)
                )
            },
            popExitTransition = {
                fadeOut(animationSpec = tween(400)) +
                slideOutOfContainer(
                    towards = AnimatedContentTransitionScope.SlideDirection.End,
                    animationSpec = tween(400, easing = FastOutSlowInEasing)
                )
            }
        ) {
            composable(Screen.Pairing.route) {
                PairingScreen(
                    onPairingSuccess = {
                        navController.navigate(Screen.Home.route) {
                            popUpTo(Screen.Pairing.route) { inclusive = true }
                        }
                    }
                )
            }
            composable(Screen.Home.route) {
                HomeScreen(
                    onNavigateToSettings = {
                        navController.navigate(Screen.Settings.route)
                    },
                    onNavigateToPairing = {
                        navController.navigate(Screen.Pairing.route) {
                            popUpTo(Screen.Home.route) { inclusive = true }
                        }
                    }
                )
            }
            composable(Screen.Settings.route) {
                SettingsScreen(
                    onBack = { navController.popBackStack() },
                    onLogout = {
                        navController.navigate(Screen.Pairing.route) {
                            popUpTo(Screen.Home.route) { inclusive = true }
                        }
                    }
                )
            }
        }
    }
}

sealed class Screen(val route: String) {
    data object Pairing : Screen("pairing")
    data object Home : Screen("home")
    data object Settings : Screen("settings")
}
