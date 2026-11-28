package com.fuga.app.spaces

import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.test.ext.junit.runners.AndroidJUnit4
import app.fuga.domain.nfc.NfcTokenCodec
import com.fuga.app.core.theme.FugaTheme
import com.fuga.app.intentions.FakeIntentionRepository
import com.fuga.app.platform.haptics.HapticArrivalFeedback
import com.fuga.app.platform.nfc.ExistingTag
import com.fuga.app.platform.nfc.NfcAvailability
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * The Spaces screen with the real one-shot haptic wiring: a touch performs the confirmation once, recomposition does
 * not repeat it, and the card stays a single polite live region (TalkBack announces it once, no second node).
 */
@OptIn(ExperimentalTestApi::class)
@RunWith(AndroidJUnit4::class)
class SpacesArrivalHapticScreenTest {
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
    private var performed = 0
    private val haptics = HapticArrivalFeedback(nowMs = { System.nanoTime() / 1_000_000 }, validMs = 2_000, perform = { _, _ -> performed++ })
    private lateinit var controller: SpacesController

    @After
    fun tearDown() = scope.cancel()

    private fun show() {
        runBlocking { spaces.register("Desk", codec.hash(value), null) }
        controller = newSpacesController(spaces, intentions, nfc, scope, tagIo, arrivalNoticeMs = 60_000, feedback = haptics)
        rule.setContent { FugaTheme(darkTheme = false) { SpacesScreen(controller, haptics) } }
        rule.waitForIdle()
    }

    private fun touch() {
        tagIo.existing = ExistingTag.Fuga(value.copyOf())
        rule.runOnUiThread { nfc.deliver() }
        rule.waitForIdle()
    }

    @Test
    fun aTouchPerformsTheHapticOnceAndRecompositionDoesNotRepeatIt() {
        show()
        touch()
        assertEquals(1, performed)
        rule.runOnUiThread { controller.dismissOutcome() } // state changes, screen recomposes
        rule.waitForIdle()
        rule.mainClock.advanceTimeBy(1_000)
        rule.waitForIdle()
        assertEquals(1, performed)
    }

    @Test
    fun anUnregisteredTouchPerformsNoHaptic() {
        show()
        tagIo.existing = ExistingTag.Fuga(ByteArray(16) { 99 })
        rule.runOnUiThread { nfc.deliver() }
        rule.waitForIdle()
        assertEquals(0, performed)
    }

    @Test
    fun theCardIsOnePoliteLiveRegionWithTheMessageTextOnce() {
        show()
        touch()
        rule.onNodeWithText(text)
            .assert(SemanticsMatcher.expectValue(SemanticsProperties.LiveRegion, LiveRegionMode.Polite))
        rule.onAllNodesWithText(text, useUnmergedTree = true).assertCountEquals(1)
        rule.onAllNodesWithText(text).assertCountEquals(1)
    }
}
