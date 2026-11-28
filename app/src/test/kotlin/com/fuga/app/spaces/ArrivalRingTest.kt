package com.fuga.app.spaces

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.setValue
import androidx.compose.material3.Text
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.VectorPath
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.test.ext.junit.runners.AndroidJUnit4
import app.fuga.domain.nfc.NfcTokenCodec
import com.fuga.app.core.theme.FugaTheme
import com.fuga.app.core.ui.FugaIcons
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

/** Task 19.6: the arrival ring (900 ms, once, settled with reduced motion, decorative) and the arrival glyph. */
@OptIn(ExperimentalTestApi::class)
@RunWith(AndroidJUnit4::class)
class ArrivalRingTest {
    @get:Rule
    val rule = createComposeRule()

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private val intentions = FakeIntentionRepository(listOf("Read the green book"))
    private val spaces = FakeSpaceRepository(intentions)
    private val nfc = FakeNfcSpaceManager(NfcAvailability.Available)
    private val tagIo = FakeTagIo()
    private val codec = NfcTokenCodec()
    private val value = ByteArray(16) { (it + 3).toByte() }

    @After
    fun tearDown() = scope.cancel()

    @Test
    fun durationIs900MsAndZeroWithReducedMotion() {
        assertEquals(900, ARRIVAL_RING_MS)
        assertEquals(900, arrivalRingDurationMs(reduceMotion = false))
        assertEquals(0, arrivalRingDurationMs(reduceMotion = true))
    }

    @Test
    fun theRingPlaysOnlyTheFirstTimeAndNeverWithReducedMotion() {
        assertTrue(arrivalRingShouldPlay(alreadyPlayed = false, reduceMotion = false))
        assertFalse(arrivalRingShouldPlay(alreadyPlayed = true, reduceMotion = false))
        assertFalse(arrivalRingShouldPlay(alreadyPlayed = false, reduceMotion = true))
    }

    @Test
    fun recompositionDoesNotReplayTheRing() {
        var starts = 0
        var tick by mutableIntStateOf(0)
        rule.setContent {
            FugaTheme(darkTheme = false) {
                Text("tick $tick")
                ArrivalRing(reduceMotion = false, onStart = { starts++ })
            }
        }
        rule.waitForIdle()
        tick = 1
        rule.waitForIdle()
        tick = 2
        rule.waitForIdle()
        assertEquals(1, starts)
    }

    @Test
    fun reducedMotionNeverStartsTheAnimation() {
        var starts = 0
        rule.setContent { FugaTheme(darkTheme = false) { ArrivalRing(reduceMotion = true, onStart = { starts++ }) } }
        rule.waitForIdle()
        assertEquals(0, starts)
    }

    @Test
    fun theCardHasADecorativeRingOnePoliteLiveRegionAndNoIntention() {
        runBlocking { spaces.register("Desk", codec.hash(value), 1) }
        val controller = newSpacesController(spaces, intentions, nfc, scope, tagIo, arrivalNoticeMs = 60_000)
        rule.setContent { FugaTheme(darkTheme = false) { SpacesScreen(controller) } }
        rule.waitForIdle()
        tagIo.existing = ExistingTag.Fuga(value.copyOf())
        rule.runOnUiThread { nfc.deliver() }
        rule.waitForIdle()

        val sentence = "Arrival noted: Desk. Only that you were near is recorded."
        val polite = SemanticsMatcher.expectValue(SemanticsProperties.LiveRegion, LiveRegionMode.Polite)
        val live = rule.onAllNodes(polite, useUnmergedTree = true).fetchSemanticsNodes()
        assertEquals(1, live.size)
        val texts = live.single().config[SemanticsProperties.Text].map { it.text }
        assertEquals(listOf(sentence), texts)
        assertFalse(texts.any { it.contains("Read the green book") })

        val ring = rule.onNodeWithTag(ARRIVAL_RING_TAG, useUnmergedTree = true).fetchSemanticsNode()
        assertFalse(ring.config.contains(SemanticsProperties.Text))
        assertFalse(ring.config.contains(SemanticsProperties.ContentDescription))
        assertFalse(ring.config.contains(SemanticsProperties.LiveRegion))
        assertEquals(1, rule.onAllNodes(hasTestTag(ARRIVAL_RING_TAG), useUnmergedTree = true).fetchSemanticsNodes().size)
    }

    @Test
    fun arrivalGlyphIsA24DpRoundRingWithADot() {
        val icon = FugaIcons.ArrivalRing
        assertEquals(24f, icon.viewportWidth, 0f)
        assertEquals(24f, icon.viewportHeight, 0f)
        assertEquals(24f, icon.defaultWidth.value, 0f)
        val paths = icon.root.filterIsInstance<VectorPath>()
        assertEquals(2, paths.size)
        paths.forEach {
            assertEquals(StrokeCap.Round, it.strokeLineCap)
            assertEquals(StrokeJoin.Round, it.strokeLineJoin)
            assertTrue(it.stroke != null)
        }
        assertEquals(1.75f, paths.first().strokeLineWidth, 0f)
    }
}
