package com.fuga.app.core

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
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
import androidx.compose.material3.NavigationBarItemColors
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRailItemColors
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.platform.LocalLayoutDirection
import com.fuga.app.R
import com.fuga.app.core.theme.FugaColors
import com.fuga.app.core.ui.ClaroHeightHome
import com.fuga.app.core.ui.TouchTarget
import com.fuga.app.core.ui.claroHeight
import com.fuga.app.core.navigation.Destination
import com.fuga.app.core.theme.fugaColors
import com.fuga.app.core.theme.navigationPalette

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
    contentBehindTopBar: Boolean = currentRoute == Destination.Home.route,
    insets: WindowInsets = WindowInsets.systemBars.union(WindowInsets.displayCutout),
    content: @Composable (PaddingValues) -> Unit,
) {
    if (compactHeight) {
        CompactFrame(currentRoute, onNavigate, contentBehindTopBar, insets, content)
        return
    }
    // Home draws the Claro behind the status bar and the top bar; Home reports once it is scrolled (see TopBarOverlay).
    var scrolled by remember { mutableStateOf(false) }
    val colors = MaterialTheme.fugaColors
    Scaffold(
        topBar = {
            TopAppBar(
                modifier = Modifier.testTag(TOP_BAR_TAG),
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = topBarContainerColor(colors, contentBehindTopBar, scrolled),
                    scrolledContainerColor = topBarContainerColor(colors, contentBehindTopBar, scrolled),
                    titleContentColor = colors.texto,
                    actionIconContentColor = colors.texto,
                ),
                title = { Text(stringResource(R.string.app_name)) },
                actions = {
                    // IconButton keeps a 48 dp touch target.
                    IconButton(onClick = { onNavigate(Destination.Settings) }, modifier = Modifier.size(TouchTarget)) {
                        Icon(
                            imageVector = Destination.Settings.icon,
                            contentDescription = stringResource(R.string.cd_open_settings),
                        )
                    }
                },
            )
        },
        bottomBar = {
            NavigationBar(containerColor = navigationPalette(MaterialTheme.fugaColors).container) {
                Destination.entries.filter { it.inBottomBar }.forEach { destination ->
                    val selected = currentRoute == destination.route
                    NavigationBarItem(
                        selected = selected,
                        onClick = { onNavigate(destination) },
                        // The visible label names the item, so the icon is decorative for screen readers.
                        icon = { Icon(if (selected) destination.icon else destination.outlinedIcon, contentDescription = null) },
                        label = { CappedLabel(destination) },
                        alwaysShowLabel = true,
                        colors = fugaNavigationItemColors(),
                    )
                }
            }
        },
    ) { inner ->
        if (contentBehindTopBar) {
            val direction = LocalLayoutDirection.current
            val padding = PaddingValues(
                start = inner.calculateStartPadding(direction),
                end = inner.calculateEndPadding(direction),
                bottom = inner.calculateBottomPadding(),
            )
            CompositionLocalProvider(LocalTopBarOverlay provides TopBarOverlay(inner.calculateTopPadding()) { scrolled = it }) {
                content(padding)
            }
        } else {
            content(inner)
        }
    }
}

/**
 * The short-window frame (F8). Backgrounds reach the window edges; what the person touches or reads stays in the safe area:
 * the rail Surface covers the whole height and the cutout side, and its items sit inside it with the insets as padding; the
 * content gets the top, end and bottom insets as padding, except Home, whose Claro bleeds behind the status bar and to the
 * right edge (it receives the top and end insets through [TopBarOverlay] and pads its own elements).
 */
@Composable
private fun CompactFrame(
    currentRoute: String?,
    onNavigate: (Destination) -> Unit,
    contentBehindTopBar: Boolean,
    insets: WindowInsets,
    content: @Composable (PaddingValues) -> Unit,
) {
    val direction = LocalLayoutDirection.current
    val safe = insets.asPaddingValues()
    val start = safe.calculateStartPadding(direction)
    val end = safe.calculateEndPadding(direction)
    val top = safe.calculateTopPadding()
    val bottom = safe.calculateBottomPadding()
    Scaffold(contentWindowInsets = WindowInsets(0.dp, 0.dp, 0.dp, 0.dp)) { none ->
        BoxWithConstraints(Modifier.fillMaxSize().padding(none)) {
        val windowHeight = maxHeight
        Row(Modifier.fillMaxSize()) {
            SideRail(currentRoute, onNavigate, PaddingValues(start = start, top = top, bottom = bottom))
            Box(Modifier.weight(1f).fillMaxHeight()) {
                if (contentBehindTopBar) {
                    CompositionLocalProvider(LocalTopBarOverlay provides TopBarOverlay(top, end, compact = true, claroHeight = claroHeight(windowHeight, compactHeight = true)) { }) {
                        content(PaddingValues(bottom = bottom))
                    }
                } else {
                    content(PaddingValues(end = end, top = top, bottom = bottom))
                }
            }
        }
        }
    }
}

/** Test tag of the top bar. */
const val TOP_BAR_TAG = "top_bar"

/**
 * What a screen drawn behind the top bar needs to know: [inset] is the height of the status bar plus the bar (the part of the
 * screen the content must make room for), and [reportScrolled] tells the layout the content has moved up, so the bar stops
 * being transparent and never sits over text. The default is "nothing behind the bar". In a short window (F8) [endInset] is the
 * right safe inset, [compact] says the content is beside a side rail, and [claroHeight] is the shorter Claro.
 */
class TopBarOverlay(
    val inset: Dp,
    val endInset: Dp = 0.dp,
    val compact: Boolean = false,
    val claroHeight: Dp = ClaroHeightHome,
    val reportScrolled: (Boolean) -> Unit,
)

val LocalTopBarOverlay = compositionLocalOf { TopBarOverlay(0.dp) { } }

/** Test tag of the side rail Surface. */
const val SIDE_RAIL_TAG = "side_rail"

/**
 * Container of the top bar. On Home, over the Claro and before any scrolling, it is transparent: the sky starts at `fondo`, so
 * the wordmark (`texto`) keeps the contrast it has on every screen. Everywhere else, and once Home scrolls, it is `fondo`.
 */
fun topBarContainerColor(colors: FugaColors, home: Boolean, scrolled: Boolean = false): Color =
    if (home && !scrolled) Color.Transparent else colors.fondo

/**
 * Side rail for short windows. It scrolls by itself, so at 200 % font every destination stays reachable even when
 * the six items are taller than the window.
 */
@Composable
private fun SideRail(currentRoute: String?, onNavigate: (Destination) -> Unit, safe: PaddingValues) {
    val direction = LocalLayoutDirection.current
    // The Surface is as wide as the rail plus the cutout side and as tall as the window; the items sit inside it.
    Surface(
        color = navigationPalette(MaterialTheme.fugaColors).container,
        modifier = Modifier.width(88.dp + safe.calculateStartPadding(direction)).fillMaxHeight().testTag(SIDE_RAIL_TAG),
    ) {
        Column(
            modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(safe),
        ) {
            NavigationRailItem(
                selected = currentRoute == Destination.Settings.route,
                onClick = { onNavigate(Destination.Settings) },
                icon = {
                    val selected = currentRoute == Destination.Settings.route
                    Icon(
                        imageVector = if (selected) Destination.Settings.icon else Destination.Settings.outlinedIcon,
                        contentDescription = stringResource(R.string.cd_open_settings),
                    )
                },
                alwaysShowLabel = false,
                colors = fugaNavigationRailItemColors(),
            )
            Destination.entries.filter { it.inBottomBar }.forEach { destination ->
                val selected = currentRoute == destination.route
                NavigationRailItem(
                    selected = selected,
                    onClick = { onNavigate(destination) },
                    icon = { Icon(if (selected) destination.icon else destination.outlinedIcon, contentDescription = null) },
                    label = { CappedLabel(destination) },
                    alwaysShowLabel = true,
                    colors = fugaNavigationRailItemColors(),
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

/**
 * Colors of the bar items (steering section 6): the indicator pill is primarioSuave (decorative, 3.4), the selected icon is
 * primario (4.93:1 or more on the pill), and the label is always texto, selected or not (never violet).
 */
@Composable
internal fun fugaNavigationItemColors(): NavigationBarItemColors {
    val p = navigationPalette(MaterialTheme.fugaColors)
    return NavigationBarItemDefaults.colors(
        selectedIconColor = p.selectedIcon,
        selectedTextColor = p.selectedLabel,
        indicatorColor = p.indicator,
        unselectedIconColor = p.unselectedIcon,
        unselectedTextColor = p.unselectedLabel,
    )
}

/** Same colors for the side rail used on short windows. */
@Composable
internal fun fugaNavigationRailItemColors(): NavigationRailItemColors {
    val p = navigationPalette(MaterialTheme.fugaColors)
    return NavigationRailItemDefaults.colors(
        selectedIconColor = p.selectedIcon,
        selectedTextColor = p.selectedLabel,
        indicatorColor = p.indicator,
        unselectedIconColor = p.unselectedIcon,
        unselectedTextColor = p.unselectedLabel,
    )
}
