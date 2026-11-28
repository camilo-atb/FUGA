package com.fuga.app.spaces

import androidx.test.ext.junit.runners.AndroidJUnit4
import app.fuga.domain.nfc.NfcTokenCodec
import com.fuga.app.R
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
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Recording an Arrival when a registered tag is read (tasks 9.5, 9.6; requirements 9.4, 9.17): one Arrival per touch,
 * the injected clock and demo flag, the neutral confirmation, and no Arrival for any other outcome or before onboarding.
 */
@RunWith(AndroidJUnit4::class)
class SpacesArrivalControllerTest {
    private val scope = CoroutineScope(Dispatchers.Unconfined)
    private val intentions = FakeIntentionRepository(listOf("Read", "Walk"))
    private val spaces = FakeSpaceRepository(intentions)
    private val nfc = FakeNfcSpaceManager(NfcAvailability.Available)
    private val tagIo = FakeTagIo()
    private val clock = FakeClock(elapsed = 10_000, wall = 1_700_000_000_000)
    private val arrivals = FakeArrivalRepository()
    private var demo = false
    private val codec = NfcTokenCodec()
    private val deskValue = ByteArray(16) { (it + 40).toByte() }
    private val parkValue = ByteArray(16) { (it + 90).toByte() }
    private val controller = newSpacesController(
        spaces, intentions, nfc, scope, tagIo, clock = clock, arrivalRepository = arrivals, demo = { demo },
    )
    private val ui get() = controller.state.value

    @After
    fun tearDown() = scope.cancel()

    private fun registerBoth() = runBlocking {
        spaces.register("Desk", codec.hash(deskValue), null)
        spaces.register("Park", codec.hash(parkValue), null)
    }

    private fun open() {
        controller.load()
        controller.onScreenShown()
    }

    private fun touch(value: ByteArray) {
        tagIo.existing = ExistingTag.Fuga(value.copyOf())
        nfc.deliver()
    }

    // ---- one Arrival for a Recognized read

    @Test
    fun aRecognizedReadRecordsOneArrivalWithTheInjectedTimeAndShowsTheNeutralConfirmation() {
        registerBoth()
        open()
        touch(deskValue)
        assertEquals(listOf(Triple(1L, 1_700_000_000_000L, false)), arrivals.recorded)
        assertEquals(R.string.spaces_arrival_noted, ui.arrivalNotice!!.resId)
        assertEquals(listOf<Any>("Desk"), ui.arrivalNotice!!.args)
        assertNull(ui.readResult)
        assertTrue(tagIo.attempts.isEmpty()) // the tag is never written
    }

    @Test
    fun theDemoFlagIsTheOneInEffectAtTheTouch() {
        registerBoth()
        open()
        demo = true
        touch(deskValue)
        clock.elapsed += 10_000
        demo = false
        touch(deskValue)
        assertEquals(listOf(true, false), arrivals.recorded.map { it.third })
    }

    @Test
    fun aLaunchMessageRecordsOneArrivalToo() {
        registerBoth()
        open()
        controller.onLaunchMessage(codec.buildRecord(parkValue))
        assertEquals(listOf(2L), arrivals.recorded.map { it.first })
        assertEquals(listOf<Any>("Park"), ui.arrivalNotice!!.args)
    }

    // ---- one Arrival per touch

    @Test
    fun theSameDeliveryRepeatedInsideTheWindowIsOneArrivalAndTheMessageIsShownAgain() {
        registerBoth()
        open()
        touch(deskValue)
        controller.dismissArrivalNotice()
        controller.onLaunchMessage(codec.buildRecord(deskValue)) // the same touch arriving a second way (onCreate plus onNewIntent)
        clock.elapsed += 4_999
        touch(deskValue)
        assertEquals(1, arrivals.recorded.size)
        assertNotNull(ui.arrivalNotice) // the arrival was noted: the message stays true
    }

    @Test
    fun aTouchAfterTheWindowAndAnotherSpaceAreNewArrivals() {
        registerBoth()
        open()
        touch(deskValue)
        touch(parkValue) // another Space is not a repeat
        clock.elapsed += 5_000
        touch(deskValue)
        assertEquals(listOf(1L, 2L, 1L), arrivals.recorded.map { it.first })
    }

    @Test
    fun aRecreationOfTheScreenRecordsNothingNew() {
        registerBoth()
        open()
        touch(deskValue)
        controller.onScreenHidden(activityGoingAway = true) // a rotation: the Activity is destroyed and created again
        controller.load()
        controller.onScreenShown()
        assertEquals(1, arrivals.recorded.size)
        assertNotNull(ui.arrivalNotice) // kept for the new instance
    }

    // ---- the other outcomes record nothing

    @Test
    fun unregisteredInvalidAndIncompleteReadsRecordNoArrival() {
        registerBoth()
        open()
        touch(ByteArray(16) { 7 })
        assertEquals(R.string.spaces_read_unregistered, ui.readResult!!.resId)
        controller.onLaunchMessage(byteArrayOf(0xD1.toByte(), 0x01, 0x03, 0x54, 0x02, 0x65, 0x6E))
        assertEquals(R.string.spaces_read_invalid, ui.readResult!!.resId)
        controller.onLaunchMessage(null)
        assertEquals(R.string.spaces_read_incomplete, ui.readResult!!.resId)
        tagIo.existing = ExistingTag.Incomplete
        nfc.deliver()
        assertEquals(0, arrivals.recorded.size)
        assertNull(ui.arrivalNotice)
    }

    @Test
    fun theTagOfADeletedSpaceIsUnregisteredAndRecordsNothing() {
        registerBoth()
        open()
        runBlocking { spaces.delete(1) }
        touch(deskValue)
        assertEquals(R.string.spaces_read_unregistered, ui.readResult!!.resId)
        assertEquals(0, arrivals.recorded.size)
    }

    @Test
    fun aTagReadWhileARegistrationWaitsIsNeverAnArrival() {
        registerBoth()
        open()
        controller.startRegistering()
        controller.onNameChange("Shelf")
        controller.continueRegistration()
        touch(deskValue) // an already registered tag during the wait: the registration answers, not an Arrival
        assertEquals(0, arrivals.recorded.size)
        assertNull(ui.arrivalNotice)
    }

    @Test
    fun withNfcOffNothingIsReadAndNoArrivalIsRecorded() {
        registerBoth()
        nfc.flow.value = NfcAvailability.Disabled
        open()
        // Reader mode is not wanted to be useful with NFC off; a delivery that still came would be a registration-less read.
        assertEquals(0, arrivals.recorded.size)
        assertNull(ui.arrivalNotice)
    }

    // ---- before the onboarding is done

    @Test
    fun whileTheOnboardingIsOnScreenARecognizedTagRecordsNoArrivalAndSaysToTouchAgain() {
        registerBoth()
        open()
        controller.onLaunchMessage(codec.buildRecord(deskValue), recordArrival = false)
        assertEquals(0, arrivals.recorded.size)
        assertEquals(R.string.spaces_read_setup_open, ui.readResult!!.resId)
        assertNull(ui.arrivalNotice)
        // The debounce was not consumed: touching again after the onboarding records the Arrival.
        controller.onLaunchMessage(codec.buildRecord(deskValue))
        assertEquals(1, arrivals.recorded.size)
    }

    // ---- failures

    @Test
    fun aFailedWriteSaysSoRecordsNothingAndTheNextTouchIsRecorded() {
        registerBoth()
        open()
        arrivals.failWrites = true
        touch(deskValue)
        assertEquals(R.string.spaces_arrival_not_saved, ui.readResult!!.resId)
        assertNull(ui.arrivalNotice)
        arrivals.failWrites = false
        touch(deskValue) // same instant: the failed touch did not count
        assertEquals(1, arrivals.recorded.size)
        assertNotNull(ui.arrivalNotice)
    }

    @Test
    fun aSpaceDeletedBetweenTheReadAndTheWriteReadsAsUnregistered() {
        registerBoth()
        open()
        arrivals.spaceMissing = true
        touch(deskValue)
        assertEquals(R.string.spaces_read_unregistered, ui.readResult!!.resId)
        assertEquals(0, arrivals.recorded.size)
    }

    // ---- the message lives about 2 s, is not blocking and leaves with the screen

    @Test
    fun theConfirmationDisappearsByItselfAndCanBeClosed() {
        // Its own fakes and a short time, so the wait is real but small. The default is 3 s (DomainDefaults.ARRIVAL_MESSAGE_MS).
        val shortIntentions = FakeIntentionRepository(listOf("Read"))
        val shortSpaces = FakeSpaceRepository(shortIntentions)
        val shortNfc = FakeNfcSpaceManager(NfcAvailability.Available)
        val shortIo = FakeTagIo()
        val short = newSpacesController(shortSpaces, shortIntentions, shortNfc, scope, shortIo, clock = clock, arrivalNoticeMs = 150)
        runBlocking { shortSpaces.register("Desk", codec.hash(deskValue), null) }
        short.load()
        short.onScreenShown()
        shortIo.existing = ExistingTag.Fuga(deskValue.copyOf())
        shortNfc.deliver()
        waitUntil { short.state.value.arrivalNotice == null }
        clock.elapsed += 10_000
        shortIo.existing = ExistingTag.Fuga(deskValue.copyOf())
        shortNfc.deliver()
        assertNotNull(short.state.value.arrivalNotice)
        short.dismissArrivalNotice()
        assertNull(short.state.value.arrivalNotice)
    }
    @Test
    fun theDefaultMessageTimeIsThreeSeconds() {
        assertEquals(3_000L, app.fuga.domain.model.DomainDefaults.ARRIVAL_MESSAGE_MS)
    }

    @Test
    fun leavingTheScreenOnPurposeClearsTheConfirmationButADestroyedActivityKeepsIt() {
        registerBoth()
        open()
        touch(deskValue)
        controller.onScreenHidden(activityGoingAway = true)
        assertNotNull(ui.arrivalNotice)
        controller.onScreenShown()
        controller.onScreenHidden()
        assertNull(ui.arrivalNotice)
    }

    private fun waitUntil(condition: () -> Boolean) {
        val end = System.currentTimeMillis() + 5_000
        while (!condition() && System.currentTimeMillis() < end) Thread.sleep(20)
        assertTrue("condition not met in time", condition())
    }
}
