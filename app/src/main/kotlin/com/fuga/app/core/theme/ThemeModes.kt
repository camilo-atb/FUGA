package com.fuga.app.core.theme

import app.fuga.domain.model.ThemeMode
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

/** Theme_Mode to dark/light (17.7). SYSTEM follows the device, including live changes. */
fun resolveDarkTheme(mode: ThemeMode, systemDark: Boolean): Boolean = when (mode) {
    ThemeMode.SYSTEM -> systemDark
    ThemeMode.LIGHT -> false
    ThemeMode.DARK -> true
}

/**
 * Holds the Theme_Mode (default SYSTEM). [onChange] persists a new value (DataStore, Increment C); the
 * value read at start-up is passed as [initial].
 */
class ThemeModeHolder(initial: ThemeMode = ThemeMode.SYSTEM, private val onChange: (ThemeMode) -> Unit = {}) {
    private val state = MutableStateFlow(initial)
    val mode: StateFlow<ThemeMode> = state

    fun set(mode: ThemeMode) {
        state.value = mode
        onChange(mode)
    }
}

/** Holds the Landscape (D28, default BOSQUE), same pattern as [ThemeModeHolder]; the two are independent. */
class LandscapeHolder(initial: Landscape = PaletteTokens.defaultLandscape, private val onChange: (Landscape) -> Unit = {}) {
    private val state = MutableStateFlow(initial)
    val landscape: StateFlow<Landscape> = state

    fun set(landscape: Landscape) {
        state.value = landscape
        onChange(landscape)
    }
}
