package com.openappslabs.coffee.ui.navigation

import android.appwidget.AppWidgetManager
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavGraphBuilder
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.openappslabs.coffee.ui.screens.aboutscreen.AboutScreen
import com.openappslabs.coffee.ui.screens.homescreen.HomeScreen
import com.openappslabs.coffee.ui.screens.onboardingscreen.OnboardingScreen
import com.openappslabs.coffee.ui.screens.settingsscreen.SettingsScreen
import com.openappslabs.coffee.ui.screens.widgetscreen.WidgetScreen
import com.openappslabs.coffee.utils.findActivity
import com.openappslabs.coffee.utils.hasNotificationPermission

@Composable
fun AppNavGraph(
    navController: NavHostController = rememberNavController(),
    appWidgetId: Int,
    openWidgetSheet: Boolean = false,
    viewModel: AppNavViewModel = hiltViewModel()
) {
    val startDestination by viewModel.startDestination.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val activity = remember(context) { context.findActivity() }
    val effectiveStartDestination: Screen? = when {
        appWidgetId != AppWidgetManager.INVALID_APPWIDGET_ID -> Screen.Widget(appWidgetId)
        openWidgetSheet -> Screen.Widget(AppWidgetManager.INVALID_APPWIDGET_ID)
        else -> startDestination
    }

    val onAboutClick = remember(navController) {
        {
            val currentState = navController.currentBackStackEntry?.lifecycle?.currentState
            if (currentState?.isAtLeast(Lifecycle.State.RESUMED) == true) {
                navController.navigate(Screen.About) {
                    launchSingleTop = true
                }
            }
        }
    }

    val onSettingsClick = remember(navController) {
        {
            val currentState = navController.currentBackStackEntry?.lifecycle?.currentState
            if (currentState?.isAtLeast(Lifecycle.State.RESUMED) == true) {
                navController.navigate(Screen.Settings) {
                    launchSingleTop = true
                }
            }
        }
    }

    val onAddWidgetClick = remember(navController) {
        {
            val currentState = navController.currentBackStackEntry?.lifecycle?.currentState
            if (currentState?.isAtLeast(Lifecycle.State.RESUMED) == true) {
                navController.navigate(Screen.Widget(AppWidgetManager.INVALID_APPWIDGET_ID)) {
                    launchSingleTop = true
                }
            }
        }
    }

    val onBackClick = remember(navController) {
        {
            val currentState = navController.currentBackStackEntry?.lifecycle?.currentState
            if (currentState?.isAtLeast(Lifecycle.State.RESUMED) == true) {
                navController.popBackStack()
            }
            Unit
        }
    }

    val onWidgetNavigateBack = remember(navController, activity) {
        {
            val currentState = navController.currentBackStackEntry?.lifecycle?.currentState
            if (currentState?.isAtLeast(Lifecycle.State.RESUMED) == true) {
                if (!navController.popBackStack()) {
                    activity?.finish()
                }
            }
            Unit
        }
    }

    if (effectiveStartDestination != null) {
        NavHost(
            navController = navController,
            startDestination = effectiveStartDestination,
            enterTransition = Navimation.enterTransition,
            exitTransition = Navimation.exitTransition,
            popEnterTransition = Navimation.popEnterTransition,
            popExitTransition = Navimation.popExitTransition
        ) {

            composable<Screen.Onboarding> {
                OnboardingScreen(
                    onComplete = {
                        navController.navigate(Screen.Home) {
                            popUpTo(Screen.Onboarding) { inclusive = true }
                        }
                    }
                )
            }

            homeScreenRoute(
                onSettingsClick = onSettingsClick,
                onAddWidgetClick = onAddWidgetClick,
                onRequireNotificationPermission = {
                    navController.navigate(Screen.Onboarding) {
                        popUpTo<Screen.Home> { inclusive = true }
                        launchSingleTop = true
                    }
                }
            )

            settingsScreenRoute(
                onBackClick = onBackClick,
                onAboutClick = onAboutClick
            )

            aboutScreenRoute(onBackClick = onBackClick)

            widgetScreenRoute(onNavigateBack = onWidgetNavigateBack)
        }
    }
}

private fun NavGraphBuilder.homeScreenRoute(
    onSettingsClick: () -> Unit,
    onAddWidgetClick: () -> Unit,
    onRequireNotificationPermission: () -> Unit
) {
    composable<Screen.Home> {
        val context = LocalContext.current
        val lifecycleOwner = LocalLifecycleOwner.current
        DisposableEffect(lifecycleOwner, context) {
            val observer = LifecycleEventObserver { _, event ->
                if (event == Lifecycle.Event.ON_RESUME && !context.hasNotificationPermission()) {
                    onRequireNotificationPermission()
                }
            }
            lifecycleOwner.lifecycle.addObserver(observer)
            onDispose {
                lifecycleOwner.lifecycle.removeObserver(observer)
            }
        }

        HomeScreen(
            onSettingsClick = onSettingsClick,
            onAddWidgetClick = onAddWidgetClick
        )
    }
}

private fun NavGraphBuilder.settingsScreenRoute(
    onBackClick: () -> Unit,
    onAboutClick: () -> Unit
) {
    composable<Screen.Settings> {
        SettingsScreen(
            onBackClick = onBackClick,
            onAboutClick = onAboutClick
        )
    }
}

private fun NavGraphBuilder.aboutScreenRoute(onBackClick: () -> Unit) {
    composable<Screen.About> {
        AboutScreen(onBackClick = onBackClick)
    }
}

private fun NavGraphBuilder.widgetScreenRoute(onNavigateBack: () -> Unit) {
    composable<Screen.Widget> {
        WidgetScreen(onNavigateBack = onNavigateBack)
    }
}