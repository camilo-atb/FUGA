package com.fuga.app.core.theme

import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.test.ext.junit.runners.AndroidJUnit4
import app.fuga.domain.model.ThemeMode
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/** FugaTheme provides the Bosque roles and the mapped Material 3 scheme in system, light and dark (task 19.2). */
@RunWith(AndroidJUnit4::class)
class FugaThemeTest {
    @get:Rule
    val rule = createComposeRule()

    private val dark = mutableStateOf(false)
    private var scheme: ColorScheme? = null
    private var colors: FugaColors? = null
    private var viaAccessor: FugaColors? = null

    private fun show(mode: ThemeMode, systemDark: Boolean) {
        dark.value = resolveDarkTheme(mode, systemDark)
        rule.setContent {
            FugaTheme(darkTheme = dark.value) {
                scheme = MaterialTheme.colorScheme
                colors = FugaTheme.colors
                viaAccessor = MaterialTheme.fugaColors
            }
        }
        rule.waitForIdle()
    }

    private fun assertBosque(t: RoleTokens) {
        val c = colors!!
        assertEquals(Color(t.fondo), c.fondo)
        assertEquals(Color(t.superficie), c.superficie)
        assertEquals(Color(t.superficieElevada), c.superficieElevada)
        assertEquals(Color(t.contorno), c.contorno)
        assertEquals(Color(t.contornoCampo), c.contornoCampo)
        assertEquals(Color(t.texto), c.texto)
        assertEquals(Color(t.textoSuave), c.textoSuave)
        assertEquals(Color(t.primario), c.primario)
        assertEquals(Color(t.intencion), c.intencion)
        assertEquals(Color(t.error), c.error)
        assertEquals(c.primario, viaAccessor!!.primario)

        val s = scheme!!
        assertEquals(c.fondo, s.background)
        assertEquals(c.fondo, s.surface)
        assertEquals(c.superficie, s.surfaceContainer)
        assertEquals(c.superficie, s.surfaceVariant)
        assertEquals(c.superficieElevada, s.surfaceContainerHigh)
        assertEquals(c.texto, s.onSurface)
        assertEquals(c.texto, s.onBackground)
        assertEquals(c.textoSuave, s.onSurfaceVariant)
        assertEquals(c.primario, s.primary)
        assertEquals(c.sobrePrimario, s.onPrimary)
        assertEquals(c.primarioSuave, s.primaryContainer)
        assertEquals(c.primarioSuave, s.secondaryContainer)
        assertEquals(c.sobrePrimarioSuave, s.onPrimaryContainer)
        assertEquals(c.sobrePrimarioSuave, s.onSecondaryContainer)
        assertEquals(c.intencion, s.tertiary)
        assertEquals(c.intencionContenedor, s.tertiaryContainer)
        assertEquals(c.sobreIntencionContenedor, s.onTertiaryContainer)
        assertEquals(c.contornoCampo, s.outline)
        assertEquals(c.contorno, s.outlineVariant)
        assertEquals(c.error, s.error)
    }

    @Test
    fun lightModeProvidesBosqueLight() {
        show(ThemeMode.LIGHT, systemDark = true)
        assertBosque(PaletteTokens.bosqueLight)
    }

    @Test
    fun darkModeProvidesBosqueDark() {
        show(ThemeMode.DARK, systemDark = false)
        assertBosque(PaletteTokens.bosqueDark)
    }

    @Test
    fun changingTheLandscapeRecolorsLiveInBothModes() {
        val landscape = mutableStateOf(Landscape.BOSQUE)
        dark.value = true
        rule.setContent {
            FugaTheme(darkTheme = dark.value, landscape = landscape.value) {
                scheme = MaterialTheme.colorScheme
                colors = FugaTheme.colors
                viaAccessor = MaterialTheme.fugaColors
            }
        }
        rule.waitForIdle()
        assertBosque(PaletteTokens.bosqueDark)
        landscape.value = Landscape.MAR
        rule.waitForIdle()
        assertBosque(PaletteTokens.marDark)
        assertEquals(Color(PaletteTokens.marDark.primario), scheme!!.primary)
        dark.value = false
        rule.waitForIdle()
        assertBosque(PaletteTokens.marLight)
        landscape.value = Landscape.BOSQUE
        rule.waitForIdle()
        assertBosque(PaletteTokens.bosqueLight)
    }

    @Test
    fun systemModeFollowsTheSystemFlag() {
        show(ThemeMode.SYSTEM, systemDark = true)
        assertBosque(PaletteTokens.bosqueDark)
        dark.value = resolveDarkTheme(ThemeMode.SYSTEM, systemDark = false)
        rule.waitForIdle()
        assertBosque(PaletteTokens.bosqueLight)
    }
}
