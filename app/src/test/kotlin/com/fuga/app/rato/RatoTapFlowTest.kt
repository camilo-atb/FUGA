package com.fuga.app.rato

import androidx.test.ext.junit.runners.AndroidJUnit4
import app.fuga.domain.nfc.NfcTokenCodec
import app.fuga.domain.rato.RatoEndedBy
import app.fuga.domain.rato.RatoStartedBy
import com.fuga.app.R
import com.fuga.app.intentions.FakeIntentionRepository
import com.fuga.app.platform.nfc.ExistingTag
import com.fuga.app.platform.nfc.NfcAvailability
import com.fuga.app.spaces.ArrivalFeedback
import com.fuga.app.spaces.FakeArrivalRepository
import com.fuga.app.spaces.FakeClock
import com.fuga.app.spaces.FakeNfcSpaceManager
import com.fuga.app.spaces.FakeSpaceRepository
import com.fuga.app.spaces.FakeTagIo
import com.fuga.app.spaces.newSpacesController
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.cancel
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

/**
 * The NFC touch connected to the Rato (tasks 20.6 and 20.7; requirements 18.1, 18.2, 18.10, 18.11, 18.17, 9.4; D32-N2, N6,
 * N13): offer, accept, decline, cancel, end by the same tag, another tag, manual Rato, debounce and failures. The Spaces
 * controller, the recorder and the Rato controller run together over test doubles.
 */
@RunWith(AndroidJUnit4::class)
class RatoTapFlowTest {
    private val scope = CoroutineScope(Dispatchers.Unconfined)
    private val intentions = FakeIntentionRepository(listOf("Read", "Walk"))
    private val spaces = FakeSpaceRepository(intentions)
    private val nfc = FakeNfcSpaceManager(NfcAvailability.Available)
    private val tagIo = FakeTagIo()
    private val clock = FakeClock(elapsed = 10_000, wall = 1_800_000_000_000L)
    private val arrivals = FakeArrivalRepository()
    private val store = FakeRatoStore()
    private var demo = false
    private val codec = NfcTokenCodec()
    private val deskValue = ByteArray(16) { (it + 40).toByte() }
    private val parkValue = ByteArray(16) { (it + 90).toByte() }
    private val rato = RatoController(store, intentions, spaces, clock, { demo }, scope, noticeMs = 60_000)
    private var haptics = 0
    private val controller = newSpacesController(
        spaces, intentions, nfc, scope, tagIo, clock = clock, arrivalRepository = arrivals, demo = { demo },
        feedback = ArrivalFeedback { haptics++ }, rato = rato,
    )
    private val ui get() = controller.state.value
    private val minute = 60_000L

    @After
    fun tearDown() = scope.cancel()

    private fun open(linkDesk: Long? = null) {
        runBlocking {
            spaces.register("Desk", codec.hash(deskValue), linkDesk)
            spaces.register("Park", codec.hash(parkValue), null)
        }
        controller.load()
        controller.onScreenShown()
    }

    private fun touch(value: ByteArray) {
        tagIo.existing = ExistingTag.Fuga(value.copyOf())
        nfc.deliver()
    }

    /** Moves both clocks: the debounce uses the monotonic one, the Rato the wall one. */
    private fun pass(ms: Long) {
        clock.elapsed += ms
        clock.wall += ms
    }

    // ---- the offer (D32-N2)

    @Test
    fun anArrivalWithAnActiveIntentionAndNoRatoOffersTheRatoAndStartsNothing() {
        open()
        touch(deskValue)
        assertEquals(1, arrivals.recorded.size)
        assertEquals(R.string.spaces_arrival_noted, ui.arrivalNotice!!.resId)
        assertNotNull(ui.ratoOffer)
        assertEquals(1L, ui.ratoOffer!!.arrivalId)
        assertTrue(store.all.isEmpty())
        assertEquals(1, haptics) // the haptic confirmation is unchanged: once, for the saved Arrival
    }

    @Test
    fun theCardWithAnOfferDoesNotCloseByItself() {
        open()
        touch(deskValue)
        pass(10 * minute)
        assertNotNull(ui.arrivalNotice)
        assertNotNull(ui.ratoOffer)
    }

    @Test
    fun acceptingStartsTheRatoFromThatArrivalAndClosesTheCard() {
        open(linkDesk = 2L)
        demo = true
        touch(deskValue)
        demo = false
        controller.acceptRatoOffer()
        val started = store.all.single()
        assertEquals(RatoStartedBy.NFC, started.startedBy)
        assertEquals(1L, started.arrivalId)
        assertEquals("Walk", started.intentionTextSnapshot) // the Space's linked Intention (D32-N12)
        assertEquals("Desk", started.spaceNameSnapshot)
        assertTrue("Demo comes from the Arrival", started.demo)
        assertNull(ui.arrivalNotice)
        assertNull(ui.ratoOffer)
        assertEquals(started, rato.active.value)
    }

    @Test
    fun decliningClosesTheCardStartsNoRatoAndKeepsTheArrival() {
        open()
        touch(deskValue)
        controller.declineRatoOffer()
        assertNull(ui.arrivalNotice)
        assertNull(ui.ratoOffer)
        assertTrue(store.all.isEmpty())
        assertEquals(1, arrivals.recorded.size)
    }

    @Test
    fun leavingTheScreenClosesTheOfferWithoutARato() {
        open()
        touch(deskValue)
        controller.onScreenHidden()
        assertNull(ui.ratoOffer)
        assertNull(ui.arrivalNotice)
        assertTrue(store.all.isEmpty())
        assertEquals(1, arrivals.recorded.size)
    }

    @Test
    fun aRecreationOfTheScreenKeepsTheOpenOfferForTheNewInstance() {
        open()
        touch(deskValue)
        controller.onScreenHidden(activityGoingAway = true)
        controller.load()
        controller.onScreenShown()
        assertNotNull(ui.ratoOffer)
    }

    @Test
    fun withoutAnActiveIntentionThereIsNoOfferAndTheCardIsThePlainConfirmation() {
        runBlocking { intentions.archive(1L); intentions.archive(2L) }
        open()
        touch(deskValue)
        assertNotNull(ui.arrivalNotice)
        assertNull(ui.ratoOffer)
        assertEquals(1, arrivals.recorded.size)
    }

    @Test
    fun theCardNeverShowsTheIntention() {
        open(linkDesk = 1L)
        touch(deskValue)
        assertEquals(listOf<Any>("Desk"), ui.arrivalNotice!!.args) // only the Space, as before (R9.17)
    }

    @Test
    fun aRepeatedDeliveryOfTheSameTouchKeepsTheOpenOffer() {
        open()
        touch(deskValue)
        pass(4_000)
        touch(deskValue) // inside the 5 s window
        assertNotNull(ui.ratoOffer)
        assertEquals(1, arrivals.recorded.size)
        assertTrue(store.all.isEmpty())
    }

    @Test
    fun aNewerArrivalReplacesTheOfferOfTheOlderOne() {
        open()
        touch(deskValue)
        pass(100)
        touch(parkValue)
        assertEquals(2L, ui.ratoOffer!!.arrivalId)
        assertEquals(listOf<Any>("Park"), ui.arrivalNotice!!.args)
    }

    @Test
    fun anAcceptWithoutAnOfferDoesNothing() {
        open()
        controller.acceptRatoOffer()
        assertTrue(store.all.isEmpty())
    }

    // ---- end by the same tag (D32-N13) and the debounce

    @Test
    fun theTagOfTheSpaceWhereTheRatoStartedEndsItAndRecordsNoArrival() {
        open()
        touch(deskValue)
        controller.acceptRatoOffer()
        pass(42 * minute)
        touch(deskValue)
        val ended = store.all.single()
        assertEquals(RatoEndedBy.NFC, ended.endedBy)
        assertEquals(42 * 60L, ended.durationSeconds)
        assertEquals(1, arrivals.recorded.size) // no new Arrival
        assertEquals(1, haptics) // no haptic for the end (no new haptic, rato-spec 7)
        assertNull(ui.arrivalNotice)
        assertNull(ui.ratoOffer)
        assertEquals(RatoNotice.Ended(ended), rato.notice.value)
        assertNull(rato.active.value)
    }

    @Test
    fun aRepeatedTouchRightAfterTheEndNeitherStartsNorEndsNorClaimsAnArrival() {
        open()
        touch(deskValue)
        controller.acceptRatoOffer()
        pass(10 * minute)
        touch(deskValue) // ends
        pass(4_999)
        touch(deskValue) // the same touch delivered again
        assertEquals(1, store.all.size)
        assertEquals(RatoEndedBy.NFC, store.all.single().endedBy)
        assertEquals(1, arrivals.recorded.size)
        assertNull(ui.arrivalNotice) // "arrival noted" would be false here
    }

    @Test
    fun aRepeatedTouchRightAfterTheStartDoesNotEndTheRato() {
        open()
        touch(deskValue)
        controller.acceptRatoOffer()
        pass(4_000)
        touch(deskValue)
        assertTrue(store.all.single().isActive)
    }

    @Test
    fun afterTheWindowTheSameTagAfterAnEndIsANewArrivalWithANewOffer() {
        open()
        touch(deskValue)
        controller.acceptRatoOffer()
        pass(10 * minute)
        touch(deskValue) // ends
        pass(5_000)
        touch(deskValue)
        assertEquals(2, arrivals.recorded.size)
        assertNotNull(ui.ratoOffer)
    }

    // ---- another tag, a manual Rato (D32-N6)

    @Test
    fun aTagOfAnotherSpaceDuringARatoRecordsTheArrivalKeepsTheRatoAndOffersNothing() {
        open()
        touch(deskValue)
        controller.acceptRatoOffer()
        pass(minute)
        touch(parkValue)
        assertEquals(2, arrivals.recorded.size)
        assertNotNull(ui.arrivalNotice) // the same neutral confirmation
        assertNull(ui.ratoOffer)
        assertTrue(store.all.single().isActive)
    }

    @Test
    fun aManualRatoIsNotEndedByAnyTagButTheArrivalIsRecorded() {
        open()
        runBlocking { rato.startManual() }
        touch(deskValue)
        assertEquals(1, arrivals.recorded.size)
        assertNull(ui.ratoOffer)
        assertTrue(store.all.single().isActive)
    }

    // ---- failures never break the Arrival flow (18.2)

    @Test
    fun aFailureToStartLeavesTheArrivalAndShowsANeutralFailureNotice() {
        open()
        touch(deskValue)
        store.failStart = true
        controller.acceptRatoOffer()
        assertEquals(1, arrivals.recorded.size)
        assertNull(ui.ratoOffer)
        assertEquals(RatoNotice.StartFailed, rato.notice.value)
        assertTrue(store.all.isEmpty())
    }

    @Test
    fun anUnreadableRatoStoreStillRecordsTheArrivalAsToday() {
        store.failReads = true
        open()
        touch(deskValue)
        assertEquals(1, arrivals.recorded.size)
        assertNotNull(ui.arrivalNotice)
        assertNull(ui.ratoOffer)
    }

    @Test
    fun aFailureToEndFallsBackToTheNormalArrival() {
        open()
        touch(deskValue)
        controller.acceptRatoOffer()
        pass(minute)
        store.failEnd = true
        touch(deskValue)
        assertTrue(store.all.single().isActive)
        assertEquals(2, arrivals.recorded.size) // the touch is not lost
    }

    @Test
    fun noArrivalAndNoRatoChangeWhileTheOnboardingIsOnScreen() {
        open()
        controller.onLaunchMessage(codec.buildRecord(deskValue), recordArrival = false)
        assertEquals(0, arrivals.recorded.size)
        assertTrue(store.all.isEmpty())
        assertNull(ui.ratoOffer)
    }

    @Test
    fun aTouchWhileARegistrationWaitsNeverStartsOrEndsARato() {
        open()
        touch(deskValue)
        controller.acceptRatoOffer()
        pass(minute)
        controller.startRegistering()
        controller.onNameChange("Third")
        controller.continueRegistration() // the wait starts
        assertTrue(ui.registration is com.fuga.app.spaces.RegistrationUi.Waiting)
        val before = store.all.single()
        touch(deskValue) // consumed by the registration, not by the Arrival flow
        assertEquals(before, store.all.single())
        assertFalse(store.all.single().endedAtMs != null)
    }
}
