package com.fuga.app.spaces

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.getBoundsInRoot
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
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
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

/** F10: the Arrival card is an overlay at the bottom. It does not move the content, stays in the window, is inert. */
@OptIn(ExperimentalTestApi::class)
@RunWith(AndroidJUnit4::class)
@Config(qualifiers = "w360dp-h640dp")
class SpacesArrivalOverlayTest {
    @get:Rule
    val rule = createComposeRule()

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private val intentions = FakeIntentionRepository(listOf("Read the green book"))
    private val spaces = FakeSpaceRepository(intentions)
    private val nfc = FakeNfcSpaceManager(NfcAvailability.Available)
    private val tagIo = FakeTagIo()
    private val codec = NfcTokenCodec()
    private val value = ByteArray(16) { (it + 3).toByte() }
    private val sentence = "Arrival noted: Desk. Only that you were near is recorded."

    @After
    fun tearDown() = scope.cancel()

    private fun show(fontScale: Float) {
        runBlocking { spaces.register("Desk", codec.hash(value), 1) }
        val controller = newSpacesController(spaces, intentions, nfc, scope, tagIo, arrivalNoticeMs = 60_000)
        rule.setContent {
            val base = LocalDensity.current
            CompositionLocalProvider(LocalDensity provides Density(base.density, fontScale)) {
                FugaTheme(darkTheme = false) { SpacesScreen(controller) }
            }
        }
        rule.waitForIdle()
    }

    private fun deliver() {
        tagIo.existing = ExistingTag.Fuga(value.copyOf())
        rule.runOnUiThread { nfc.deliver() }
        rule.waitForIdle()
    }

    @Test
    fun theListDoesNotMoveWhenTheCardAppears() {
        show(1.0f)
        val before = rule.onNodeWithText("Register a Space").getBoundsInRoot()
        val rowBefore = rule.onNodeWithTag(SPACE_CARD_TAG_PREFIX + spaces.items.first().id).getBoundsInRoot()
        deliver()
        rule.onNodeWithTag(ARRIVAL_NOTICE_TAG).assertExists()
        val after = rule.onNodeWithText("Register a Space").getBoundsInRoot()
        val rowAfter = rule.onNodeWithTag(SPACE_CARD_TAG_PREFIX + spaces.items.first().id).getBoundsInRoot()
        assertEquals(before.top.value, after.top.value, 0.01f)
        assertEquals(rowBefore.top.value, rowAfter.top.value, 0.01f)
    }

    private fun assertCardInsideWindow() {
        val root = rule.onRoot().getBoundsInRoot()
        val card = rule.onNodeWithTag(ARRIVAL_NOTICE_TAG).getBoundsInRoot()
        assertTrue("left", card.left >= root.left)
        assertTrue("right", card.right <= root.right)
        assertTrue("top", card.top >= root.top)
        assertTrue("bottom above the root bottom", card.bottom < root.bottom)
        assertTrue("max width 560 dp", card.right - card.left <= 560.dp)
    }

    @Test
    fun theCardIsInsideTheWindowAtFontScale1() {
        show(1.0f)
        deliver()
        assertCardInsideWindow()
    }

    @Test
    fun theCardIsInsideTheWindowAtFontScale2() {
        show(2.0f)
        deliver()
        assertCardInsideWindow()
    }

    @Test
    fun oneNodeHasTheSentenceInAPoliteLiveRegionTheCardHasNoClickAndNoIntention() {
        show(1.0f)
        deliver()
        val polite = SemanticsMatcher.expectValue(SemanticsProperties.LiveRegion, LiveRegionMode.Polite)
        val live = rule.onAllNodes(polite, useUnmergedTree = true).fetchSemanticsNodes()
        assertEquals(1, live.size)
        assertEquals(listOf(sentence), live.single().config[SemanticsProperties.Text].map { it.text })
        val card = rule.onNodeWithTag(ARRIVAL_NOTICE_TAG, useUnmergedTree = true).fetchSemanticsNode()
        assertFalse(card.config.contains(SemanticsActions.OnClick))
        assertFalse(card.config.contains(SemanticsProperties.Focused))
        rule.onAllNodes(hasText("green book", substring = true) and hasAnyAncestor(hasTestTag(ARRIVAL_NOTICE_TAG)), useUnmergedTree = true)
            .assertCountEquals(0)
    }
}
