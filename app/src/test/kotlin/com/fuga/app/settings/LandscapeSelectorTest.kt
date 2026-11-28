package com.fuga.app.settings

import android.content.Context
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertHeightIsAtLeast
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotSelected
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.assertWidthIsAtLeast
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isSelectable
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.dp
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import app.fuga.domain.model.LanguageSetting
import app.fuga.domain.model.ThemeMode
import com.fuga.app.R
import com.fuga.app.core.theme.FugaTheme
import com.fuga.app.core.theme.Landscape
import com.fuga.app.core.theme.LandscapeHolder
import com.fuga.app.core.theme.PaletteTokens
import com.fuga.app.core.theme.ThemeModeHolder
import com.fuga.app.core.theme.fugaColors
import com.fuga.app.core.theme.resolveDarkTheme
import com.fuga.app.data.settings.SettingsStore
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

/**
 * Task 19.13 (D28, steering 8.8): the Landscape selector in Settings, wired like the app (holders that persist to the real
 * DataStore). The Theme_Mode control stays separate.
 */
@RunWith(AndroidJUnit4::class)
@Config(qualifiers = "w360dp-h2400dp")
class LandscapeSelectorTest {
    @get:Rule
    val rule = createComposeRule()

    private val context: Context = ApplicationProvider.getApplicationContext()
    private val settings = SettingsStore(context)
    private val scope = CoroutineScope(Dispatchers.Unconfined)
    private lateinit var themeHolder: ThemeModeHolder
    private lateinit var landscapeHolder: LandscapeHolder
    private var fondo: Color = Color.Unspecified

    @Before
    fun clean() = runBlocking { settings.clearAll() }

    private fun show(mode: ThemeMode = ThemeMode.LIGHT, stored: Landscape = Landscape.BOSQUE) {
        themeHolder = ThemeModeHolder(mode) { scope.launch { settings.setThemeMode(it) } }
        landscapeHolder = LandscapeHolder(stored) { scope.launch { settings.setLandscape(it) } }
        rule.setContent {
            val themeMode by themeHolder.mode.collectAsState()
            val landscape by landscapeHolder.landscape.collectAsState()
            val dark = resolveDarkTheme(themeMode, systemDark = false)
            FugaTheme(darkTheme = dark, landscape = landscape) {
                fondo = MaterialTheme.fugaColors.fondo
                Column(Modifier.verticalScroll(rememberScrollState())) {
                    AppearanceSettings(
                        themeMode = themeMode,
                        onThemeMode = themeHolder::set,
                        languageSetting = LanguageSetting.SYSTEM,
                        onLanguageSetting = {},
                        landscape = landscape,
                        dark = dark,
                        onLandscape = landscapeHolder::set,
                    )
                }
            }
        }
        rule.waitForIdle()
    }

    private fun swatch(name: String) = rule.onNode(hasText(name) and isSelectable())

    private fun awaitStored(expected: Landscape) {
        val end = System.currentTimeMillis() + 5_000
        while (System.currentTimeMillis() < end) {
            if (runBlocking { settings.landscape.first() } == expected) return
            Thread.sleep(20)
        }
        throw AssertionError("The store never reached $expected")
    }

    @Test
    fun twoOptionsOf48dpWithRadioRoleInASelectableGroup() {
        show()
        for (name in listOf("Bosque", "Mar")) {
            swatch(name).assertExists().assertWidthIsAtLeast(48.dp).assertHeightIsAtLeast(48.dp)
                .assert(SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.RadioButton))
        }
        // Only the shipped Landscapes are offered.
        assertEquals(listOf(Landscape.BOSQUE, Landscape.MAR), Landscape.entries)
        rule.onNodeWithText("Páramo").assertDoesNotExist()
        rule.onNodeWithText("Atardecer").assertDoesNotExist()
        rule.onNode(SemanticsMatcher.keyIsDefined(SemanticsProperties.SelectableGroup) and hasDescendantSwatches()).assertExists()
    }

    private fun hasDescendantSwatches() = androidx.compose.ui.test.hasAnyDescendant(hasText("Mar") and isSelectable()) and
        androidx.compose.ui.test.hasAnyDescendant(hasText("Bosque") and isSelectable())

    @Test
    fun theStoredLandscapeIsTheSelectedOne() {
        show(stored = Landscape.MAR)
        swatch("Mar").assertIsSelected()
        swatch("Bosque").assertIsNotSelected()
    }

    @Test
    fun selectingMarStoresItAndRecolorsTheWholeAppLive() {
        show(ThemeMode.DARK)
        assertEquals(androidx.compose.ui.graphics.Color(PaletteTokens.bosqueDark.fondo), fondo)
        swatch("Mar").performClick()
        rule.waitForIdle()
        swatch("Mar").assertIsSelected()
        swatch("Bosque").assertIsNotSelected()
        assertEquals(Color(PaletteTokens.marDark.fondo), fondo)
        awaitStored(Landscape.MAR)
        swatch("Bosque").performClick()
        rule.waitForIdle()
        assertEquals(Color(PaletteTokens.bosqueDark.fondo), fondo)
        awaitStored(Landscape.BOSQUE)
    }

    @Test
    fun theThemeControlIsSeparateAndUnaffected() {
        show(ThemeMode.LIGHT)
        swatch("Mar").performClick()
        rule.waitForIdle()
        assertEquals(ThemeMode.LIGHT, themeHolder.mode.value)
        assertEquals(Color(PaletteTokens.marLight.fondo), fondo)
        // The Theme_Mode options are still System, Light and Dark, and changing the mode keeps the Landscape.
        for (id in listOf(R.string.theme_system, R.string.theme_light, R.string.theme_dark)) {
            rule.onNode(hasText(context.getString(id)) and isSelectable()).assertExists()
        }
        rule.onNode(hasText(context.getString(R.string.theme_dark)) and isSelectable()).performClick()
        rule.waitForIdle()
        assertEquals(ThemeMode.DARK, themeHolder.mode.value)
        assertEquals(Landscape.MAR, landscapeHolder.landscape.value)
        assertEquals(Color(PaletteTokens.marDark.fondo), fondo)
    }

    @Test
    fun eachSwatchIsDrawnFromItsOwnTokensInTheCurrentMode() {
        for (landscape in Landscape.entries) for (dark in listOf(false, true)) {
            val t = PaletteTokens.of(landscape, dark)
            val s = landscapeSwatch(landscape, dark)
            assertEquals(Color(t.fondo), s.fill)
            assertEquals(Color(t.primario), s.dot)
            assertEquals(Color(t.contornoCampo), s.edge)
            // The dot must be visible on its own fill (graphic threshold).
            assertTrue("$landscape dark=$dark", contrast(t.primario, t.fondo) >= 3.0)
        }
        assertTrue(landscapeSwatch(Landscape.BOSQUE, true).fill != landscapeSwatch(Landscape.MAR, true).fill)
    }

    private fun contrast(a: Long, b: Long): Double {
        fun lum(c: Long): Double {
            fun ch(v: Int): Double = (v / 255.0).let { if (it <= 0.03928) it / 12.92 else Math.pow((it + 0.055) / 1.055, 2.4) }
            return 0.2126 * ch(((c shr 16) and 0xFF).toInt()) + 0.7152 * ch(((c shr 8) and 0xFF).toInt()) + 0.0722 * ch((c and 0xFF).toInt())
        }
        return (maxOf(lum(a), lum(b)) + 0.05) / (minOf(lum(a), lum(b)) + 0.05)
    }

    @Test
    @Config(qualifiers = "es-w360dp-h2400dp")
    fun spanishTexts() {
        show()
        assertEquals("Paisaje", context.getString(R.string.settings_landscape_heading))
        rule.onNodeWithText("Paisaje").assertIsDisplayed()
        rule.onNodeWithText("Tema").assertIsDisplayed()
        swatch("Bosque").assertExists()
        swatch("Mar").assertExists()
    }

    @Test
    fun englishHeadingAndNamesAreSentenceCase() {
        assertEquals("Landscape", context.getString(R.string.settings_landscape_heading))
        assertEquals("Bosque", context.getString(R.string.landscape_bosque))
        assertEquals("Mar", context.getString(R.string.landscape_mar))
    }

    @Test
    fun atTwoHundredPercentFontBothSwatchesStayReachable() {
        RuntimeEnvironment.setFontScale(2.0f)
        try {
            show()
            swatch("Bosque").assertIsDisplayed().assertHeightIsAtLeast(48.dp)
            swatch("Mar").assertIsDisplayed().assertHeightIsAtLeast(48.dp).performClick()
            rule.waitForIdle()
            swatch("Mar").assertIsSelected()
        } finally {
            RuntimeEnvironment.setFontScale(1.0f)
        }
    }
}
