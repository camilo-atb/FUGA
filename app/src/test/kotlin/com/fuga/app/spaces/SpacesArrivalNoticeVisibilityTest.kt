package com.fuga.app.spaces

import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasScrollAction
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeDown
import androidx.compose.ui.test.onFirst
import androidx.test.ext.junit.runners.AndroidJUnit4
import app.fuga.domain.nfc.NfcTokenCodec
import com.fuga.app.core.theme.FugaTheme
import com.fuga.app.intentions.FakeIntentionRepository
import com.fuga.app.platform.nfc.ExistingTag
import com.fuga.app.platform.nfc.NfcAvailability
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

/**
 * Arrival message investigation: is the "arrival noted" card on screen, with its polite live region, right after the state is
 * set? Also on a short phone-sized viewport with many Spaces (content taller than the viewport) and with the list at
 * the top. The compose clock is not the notice timer, so a long notice time keeps the card for the whole test.
 */
@OptIn(ExperimentalTestApi::class)
@RunWith(AndroidJUnit4::class)
@Config(qualifiers = "w360dp-h640dp")
class SpacesArrivalNoticeVisibilityTest {
    @get:Rule
    val rule = createComposeRule()

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private val intentions = FakeIntentionRepository(listOf("Read"))
    private val spaces = FakeSpaceRepository(intentions)
    private val nfc = FakeNfcSpaceManager(NfcAvailability.Available)
    private val tagIo = FakeTagIo()
    private val codec = NfcTokenCodec()
    private val value = ByteArray(16) { (it + 3).toByte() }
    private val text = "Arrival noted: Desk. Only that you were near is recorded."

    @After
    fun tearDown() = scope.cancel()

    private fun show(extraSpaces: Int) {
        runBlocking {
            spaces.register("Desk", codec.hash(value), null)
            repeat(extraSpaces) { spaces.register("Extra $it", codec.hash(ByteArray(16) { b -> (b + 50 + it).toByte() }), null) }
        }
        val controller = newSpacesController(spaces, intentions, nfc, scope, tagIo, arrivalNoticeMs = 60_000)
        rule.setContent { FugaTheme(darkTheme = false) { SpacesScreen(controller) } }
        rule.waitForIdle()
        tagIo.existing = ExistingTag.Fuga(value.copyOf())
        rule.runOnUiThread { nfc.deliver() }
        rule.waitForIdle()
    }

    @Test
    fun theCardIsInTheTreeWithAPoliteLiveRegionRightAfterTheStateIsSet() {
        show(extraSpaces = 0)
        rule.onNodeWithText(text)
            .assert(SemanticsMatcher.expectValue(SemanticsProperties.LiveRegion, LiveRegionMode.Polite))
    }

    @Test
    fun withTheListAtTheTopAndContentTallerThanTheViewportTheCardIsDisplayed() {
        show(extraSpaces = 6)
        rule.onAllNodes(hasScrollAction()).onFirst().performTouchInput { swipeDown() } // already at the top: stays there
        rule.waitForIdle()
        rule.onNodeWithText(text).assertIsDisplayed()
    }
}
