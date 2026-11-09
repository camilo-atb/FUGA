package com.fuga.app.core.navigation

import androidx.annotation.StringRes
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Place
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.ui.graphics.vector.ImageVector
import com.fuga.app.R

/**
 * Main routes. Settings is reached from the top bar so the bottom bar keeps five items,
 * which stay usable at large font sizes.
 */
enum class Destination(
    val route: String,
    @param:StringRes val navLabel: Int,
    @param:StringRes val title: Int,
    @param:StringRes val body: Int,
    val icon: ImageVector,
    val inBottomBar: Boolean = true,
) {
    Home("home", R.string.nav_home, R.string.title_home, R.string.body_home, Icons.Filled.Home),
    Intentions("intentions", R.string.nav_intentions, R.string.title_intentions, R.string.body_intentions, Icons.Filled.Favorite),
    ObservedApps("observed_apps", R.string.nav_observed_apps, R.string.title_observed_apps, R.string.body_observed_apps, Icons.Filled.Search),
    Spaces("spaces", R.string.nav_spaces, R.string.title_spaces, R.string.body_spaces, Icons.Filled.Place),
    History("history", R.string.nav_history, R.string.title_history, R.string.body_history, Icons.Filled.DateRange),
    Settings("settings", R.string.nav_settings, R.string.title_settings, R.string.body_settings, Icons.Filled.Settings, inBottomBar = false),
}
