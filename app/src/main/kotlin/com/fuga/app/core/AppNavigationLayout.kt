package com.fuga.app.core

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import com.fuga.app.R
import com.fuga.app.core.navigation.Destination

/** Material "compact height" boundary: below this the window is too short for a top bar plus a bottom bar (V-1). */
const val COMPACT_HEIGHT_DP = 480

/**
 * The app frame. With enough height: top bar (name, Settings) and bottom navigation bar. With little height (landscape
 * phones, especially at 200 % font): no bars on top or bottom; a scrollable side rail holds the destinations and
 * Settings, so the screen content gets the whole height and stays scrollable (V-1). The rotation is never locked.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AppNavigationLayout(
    compactHeight: Boolean,
    currentRoute: String?,
    onNavigate: (Destination) -> Unit,
    content: @Composable (PaddingValues) -> Unit,
) {
    if (compactHeight) {
        Scaffold(contentWindowInsets = WindowInsets.systemBars.union(WindowInsets.displayCutout)) { inner ->
            Row(Modifier.padding(inner)) {
                SideRail(currentRoute, onNavigate)
                Box(Modifier.weight(1f).fillMaxHeight()) { content(PaddingValues()) }
            }
        }
        return
    }
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.app_name)) },
                actions = {
                    // IconButton keeps a 48 dp touch target.
                    IconButton(onClick = { onNavigate(Destination.Settings) }) {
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
                        onClick = { onNavigate(destination) },
                        // The visible label names the item, so the icon is decorative for screen readers.
                        icon = { Icon(destination.icon, contentDescription = null) },
                        label = { CappedLabel(destination) },
                        alwaysShowLabel = true,
                    )
                }
            }
        },
        content = content,
    )
}

/**
 * Side rail for short windows. It scrolls by itself, so at 200 % font every destination stays reachable even when
 * the six items are taller than the window.
 */
@Composable
private fun SideRail(currentRoute: String?, onNavigate: (Destination) -> Unit) {
    Surface(color = MaterialTheme.colorScheme.surfaceContainer) {
        Column(
            modifier = Modifier.width(88.dp).fillMaxHeight().verticalScroll(rememberScrollState()),
        ) {
            NavigationRailItem(
                selected = currentRoute == Destination.Settings.route,
                onClick = { onNavigate(Destination.Settings) },
                icon = {
                    Icon(
                        imageVector = Destination.Settings.icon,
                        contentDescription = stringResource(R.string.cd_open_settings),
                    )
                },
                alwaysShowLabel = false,
            )
            Destination.entries.filter { it.inBottomBar }.forEach { destination ->
                NavigationRailItem(
                    selected = currentRoute == destination.route,
                    onClick = { onNavigate(destination) },
                    icon = { Icon(destination.icon, contentDescription = null) },
                    label = { CappedLabel(destination) },
                    alwaysShowLabel = true,
                )
            }
        }
    }
}

// Five or six labels share a small space: cap only their scale so words do not break in the middle at 200 % font
// size (owner decision 12 Nov 2026). All other text keeps the full scale.
@Composable
private fun CappedLabel(destination: Destination) {
    val density = LocalDensity.current
    CompositionLocalProvider(LocalDensity provides Density(density.density, minOf(density.fontScale, 1.0f))) {
        Text(stringResource(destination.navLabel), maxLines = 2)
    }
}
