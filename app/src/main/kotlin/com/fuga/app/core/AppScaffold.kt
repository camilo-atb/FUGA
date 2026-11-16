package com.fuga.app.core

import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.fuga.app.core.navigation.Destination
import com.fuga.app.home.HomeScreen
import com.fuga.app.intentions.IntentionsScreen
import com.fuga.app.observedapps.ObservedAppsScreen
import com.fuga.app.settings.AppearanceSettings
import com.fuga.app.spaces.SpacesScreen

/** Top bar (app name, Settings), bottom navigation bar and the route skeleton. */
@Composable
fun AppScaffold(container: AppContainer, navController: NavHostController = rememberNavController()) {
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route
    // A screen another flow asked for (the onboarding leaving for Intentions, a tag opening FUGA). Handled once, then
    // cleared. Only an Activity that is RESUMED consumes it: an old instance that is being replaced or destroyed is
    // paused or stopped by then, so it cannot swallow a request meant for the instance in front (F3 field finding).
    // A cold start by a tag asks for a screen before the graph is set: wait for the first route.
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    LaunchedEffect(currentRoute != null, lifecycle) {
        if (currentRoute == null) return@LaunchedEffect
        lifecycle.repeatOnLifecycle(Lifecycle.State.RESUMED) {
            container.navigationRequest.collect { destination ->
                if (destination != null) {
                    navController.navigateTo(destination)
                    container.navigationHandled()
                }
            }
        }
    }

    val compactHeight = LocalConfiguration.current.screenHeightDp < COMPACT_HEIGHT_DP
    AppNavigationLayout(
        compactHeight = compactHeight,
        currentRoute = currentRoute,
        onNavigate = { navController.navigateTo(it) },
    ) { innerPadding ->
        NavHost(
            navController = navController,
            startDestination = Destination.Home.route,
            modifier = Modifier.padding(innerPadding),
        ) {
            composable(Destination.Home.route) {
                HomeScreen(container) { destination -> navController.navigateTo(destination) }
            }
            composable(Destination.Intentions.route) {
                IntentionsScreen(container.intentionsController)
            }
            composable(Destination.ObservedApps.route) {
                ObservedAppsScreen(container.observedAppsController)
            }
            composable(Destination.Spaces.route) {
                SpacesScreen(container.spacesController)
            }
            val placeholders = setOf(
                Destination.Settings, Destination.Home, Destination.Intentions, Destination.ObservedApps, Destination.Spaces,
            )
            Destination.entries.filter { it !in placeholders }.forEach { destination ->
                composable(destination.route) { PlaceholderScreen(destination.title, destination.body) }
            }
            composable(Destination.Settings.route) {
                val themeMode by container.themeModeHolder.mode.collectAsState()
                PlaceholderScreen(Destination.Settings.title, Destination.Settings.body) {
                    AppearanceSettings(
                        themeMode = themeMode,
                        onThemeMode = container.themeModeHolder::set,
                        languageSetting = container.localeProvider.current(),
                        onLanguageSetting = container.localeProvider::apply,
                    )
                }
            }
        }
    }
}

private fun NavHostController.navigateTo(destination: Destination) {
    navigate(destination.route) {
        popUpTo(graph.findStartDestination().id) { saveState = true }
        launchSingleTop = true
        restoreState = true
    }
}


