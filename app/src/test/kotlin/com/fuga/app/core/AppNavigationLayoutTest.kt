package com.fuga.app.core

import android.content.Context
import androidx.compose.foundation.layout.padding
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasScrollAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.unit.Dp
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.fuga.app.R
import com.fuga.app.core.navigation.Destination
import com.fuga.app.core.theme.FugaTheme
import com.fuga.app.intentions.FakeIntentionRepository
import com.fuga.app.observedapps.FakeAppCatalog
import com.fuga.app.observedapps.FakeObservedAppRepository
import com.fuga.app.observedapps.ObservedAppsController
import com.fuga.app.observedapps.ObservedAppsScreen
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

/**
 * V-1: the app frame stays usable on a short window (landscape phone) at 200 % font. Robolectric (JVM, no device).
 * The 411 dp height is the reference device in landscape. The device check is in `increment-e-device.md`.
 */
@RunWith(AndroidJUnit4::class)
class AppNavigationLayoutTest {
    @get:Rule
    val rule = createComposeRule()

    private val context: Context = ApplicationProvider.getApplicationContext()
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    @Before
    fun bigFont() = RuntimeEnvironment.setFontScale(2.0f)

    @After
    fun tearDown() = scope.cancel()

    private fun s(id: Int, vararg args: Any) = context.getString(id, *args)

    private fun show(): ObservedAppsController {
        val intentions = FakeIntentionRepository(listOf("Read"))
        val controller = ObservedAppsController(FakeAppCatalog(), FakeObservedAppRepository(intentions), intentions, scope)
        rule.setContent {
            FugaTheme(darkTheme = false) {
                val compact = LocalConfiguration.current.screenHeightDp < COMPACT_HEIGHT_DP
                AppNavigationLayout(compactHeight = compact, currentRoute = Destination.ObservedApps.route, onNavigate = {}) { padding ->
                    androidx.compose.foundation.layout.Box(androidx.compose.ui.Modifier.padding(padding)) {
                        ObservedAppsScreen(controller)
                    }
                }
            }
        }
        rule.waitForIdle()
        return controller
    }

    private fun tallestScrollableHeight(): Dp =
        rule.onAllNodes(hasScrollAction()).fetchSemanticsNodes().size.let {
            (0 until it).maxOf { i -> rule.onAllNodes(hasScrollAction())[i].getUnclippedBoundsInRoot().let { b -> b.bottom - b.top } }
        }

    private fun rootHeight(): Dp = rule.onRoot().getUnclippedBoundsInRoot().let { it.bottom - it.top }

    @Test
    @Config(qualifiers = "w891dp-h411dp-land")
    fun shortWindowGivesTheContentTheWholeHeightAndKeepsEveryDestinationReachable() {
        show()
        // No top bar and no bottom bar: the scrollable content uses (nearly) the whole window height.
        assertTrue("content ${tallestScrollableHeight()} of ${rootHeight()}", tallestScrollableHeight().value >= rootHeight().value * 0.95f)
        // Every destination and Settings are reachable from the side rail (the rail scrolls by itself).
        Destination.entries.filter { it.inBottomBar }.forEach { d ->
            val node = rule.onNode(hasText(s(d.navLabel)) and hasClickAction())
            node.performScrollTo()
            node.assertIsDisplayed()
        }
        rule.onNodeWithContentDescription(s(R.string.cd_open_settings)).performScrollTo().assertIsDisplayed()
    }

    @Test
    @Config(qualifiers = "w891dp-h411dp-land")
    fun theThresholdActionAndTheErrorAreReachableInTheShortWindow() {
        show()
        val cd = s(R.string.apps_select_cd, "Alpha app")
        rule.onNode(hasScrollAction() and androidx.compose.ui.test.hasAnyDescendant(androidx.compose.ui.test.hasContentDescription(cd))).performScrollToNode(androidx.compose.ui.test.hasContentDescription(cd))
        rule.onNodeWithContentDescription(cd).performClick()
        rule.waitForIdle()
        val save = s(R.string.apps_threshold_save_cd, "Alpha app")
        rule.onNode(hasScrollAction() and androidx.compose.ui.test.hasAnyDescendant(androidx.compose.ui.test.hasContentDescription(cd))).performScrollToNode(androidx.compose.ui.test.hasContentDescription(save))
        rule.onNodeWithContentDescription(save).assertIsDisplayed().performClick()
    }

    @Test
    @Config(qualifiers = "w411dp-h891dp-port")
    fun aTallWindowKeepsTheTopBarAndTheBottomBar() {
        show()
        // The bars take height, so the content area is clearly smaller than the window.
        assertTrue(tallestScrollableHeight().value < rootHeight().value * 0.95f)
        rule.onNode(hasText(s(Destination.Home.navLabel)) and hasClickAction()).assertIsDisplayed()
        rule.onNodeWithContentDescription(s(R.string.cd_open_settings)).assertIsDisplayed()
        assertEquals(1, rule.onAllNodes(hasText(s(R.string.app_name))).fetchSemanticsNodes().size)
    }
}

