package com.fuga.app.core

import android.content.Context
import androidx.compose.foundation.layout.Box
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasScrollAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.fuga.app.R
import com.fuga.app.core.navigation.Destination
import com.fuga.app.core.theme.FugaTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

/** The six destinations stay reachable with the bottom bar and with the side rail below 480 dp height, in light and dark. */
@RunWith(AndroidJUnit4::class)
class DestinationsReachableTest {
    @get:Rule
    val rule = createComposeRule()

    private val context: Context = ApplicationProvider.getApplicationContext()
    private val visited = ArrayList<Destination>()

    /** [compact] is the layout mode for the qualifier of each test (640 dp high: bars; 360 dp high: side rail). */
    private fun show(dark: Boolean, compact: Boolean) {
        rule.setContent {
            FugaTheme(darkTheme = dark) {
                AppNavigationLayout(compactHeight = compact, currentRoute = Destination.Home.route, onNavigate = { visited += it }) {
                    Box {}
                }
            }
        }
        rule.waitForIdle()
    }

    private fun reachEveryDestination() {
        for (destination in Destination.entries) {
            if (destination == Destination.Settings) {
                // In the side rail the Settings item is first: scroll back to it before touching it.
                if (rule.onAllNodes(hasScrollAction()).fetchSemanticsNodes().isNotEmpty()) {
                    rule.onAllNodes(hasScrollAction())[0].performScrollToNode(hasContentDescription(context.getString(R.string.cd_open_settings)))
                }
                rule.onNodeWithContentDescription(context.getString(R.string.cd_open_settings)).performClick()
            } else {
                val label = context.getString(destination.navLabel)
                val node = hasText(label) and hasClickAction()
                if (rule.onAllNodes(hasScrollAction()).fetchSemanticsNodes().isNotEmpty()) {
                    rule.onAllNodes(hasScrollAction())[0].performScrollToNode(hasText(label))
                }
                rule.onNode(node).performClick()
            }
        }
        assertEquals(Destination.entries.toList(), visited)
    }

    @Test
    @Config(qualifiers = "w360dp-h640dp")
    fun bottomBarReachesEveryDestinationInLight() {
        show(dark = false, compact = false)
        reachEveryDestination()
    }

    @Test
    @Config(qualifiers = "w360dp-h640dp")
    fun bottomBarReachesEveryDestinationInDark() {
        show(dark = true, compact = false)
        reachEveryDestination()
    }

    @Test
    @Config(qualifiers = "w640dp-h360dp-land")
    fun sideRailBelow480dpReachesEveryDestination() {
        show(dark = false, compact = true)
        // The rail has the Settings item with a description and the five labelled items; no top bar.
        rule.onAllNodesWithContentDescription(context.getString(R.string.cd_open_settings)).assertCountEquals(1)
        reachEveryDestination()
    }
}
