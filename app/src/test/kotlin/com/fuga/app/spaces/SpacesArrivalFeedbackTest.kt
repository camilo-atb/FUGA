package com.fuga.app.spaces

import androidx.test.ext.junit.runners.AndroidJUnit4
import app.fuga.domain.nfc.NfcTokenCodec
import com.fuga.app.intentions.FakeIntentionRepository
import com.fuga.app.platform.nfc.ExistingTag
import com.fuga.app.platform.nfc.NfcAvailability
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.cancel
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Physical confirmation of a recorded Arrival (owner decision of 22 Nov 2026, 9.4): the feedback fires exactly once per
 * saved Arrival, after the card state is set, and never for any other outcome.
 */
@RunWith(AndroidJUnit4::class)
class SpacesArrivalFeedbackTest {
    private class Counting(val controller: () -> SpacesController) : ArrivalFeedback {
        var calls = 0
        var cardWasSetWhenCalled = false
        override fun arrivalRecorded() {
            calls++
            cardWasSetWhenCalled = controller().state.value.arrivalNotice != null
        }
    }

    private val scope = CoroutineScope(Dispatchers.Unconfined)
    private val intentions = FakeIntentionRepository(listOf("Read"))
    private val spaces = FakeSpaceRepository(intentions)
    private val nfc = FakeNfcSpaceManager(NfcAvailability.Available)
    private val tagIo = FakeTagIo()
    private val clock = FakeClock(elapsed = 10_000, wall = 1_700_000_000_000)
    private val arrivals = FakeArrivalRepository()
    private val codec = NfcTokenCodec()
    private val deskValue = ByteArray(16) { (it + 40).toByte() }
    private val feedback = Counting { controller }
    private val controller: SpacesController = newSpacesController(
        spaces, intentions, nfc, scope, tagIo, clock = clock, arrivalRepository = arrivals, feedback = feedback,
    )

    @After
    fun tearDown() = scope.cancel()

    private fun open() {
        runBlocking { spaces.register("Desk", codec.hash(deskValue), null) }
        controller.load()
        controller.onScreenShown()
    }

    private fun touch(value: ByteArray = deskValue) {
        tagIo.existing = ExistingTag.Fuga(value.copyOf())
        nfc.deliver()
    }

    @Test
    fun aRecordedArrivalFiresTheFeedbackExactlyOnceAfterTheCardStateIsSet() {
        open()
        touch()
        assertEquals(1, feedback.calls)
        assertEquals(true, feedback.cardWasSetWhenCalled)
        assertEquals(1, arrivals.recorded.size)
    }

    @Test
    fun aLaunchMessageThatRecordsFiresItOnce() {
        open()
        controller.onLaunchMessage(codec.buildRecord(deskValue))
        assertEquals(1, feedback.calls)
    }

    @Test
    fun aDuplicateDeliveryOfTheSameTouchFiresItOnlyOnce() {
        open()
        touch()
        controller.onLaunchMessage(codec.buildRecord(deskValue)) // onCreate plus onNewIntent
        clock.elapsed += 4_999
        touch() // still the same arrival
        assertEquals(1, feedback.calls)
        assertNotNull(controller.state.value.arrivalNotice) // the card is shown again, silently
    }

    @Test
    fun aTouchAfterTheDebounceWindowIsANewArrivalAndFiresAgain() {
        open()
        touch()
        clock.elapsed += 5_000
        touch()
        assertEquals(2, feedback.calls)
    }

    @Test
    fun anUnregisteredTagFiresNothing() {
        open()
        touch(ByteArray(16) { 7 })
        assertEquals(0, feedback.calls)
    }

    @Test
    fun anInvalidFormatAndAnIncompleteReadFireNothing() {
        open()
        controller.onLaunchMessage(byteArrayOf(0xD1.toByte(), 0x01, 0x03, 0x54, 0x02, 0x65, 0x6E))
        controller.onLaunchMessage(null)
        tagIo.existing = ExistingTag.Incomplete
        nfc.deliver()
        assertEquals(0, feedback.calls)
    }

    @Test
    fun aSpaceMissingAtTheWriteFiresNothing() {
        open()
        arrivals.spaceMissing = true
        touch()
        assertEquals(0, feedback.calls)
    }

    @Test
    fun aFailedWriteFiresNothingAndTheNextTouchFiresOnce() {
        open()
        arrivals.failWrites = true
        touch()
        assertEquals(0, feedback.calls)
        arrivals.failWrites = false
        touch()
        assertEquals(1, feedback.calls)
    }

    @Test
    fun aReadWhileTheOnboardingIsOnScreenFiresNothing() {
        open()
        controller.onLaunchMessage(codec.buildRecord(deskValue), recordArrival = false)
        assertEquals(0, feedback.calls)
    }

    @Test
    fun aTagReadWhileARegistrationWaitsFiresNothing() {
        open()
        controller.startRegistering()
        controller.onNameChange("Shelf")
        controller.continueRegistration()
        touch() // already registered: the registration answers, not an Arrival
        assertEquals(0, feedback.calls)
    }

    @Test
    fun recreatingTheScreenDoesNotFireAgain() {
        open()
        touch()
        controller.onScreenHidden(activityGoingAway = true) // rotation
        controller.load()
        controller.onScreenShown()
        assertEquals(1, feedback.calls)
    }
}
