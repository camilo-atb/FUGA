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
