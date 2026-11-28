package com.fuga.app.spaces

import androidx.test.ext.junit.runners.AndroidJUnit4
import app.fuga.domain.model.DomainDefaults
import app.fuga.domain.nfc.NfcTokenCodec
import com.fuga.app.R
import com.fuga.app.intentions.FakeIntentionRepository
import com.fuga.app.platform.nfc.ExistingTag
import com.fuga.app.platform.nfc.NfcAvailability
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.cancel
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runCurrent
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Arrival message investigation (owner saw no message on a real touch). Timing of the "arrival noted" state with the REAL
 * duration ([DomainDefaults.ARRIVAL_MESSAGE_MS], 3000 ms, F10) in virtual time, and what navigation does to it.
 *
 * Findings recorded here (no production code changed): the state is set right after the Arrival is written and the
 * 3 s timer starts in the same call ([SpacesController] showArrivalNotice), so it is non-null for exactly 3000 ms of
 * virtual time. Leaving the screen on purpose clears it at once; a destroyed Activity keeps it.
 */
@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(AndroidJUnit4::class)
class SpacesArrivalNoticeTimingTest {
    private val scope = TestScope()
    private val intentions = FakeIntentionRepository(listOf("Read"))
    private val spaces = FakeSpaceRepository(intentions)
    private val nfc = FakeNfcSpaceManager(NfcAvailability.Available)
    private val tagIo = FakeTagIo()
    private val codec = NfcTokenCodec()
    private val value = ByteArray(16) { (it + 11).toByte() }
    private val controller = newSpacesController(
        spaces, intentions, nfc, scope, tagIo, arrivalNoticeMs = DomainDefaults.ARRIVAL_MESSAGE_MS,
    )
    private val ui get() = controller.state.value

    @After
    fun tearDown() = scope.cancel()

    private fun openAndTouch() {
        runBlocking { spaces.register("Desk", codec.hash(value), null) }
        controller.load()
        controller.onScreenShown()
        scope.runCurrent()
        tagIo.existing = ExistingTag.Fuga(value.copyOf())
        nfc.deliver()
        scope.runCurrent() // the read is processed, the Arrival written, the state set (virtual time 0)
    }

    @Test
    fun theStateIsSetAfterARecognizedReadAndLivesExactlyTheRealThreeSeconds() {
        openAndTouch()
        assertEquals(R.string.spaces_arrival_noted, ui.arrivalNotice?.resId) // t = 0
        scope.advanceTimeBy(2_999)
        scope.runCurrent()
        assertNotNull("still shown at t = 2999 ms", ui.arrivalNotice)
        scope.advanceTimeBy(1)
        scope.runCurrent()
        assertNull("gone at t = 3000 ms", ui.arrivalNotice)
    }

    @Test
    fun theTimerStartsWhenTheStateIsSetNotWhenTheTagIsDelivered() {
        runBlocking { spaces.register("Desk", codec.hash(value), null) }
        controller.load()
        controller.onScreenShown()
        scope.runCurrent()
        tagIo.existing = ExistingTag.Fuga(value.copyOf())
        nfc.deliver()
        // Nothing has run yet (the tag event is only queued): no state, and no time has been spent on the notice.
        assertNull(ui.arrivalNotice)
        scope.runCurrent()
        assertNotNull(ui.arrivalNotice)
        scope.advanceTimeBy(2_999)
        scope.runCurrent()
        assertNotNull(ui.arrivalNotice)
    }

    @Test
    fun leavingTheScreenOnPurposeClearsTheNoticeAtOnceAndNothingBringsItBack() {
        openAndTouch()
        scope.advanceTimeBy(500)
        scope.runCurrent()
        controller.onScreenHidden() // navigation to another destination disposes the Spaces screen
        assertNull(ui.arrivalNotice)
        controller.onScreenShown() // coming back inside the 3 s window
        scope.advanceTimeBy(500)
        scope.runCurrent()
        assertNull("the message is not restored on return", ui.arrivalNotice)
    }

    @Test
    fun aDestroyedActivityKeepsTheNoticeAndItsTimerKeepsRunning() {
        openAndTouch()
        controller.onScreenHidden(activityGoingAway = true)
        assertNotNull(ui.arrivalNotice)
        scope.advanceTimeBy(2_999)
        scope.runCurrent()
        assertNotNull(ui.arrivalNotice)
        scope.advanceTimeBy(1)
        scope.runCurrent()
        assertNull(ui.arrivalNotice)
    }
}
