package com.fuga.app.core

import android.content.Context
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasScrollAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.unit.dp
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import app.fuga.domain.detection.DetectionStatus
import app.fuga.domain.home.HomeInputs
import app.fuga.domain.home.HomeStateReducer
import app.fuga.domain.home.PermissionsState
import com.fuga.app.R
import com.fuga.app.core.navigation.Destination
import com.fuga.app.core.theme.FugaTheme
import com.fuga.app.core.ui.ClaroHeightHome
import com.fuga.app.core.ui.PRIMARY_ACTION_TAG
import com.fuga.app.core.ui.claroHeight
import com.fuga.app.home.HOME_SCREEN_TAG
import com.fuga.app.home.HomeContent
import com.fuga.app.home.HomeIntentions
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

/** F8: the Claro height rule, and the landscape frame (backgrounds to the edges, items inside the safe area). */
@RunWith(AndroidJUnit4::class)
@Config(qualifiers = "w800dp-h360dp-land")
class CompactEdgeToEdgeTest {
    @get:Rule
    val rule = createComposeRule()

    private val context: Context = ApplicationProvider.getApplicationContext()
    private fun s(id: Int) = context.getString(id)

    // Simulated cutout on the left, status bar on top, gesture bar at the bottom, a small inset on the right.
    private val insets = WindowInsets(40.dp, 24.dp, 30.dp, 16.dp)
    private val intention = "Read a few pages of my book tonight"

    @Test
    fun claroHeightRule() {
        assertEquals(220.dp, claroHeight(800.dp, compactHeight = false))
        assertEquals(220.dp, claroHeight(360.dp, compactHeight = false))
        assertEquals(ClaroHeightHome, claroHeight(411.dp, compactHeight = false))
        assertEquals(108f, claroHeight(360.dp, compactHeight = true).value, 0.01f)
        assertEquals(96.dp, claroHeight(200.dp, compactHeight = true))
        assertEquals(140.dp, claroHeight(479.dp, compactHeight = true))
        for (h in 100..479) {
            val c = claroHeight(h.dp, compactHeight = true)
            assertTrue("$h -> $c", c.value in 96f..140f)
        }
    }

    private fun showHome(status: DetectionStatus = DetectionStatus.DETECTION_STOPPED) {
        val notices = HomeStateReducer.reduce(HomeInputs(PermissionsState(true, true, true, false), 1, 1, status, false))
        rule.setContent {
            FugaTheme(darkTheme = false) {
                AppNavigationLayout(
                    compactHeight = true,
                    currentRoute = Destination.Home.route,
                    onNavigate = {},
                    insets = insets,
                ) { padding ->
                    Box(Modifier.padding(padding).fillMaxSize()) {
                        HomeContent(
                            notices = notices, exitExplanation = null, startOutcome = null, openFailed = false,
                            onContinueSetup = {}, onNavigate = {}, onOpenSettings = {}, onStartDetection = {}, onStopDetection = {},
                            intentions = HomeIntentions(intention, null, emptyList()), reduceMotion = true,
                        )
                    }
                }
            }
        }
        rule.waitForIdle()
    }

    @Test
    fun theRailBackgroundSpansTheWholeHeightAndCutoutSideWhileItsItemsStayInsideTheSafeArea() {
        showHome()
        val root = rule.onRoot().getUnclippedBoundsInRoot()
        val rail = rule.onNodeWithTag(SIDE_RAIL_TAG).getUnclippedBoundsInRoot()
        assertEquals(0f, rail.top.value, 0.5f)
        assertEquals(0f, rail.left.value, 0.5f)
        assertEquals(root.bottom.value, rail.bottom.value, 0.5f)
        assertEquals(88f + 40f, (rail.right - rail.left).value, 0.5f)
        // The first item (Settings) starts below the top inset and to the right of the cutout side inset.
        val first = rule.onNodeWithContentDescription(s(R.string.cd_open_settings)).getUnclippedBoundsInRoot()
        assertTrue("first item top ${first.top}", first.top.value >= 24f - 0.5f)
        assertTrue("first item left ${first.left}", first.left.value >= 40f - 0.5f)
        // The last item is reachable by scrolling the rail (the bottom inset is padding inside the scrolled content).
        val last = rule.onNode(hasText(s(Destination.History.navLabel)) and hasClickAction())
        last.performScrollTo().assertIsDisplayed()
    }

    @Test
    fun homeContentStartsRightAfterTheRailAndTheClaroGoesBehindTheStatusBarAndToTheRightEdge() {
        showHome()
        val root = rule.onRoot().getUnclippedBoundsInRoot()
        val home = rule.onNodeWithTag(HOME_SCREEN_TAG).getUnclippedBoundsInRoot()
        assertEquals(128f, home.left.value, 0.5f)
        assertEquals(0f, home.top.value, 0.5f)
        assertEquals(root.right.value, home.right.value, 0.5f)
        // The Claro is 108 dp (30 % of 360) plus the 24 dp behind the status bar; the Intention starts below it.
        val title = rule.onNodeWithText(intention).getUnclippedBoundsInRoot()
        assertTrue("intention top ${title.top}", title.top.value >= 108f + 24f)
        // Text stays out of the right inset and starts near the left of the content area (20 dp margin).
        assertTrue(title.right.value <= root.right.value - 30f + 0.5f)
        assertEquals(128f + 20f, title.left.value, 1f)
        val chip = rule.onNodeWithText(s(R.string.home_detection_stopped)).getUnclippedBoundsInRoot()
        assertTrue(chip.top >= title.bottom)
    }

    @Test
    fun theIntentionTheChipAndTheActionAreReachableInTheShortWindow() {
        showHome()
        rule.onNodeWithText(intention).assertIsDisplayed()
        rule.onNodeWithText(s(R.string.home_detection_stopped)).assertIsDisplayed()
        rule.onNode(hasScrollAction() and androidx.compose.ui.test.hasTestTag(HOME_SCREEN_TAG))
            .performScrollToNode(hasText(s(R.string.home_detection_start_action)) and hasClickAction())
        rule.onNodeWithTag(PRIMARY_ACTION_TAG).assertIsDisplayed()
        val root = rule.onRoot().getUnclippedBoundsInRoot()
        assertTrue(rule.onNodeWithTag(PRIMARY_ACTION_TAG).getUnclippedBoundsInRoot().bottom.value <= root.bottom.value - 16f + 0.5f)
    }

    @Test
    fun otherScreensKeepTheirContentInsideTheSafeArea() {
        rule.setContent {
            FugaTheme(darkTheme = false) {
                AppNavigationLayout(
                    compactHeight = true, currentRoute = Destination.Intentions.route, onNavigate = {}, insets = insets,
                ) { padding ->
                    Box(Modifier.padding(padding).fillMaxSize().testTag("body"))
                }
            }
        }
        rule.waitForIdle()
        val root = rule.onRoot().getUnclippedBoundsInRoot()
        val body = rule.onNodeWithTag("body").getUnclippedBoundsInRoot()
        assertEquals(128f, body.left.value, 0.5f)
        assertEquals(24f, body.top.value, 0.5f)
        assertEquals(root.right.value - 30f, body.right.value, 0.5f)
        assertEquals(root.bottom.value - 16f, body.bottom.value, 0.5f)
    }

    @Test
    fun atTwoHundredPercentFontEveryHomeActionIsStillReachableInLandscape() {
        RuntimeEnvironment.setFontScale(2.0f)
        try {
            showHome()
            rule.onNode(hasScrollAction() and androidx.compose.ui.test.hasTestTag(HOME_SCREEN_TAG))
                .performScrollToNode(hasText(s(R.string.home_detection_start_action)) and hasClickAction())
            rule.onNodeWithTag(PRIMARY_ACTION_TAG).assertIsDisplayed()
            // Every destination is still reachable from the rail.
            Destination.entries.filter { it.inBottomBar }.forEach { d ->
                rule.onNode(hasText(s(d.navLabel)) and hasClickAction()).performScrollTo().assertIsDisplayed()
            }
            rule.onNode(hasContentDescription(s(R.string.cd_open_settings)) and hasClickAction()).performScrollTo().assertIsDisplayed()
        } finally {
            RuntimeEnvironment.setFontScale(1.0f)
        }
    }
}
