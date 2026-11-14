package com.fuga.app.core

import androidx.compose.foundation.layout.padding
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Density
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.fuga.app.R
import com.fuga.app.core.navigation.Destination
import com.fuga.app.home.HomeScreen
import com.fuga.app.intentions.IntentionsScreen
import com.fuga.app.observedapps.ObservedAppsScreen
import com.fuga.app.settings.AppearanceSettings

/** Top bar (app name, Settings), bottom navigation bar and the route skeleton. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AppScaffold(container: AppContainer, navController: NavHostController = rememberNavController()) {
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route
    // A screen another flow asked for (the onboarding leaving for Intentions). Handled once, then cleared.
    val request by container.navigationRequest.collectAsState()
    LaunchedEffect(request) {
        request?.let {
            navController.navigateTo(it)
            container.navigationHandled()
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.app_name)) },
                actions = {
                    // IconButton keeps a 48 dp touch target.
                    IconButton(onClick = { navController.navigateTo(Destination.Settings) }) {
                        Icon(
                            imageVector = Destination.Settings.icon,
                            contentDescription = stringResource(R.string.cd_open_settings),
                        )
                    }
                },
            )
        },
        bottomBar = {
            NavigationBar {
                Destination.entries.filter { it.inBottomBar }.forEach { destination ->
                    NavigationBarItem(
                        selected = currentRoute == destination.route,
                        onClick = { navController.navigateTo(destination) },
                        // The visible label names the item, so the icon is decorative for screen readers.
                        icon = { Icon(destination.icon, contentDescription = null) },
                        label = {
                            // Five labels share the width: cap only their scale so words do not break
                            // in the middle at 200 % font size. All other text keeps the full scale.
                            val density = LocalDensity.current
                            CompositionLocalProvider(
                                LocalDensity provides Density(density.density, minOf(density.fontScale, 1.0f)),
                            ) {
                                Text(stringResource(destination.navLabel), maxLines = 2)
                            }
                        },
                        alwaysShowLabel = true,
                    )
                }
            }
        },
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
            val placeholders = setOf(Destination.Settings, Destination.Home, Destination.Intentions, Destination.ObservedApps)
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
