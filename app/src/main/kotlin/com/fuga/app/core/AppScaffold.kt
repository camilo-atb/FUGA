package com.fuga.app.core

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Column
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
import androidx.compose.ui.unit.dp
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavType
import androidx.navigation.navArgument
import com.fuga.app.invitations.OPTIONS_ARG
import com.fuga.app.invitations.OPTIONS_ROUTE_PATTERN
import com.fuga.app.invitations.OptionsScreen
import com.fuga.app.invitations.optionsRoute
import kotlinx.coroutines.launch
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.fuga.app.core.navigation.Destination
import com.fuga.app.core.theme.resolveDarkTheme
import com.fuga.app.history.HistoryScreen
import com.fuga.app.home.HomeScreen
import com.fuga.app.intentions.IntentionsScreen
import com.fuga.app.observedapps.ObservedAppsScreen
import com.fuga.app.rato.RATO_ROUTE
import com.fuga.app.rato.RatoNoticeCard
import com.fuga.app.rato.RatoScreen
import androidx.compose.foundation.layout.Box
import androidx.compose.ui.Alignment
import androidx.compose.foundation.layout.fillMaxSize
import app.fuga.domain.onboarding.OnboardingStep
import com.fuga.app.settings.AppearanceSettings
import com.fuga.app.settings.ContinueSetupSetting
import com.fuga.app.settings.DemoBanner
import com.fuga.app.settings.DemoLimitsSection
import com.fuga.app.settings.LimitsSection
import com.fuga.app.settings.rememberPauseLine
import com.fuga.app.settings.quietEdge
import com.fuga.app.settings.DemoModeSetting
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
            launch {
                container.navigationRequest.collect { destination ->
                    if (destination != null) {
                        navController.navigateTo(destination)
                        container.navigationHandled()
                    }
                }
            }
            // An Invitation notification asked for its options screen (7.5): same gating, handled once, never replayed.
            container.optionsRequest.collect { recordId ->
                if (recordId != null) {
                    navController.navigate(optionsRoute(recordId)) { launchSingleTop = true }
                    container.optionsHandled()
                }
            }
        }
    }

    val demoEnabled by container.demoModeHolder.enabled.collectAsState()
    val demoChangeFailed by container.demoModeHolder.changeFailed.collectAsState()
    val compactHeight = LocalConfiguration.current.screenHeightDp < COMPACT_HEIGHT_DP
    AppNavigationLayout(
        compactHeight = compactHeight,
        currentRoute = currentRoute,
        onNavigate = { navController.navigateTo(it) },
        // The Claro goes behind the bar on Home. With the Demo banner on top it would be hidden under the bar, so then the
        // content keeps its place below the bar.
        contentBehindTopBar = currentRoute == Destination.Home.route && !demoEnabled,
    ) { innerPadding ->
        Column(Modifier.padding(innerPadding)) {
            // Demo_Mode indicator (11.2): on every main screen while the mode is on; it cannot be hidden.
            if (demoEnabled) DemoBanner()
            Box(Modifier.weight(1f)) {
            NavHost(
                navController = navController,
                startDestination = Destination.Home.route,
                modifier = Modifier.fillMaxSize(),
            ) {
                composable(Destination.Home.route) {
                    HomeScreen(
                        container,
                        onNavigate = { destination -> navController.navigateTo(destination) },
                        onOpenRato = { navController.navigate(RATO_ROUTE) { launchSingleTop = true } },
                    )
                }
                // The active-Rato screen is a route, not a destination of the bar (D32-N17, D30).
                composable(RATO_ROUTE) {
                    RatoScreen(container) { navController.popBackStack() }
                }
                composable(Destination.Intentions.route) {
                    IntentionsScreen(container.intentionsController)
                }
                composable(Destination.ObservedApps.route) {
                    ObservedAppsScreen(container.observedAppsController)
                }
                composable(Destination.Spaces.route) {
                    SpacesScreen(container.spacesController, container.arrivalHaptics)
                }
                composable(Destination.History.route) {
                    HistoryScreen(container.historyController, container.historyTimeFormatter)
                }
                composable(
                    OPTIONS_ROUTE_PATTERN,
                    arguments = listOf(navArgument(OPTIONS_ARG) { type = NavType.LongType }),
                ) { entry ->
                    val recordId = entry.arguments?.getLong(OPTIONS_ARG) ?: 0L
                    OptionsScreen(container.optionsController, recordId) { navController.popBackStack() }
                }
                val placeholders = setOf(
                    Destination.Settings, Destination.Home, Destination.Intentions, Destination.ObservedApps, Destination.Spaces, Destination.History,
                )
                Destination.entries.filter { it !in placeholders }.forEach { destination ->
                    composable(destination.route) { PlaceholderScreen(destination.title, destination.body) }
                }
                composable(Destination.Settings.route) {
                    val themeMode by container.themeModeHolder.mode.collectAsState()
                    val landscape by container.landscapeHolder.landscape.collectAsState()
                    val darkNow = resolveDarkTheme(themeMode, isSystemInDarkTheme())
                    PlaceholderScreen(Destination.Settings.title, Destination.Settings.body) {
                        AppearanceSettings(
                            themeMode = themeMode,
                            onThemeMode = container.themeModeHolder::set,
                            landscape = landscape,
                            dark = darkNow,
                            onLandscape = container.landscapeHolder::set,
                            languageSetting = container.localeProvider.current(),
                            onLanguageSetting = container.localeProvider::apply,
                        )
                        val setupProgress by container.onboarding.progress.collectAsState()
                        ContinueSetupSetting(
                            pending = !setupProgress.isComplete(),
                            resolved = setupProgress.results.size,
                            total = OnboardingStep.entries.size,
                            onContinue = container.onboarding::resume,
                        )
                        val limitsState by container.limitsController.state.collectAsState()
                        val pauseState by container.pauseController.state.collectAsState()
                        val pauseLine = rememberPauseLine(container.pauseController, container.clock)
                        LimitsSection(
                            state = limitsState,
                            pause = pauseLine,
                            pauseFailed = pauseState.failed,
                            quietProblems = container.limitsController::checkQuiet,
                            onCap = { container.limitsController.saveCap(it) },
                            onSaveQuiet = container.limitsController::saveQuiet,
                            onOpenThresholds = { navController.navigateTo(Destination.ObservedApps) },
                            onRequestRestore = container.limitsController::requestRestore,
                            onCancelRestore = container.limitsController::cancelRestore,
                            onConfirmRestore = { container.limitsController.confirmRestore() },
                            onStartPause = { container.pauseController.begin(it) },
                            onCancelPause = { container.pauseController.cancel() },
                        )
                        DemoModeSetting(
                            enabled = demoEnabled,
                            demoThresholdSeconds = container.thresholdConfig.demoThresholdSeconds,
                            changeFailed = demoChangeFailed,
                            onChange = container::setDemoMode,
                        )
                        val resetState by container.demoLimitsController.state.collectAsState()
                        // The reset is only for Demo_Mode: leaving the mode closes a pending confirmation or a shown message.
                        LaunchedEffect(demoEnabled) { if (!demoEnabled) container.demoLimitsController.cancel() }
                        val demoProfile = container.limitProfiles.demo
                        DemoLimitsSection(
                            demoEnabled = demoEnabled,
                            dailyCap = demoProfile.dailyCap,
                            quietStart = quietEdge(demoProfile.quietStart.hour, demoProfile.quietStart.minute),
                            quietEnd = quietEdge(demoProfile.quietEnd.hour, demoProfile.quietEnd.minute),
                            state = resetState,
                            onRequest = container.demoLimitsController::request,
                            onCancel = container.demoLimitsController::cancel,
                            onConfirm = { container.demoLimitsController.confirm() },
                        )
                    }
                }
            }
            // The start and end message of a stay (D32-N16): a short card at the bottom of every screen, a polite live region,
            // no button. The controller removes it after about 3 s.
            val ratoNotice by container.ratoController.notice.collectAsState()
            ratoNotice?.let {
                RatoNoticeCard(it, Modifier.align(Alignment.BottomCenter).padding(horizontal = 20.dp, vertical = 20.dp))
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


