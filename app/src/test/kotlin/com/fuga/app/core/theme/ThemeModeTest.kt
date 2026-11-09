package com.fuga.app.core.theme

import app.fuga.domain.model.ThemeMode
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class ThemeModeTest {
    @Test
    fun systemFollowsDevice() {
        assertTrue(resolveDarkTheme(ThemeMode.SYSTEM, systemDark = true))
        assertFalse(resolveDarkTheme(ThemeMode.SYSTEM, systemDark = false))
    }

    @Test
    fun explicitModesIgnoreDevice() {
        assertFalse(resolveDarkTheme(ThemeMode.LIGHT, systemDark = true))
        assertTrue(resolveDarkTheme(ThemeMode.DARK, systemDark = false))
    }

    @Test
    fun holderDefaultsToSystemAndUpdates() {
        val holder = ThemeModeHolder()
        assertEquals(ThemeMode.SYSTEM, holder.mode.value)
        holder.set(ThemeMode.DARK)
        assertEquals(ThemeMode.DARK, holder.mode.value)
    }
}
