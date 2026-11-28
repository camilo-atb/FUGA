package com.fuga.app.core

import android.content.Context
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.assertHeightIsAtLeast
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertWidthIsAtLeast
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.unit.dp
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import app.fuga.domain.detection.DetectionStatus
import app.fuga.domain.home.HomeInputs
import app.fuga.domain.home.HomeStateReducer
import app.fuga.domain.home.PermissionsState
import com.fuga.app.R
import com.fuga.app.core.navigation.Destination
import com.fuga.app.core.theme.FugaColors
import com.fuga.app.core.theme.FugaTheme
import com.fuga.app.core.theme.PaletteTokens
import com.fuga.app.core.ui.skyColorAt
import com.fuga.app.home.HOME_SCREEN_TAG
import com.fuga.app.home.HomeContent
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

/** F7: on Home the top bar is transparent and the Claro starts at the top of the window; other screens start below an opaque bar. */
@RunWith(AndroidJUnit4::class)
@Config(qualifiers = "w360dp-h800dp")
class HomeTopBarTest {
    @get:Rule
    val rule = createComposeRule()

    private val context: Context = ApplicationProvider.getApplicationContext()

    private fun showHome(behind: Boolean = true) {
        val notices = HomeStateReducer.reduce(HomeInputs(PermissionsState(true, true, true, false), 1, 1, DetectionStatus.ACTIVE, false))
        rule.setContent {
            FugaTheme(darkTheme = false) {
                AppNavigationLayout(
                    compactHeight = false,
                    currentRoute = Destination.Home.route,
                    onNavigate = {},
                    contentBehindTopBar = behind,
                ) { padding ->
                    Box(Modifier.padding(padding).fillMaxSize()) {
                        HomeContent(
                            notices = notices, exitExplanation = null, startOutcome = null, openFailed = false,
                            onContinueSetup = {}, onNavigate = {}, onOpenSettings = {}, onStartDetection = {}, onStopDetection = {},
                            reduceMotion = true,
                        )
                    }
                }
            }
        }
        rule.waitForIdle()
    }

    @Test
    fun theHomeBarIsTransparentAndEveryOtherCaseIsFondo() {
        for (tokens in listOf(PaletteTokens.bosqueLight, PaletteTokens.bosqueDark)) {
            val colors = FugaColors.from(tokens)
            assertEquals(Color.Transparent, topBarContainerColor(colors, home = true))
            assertEquals(colors.fondo, topBarContainerColor(colors, home = false))
            // Once Home scrolls the bar is opaque, so it never sits over text.
            assertEquals(colors.fondo, topBarContainerColor(colors, home = true, scrolled = true))
        }
    }

    @Test
    fun onHomeTheClaroStartsAtTheTopOfTheWindowAndTheBarKeepsItsControls() {
        showHome()
        assertEquals(0f, rule.onNodeWithTag(HOME_SCREEN_TAG).getUnclippedBoundsInRoot().top.value, 0.5f)
        rule.onNodeWithTag(TOP_BAR_TAG).assertIsDisplayed()
        rule.onNodeWithText(context.getString(R.string.app_name)).assertIsDisplayed()
        rule.onNode(hasContentDescription(context.getString(R.string.cd_open_settings)) and hasClickAction())
            .assertIsDisplayed().assertHeightIsAtLeast(48.dp).assertWidthIsAtLeast(48.dp)
    }

    @Test
    fun onHomeTheContentBelowTheClaroIsNotUnderTheBar() {
        showHome()
        val bar = rule.onNodeWithTag(TOP_BAR_TAG).getUnclippedBoundsInRoot()
        val chip = rule.onNodeWithText(context.getString(R.string.home_detection_active)).getUnclippedBoundsInRoot()
        assertTrue("chip ${chip.top} below the bar ${bar.bottom}", chip.top >= bar.bottom)
        // The Claro grew by the bar height: it is the 220 dp Claro plus the part behind the bar.
        assertTrue(chip.top >= 220.dp + bar.bottom - bar.top)
    }

    @Test
    fun withoutTheOverlayContentStartsBelowTheBar() {
        rule.setContent {
            FugaTheme(darkTheme = false) {
                AppNavigationLayout(compactHeight = false, currentRoute = Destination.Intentions.route, onNavigate = {}) { padding ->
                    Box(Modifier.padding(padding).fillMaxSize().testTag("body"))
                }
            }
        }
        rule.waitForIdle()
        val bar = rule.onNodeWithTag(TOP_BAR_TAG).getUnclippedBoundsInRoot()
        val body = rule.onNodeWithTag("body").getUnclippedBoundsInRoot()
        assertTrue(bar.bottom > 48.dp)
        assertEquals(bar.bottom.value, body.top.value, 0.5f)
    }

    // ---- contrast of the wordmark (texto) and the Settings icon over the top of the sky ----

    private fun ratio(a: Color, b: Color): Double {
        val l1 = a.luminance().toDouble()
        val l2 = b.luminance().toDouble()
        return (maxOf(l1, l2) + 0.05) / (minOf(l1, l2) + 0.05)
    }

    @Test
    fun theWordmarkAndTheSettingsIconKeepTheirContrastOverTheSkyTopInBosqueLightAndDark() {
        for ((name, tokens) in listOf("light" to PaletteTokens.bosqueLight, "dark" to PaletteTokens.bosqueDark)) {
            val colors = FugaColors.from(tokens)
            val sky = skyColorAt(colors, 0f)
            assertEquals(colors.fondo, sky)
            assertTrue("$name wordmark ${ratio(colors.texto, sky)}", ratio(colors.texto, sky) >= 4.5)
            assertTrue("$name settings icon ${ratio(colors.texto, sky)}", ratio(colors.texto, sky) >= 3.0)
        }
    }
}
