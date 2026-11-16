package com.fuga.app.spaces

import androidx.test.ext.junit.runners.AndroidJUnit4
import app.fuga.domain.nfc.FreshRead
import app.fuga.domain.nfc.NdefParse
import app.fuga.domain.nfc.NfcTokenCodec
import app.fuga.domain.nfc.WriteOutcome
import com.fuga.app.R
import com.fuga.app.intentions.FakeIntentionRepository
import com.fuga.app.platform.nfc.ExistingTag
import com.fuga.app.platform.nfc.NfcAvailability
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.cancel
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

/** Registration through the controller with scripted tag I/O (no device, no real tag). */
@RunWith(AndroidJUnit4::class)
class SpacesRegistrationControllerTest {
    private val scope = CoroutineScope(Dispatchers.Unconfined)
    private val intentions = FakeIntentionRepository(listOf("Read", "Walk", "Cook"))
    private val spaces = FakeSpaceRepository(intentions)
    private val nfc = FakeNfcSpaceManager(NfcAvailability.Available)
    private val tagIo = FakeTagIo()
    private val clock = FakeClock()
    private val bytes = CountingBytes()
    private val codec = NfcTokenCodec(CountingBytes())
    private val controller = newSpacesController(spaces, intentions, nfc, scope, tagIo, clock, bytes)

    private val ui get() = controller.state.value
    private val registration get() = ui.registration

    @After
    fun tearDown() = scope.cancel()

    private fun open(name: String = "Desk", intentionId: Long? = null) {
        controller.load()
        controller.onScreenShown()
        controller.startRegistering()
        controller.onNameChange(name)
        controller.onIntentionPick(intentionId)
        controller.continueRegistration()
    }

    private fun outcome() = registration as RegistrationUi.Outcome
    private fun assertOutcome(resId: Int, action: OutcomeAction) {
        assertEquals(resId, outcome().message.resId)
        assertEquals(action, outcome().action)
    }

    private fun valueOf(record: ByteArray): ByteArray = (codec.parseRecord(record) as NdefParse.Valid).payload

    @Test
    fun aVerifiedWriteSavesTheSpaceWithOnlyTheHashAndLinksTheIntention() {
        open("  Desk  ", 1)
        assertTrue(registration is RegistrationUi.Waiting)
        assertTrue(nfc.readerWanted)
        nfc.deliver()
        assertOutcome(R.string.spaces_saved, OutcomeAction.NONE)
        assertEquals(listOf<Any>("Desk"), outcome().message.args)
        val saved = spaces.items.single()
        assertEquals("Desk", saved.name)
        assertEquals(1L, saved.intentionId)
        assertEquals(32, saved.tokenHash.size)
        assertArrayEquals(codec.hash(valueOf(tagIo.attempts.single())), saved.tokenHash)
        assertTrue(nfc.readerWanted)
        assertEquals(RegistrationUi.None, run { controller.dismissOutcome(); registration })
    }

    @Test
    fun theSavedSpaceAppearsInTheListWithItsIntention() {
        open("Desk", 1)
        nfc.deliver()
        val ready = ui.load as SpacesLoad.Ready
        assertEquals(listOf("Desk" to "Read"), ready.spaces.map { it.name to it.intentionText })
    }

    @Test
    fun anInvalidNameIsRefusedBeforeWaitingAndNothingIsRead() {
        open("   ")
        assertEquals(RegistrationUi.None, registration)
        val error = ui.form!!.error!!
        assertTrue(error.onNameField)
        assertEquals(R.string.spaces_name_required, error.message.resId)
        assertTrue(nfc.readerWanted)
        nfc.deliver()
        assertTrue(tagIo.attempts.isEmpty())
        assertEquals(0, bytes.issued)
        controller.onNameChange("a".repeat(51))
        controller.continueRegistration()
        assertEquals(R.string.spaces_name_too_long, ui.form!!.error!!.message.resId)
        assertEquals(listOf<Any>(50), ui.form!!.error!!.message.args)
        assertEquals("a".repeat(51), ui.form!!.name)
    }

    @Test
    fun theLimitIsCheckedBeforeWaitingAndNothingIsWritten() {
        runBlocking { repeat(5) { spaces.register("S$it", fakeHash(it + 1), null) } }
        open("Sixth")
        assertEquals(RegistrationUi.None, registration)
        // The button path stops at the limit: no form, no wait, the message names the maximum.
        assertEquals(null, ui.form)
        assertEquals(R.string.spaces_limit_reached, ui.limitMessage!!.resId)
        assertEquals(listOf<Any>(5), ui.limitMessage!!.args)
        assertEquals(0, bytes.issued)
        nfc.deliver()
        assertTrue(tagIo.attempts.isEmpty())
        assertTrue(tagIo.attempts.isEmpty())
        assertEquals(5, spaces.items.size)
    }

    @Test
    fun theIntentionMustBeActiveAndFreeBeforeWaiting() {
        runBlocking {
            intentions.archive(2)
            spaces.register("Desk", fakeHash(1), 1)
        }
        open("New", 1)
        assertEquals(R.string.spaces_intention_linked, ui.form!!.error!!.message.resId)
        controller.onIntentionPick(2)
        controller.continueRegistration()
        assertEquals(R.string.spaces_intention_inactive, ui.form!!.error!!.message.resId)
        assertEquals(RegistrationUi.None, registration)
        assertTrue(tagIo.attempts.isEmpty())
    }

    @Test
    fun thePickerListsOnlyActiveIntentionsWithoutASpace() {
        runBlocking {
            intentions.archive(2)
            spaces.register("Desk", fakeHash(1), 1)
        }
        controller.load()
        assertEquals(listOf(3L), ui.options.map { it.id })
    }

    @Test
    fun cancelThenATagEventWritesNothing() {
        open()
        controller.cancelRegistration()
        assertOutcome(R.string.spaces_cancelled, OutcomeAction.RETRY)
        assertTrue(nfc.readerWanted)
        nfc.deliver()
        assertTrue(tagIo.attempts.isEmpty())
        assertTrue(tagIo.attempts.isEmpty())
        assertTrue(spaces.items.isEmpty())
    }

    @Test
    fun theWaitEndsAtTheDeadlineAndNotJustBefore() {
        open()
        clock.elapsed += 29_999
        controller.checkTimeout()
        assertTrue(registration is RegistrationUi.Waiting)
        clock.elapsed += 1
        controller.checkTimeout()
        assertOutcome(R.string.spaces_timed_out, OutcomeAction.RETRY)
        assertEquals(listOf<Any>(30L), outcome().message.args)
        assertTrue(nfc.readerWanted)
        nfc.deliver()
        assertTrue(tagIo.attempts.isEmpty())
        assertTrue(spaces.items.isEmpty())
    }

    @Test
    fun aTagAtTheDeadlineIsIgnoredEvenBeforeTheTimerRuns() {
        open()
        clock.elapsed += 30_000
        nfc.deliver()
        assertTrue(tagIo.attempts.isEmpty())
        assertOutcome(R.string.spaces_timed_out, OutcomeAction.RETRY)
    }

    @Test
    fun retryAfterATimeoutWaitsAgainWithANewToken() {
        open()
        clock.elapsed += 30_000
        controller.checkTimeout()
        controller.retry()
        assertTrue(registration is RegistrationUi.Waiting)
        assertTrue(nfc.readerWanted)
        assertEquals(2, bytes.issued)
        nfc.deliver()
        assertOutcome(R.string.spaces_saved, OutcomeAction.NONE)
    }

    @Test
    fun aDefectiveTagFailsAfterOneRetryAndTryAnotherUsesANewToken() {
        tagIo.writeResults += listOf(WriteOutcome.WRITE_FAILED, WriteOutcome.VERIFY_FAILED)
        open()
        nfc.deliver()
        assertOutcome(R.string.spaces_defective, OutcomeAction.TRY_ANOTHER)
        assertEquals(2, tagIo.attempts.size)
        assertArrayEquals(tagIo.attempts[0], tagIo.attempts[1])
        assertTrue(spaces.items.isEmpty())
        assertTrue(nfc.readerWanted)

        controller.tryAnotherTag()
        assertTrue(registration is RegistrationUi.Waiting)
        assertEquals(2, bytes.issued)
        nfc.deliver()
        assertOutcome(R.string.spaces_saved, OutcomeAction.NONE)
        assertEquals(3, tagIo.attempts.size)
        assertNotEquals(tagIo.attempts[0].toList(), tagIo.attempts[2].toList())
        assertEquals(1, spaces.items.size)
    }

    @Test
    fun aWeakReadKeepsWaitingWithTheSameTokenAndTheRetryCompletes() {
        tagIo.writeResults += WriteOutcome.TAG_LOST
        open()
        nfc.deliver()
        assertEquals(RegistrationUi.Waiting("Desk", holdStill = true), registration)
        assertTrue(nfc.readerWanted)
        assertTrue(spaces.items.isEmpty())
        nfc.deliver()
        assertOutcome(R.string.spaces_saved, OutcomeAction.NONE)
        assertArrayEquals(tagIo.attempts[0], tagIo.attempts[1])
        assertEquals(1, bytes.issued)
    }

    @Test
    fun aFailedWriteThenTheTagLeavingAsksToHoldStillInsteadOfDefective() {
        tagIo.writeResults += listOf(WriteOutcome.WRITE_FAILED, WriteOutcome.TAG_LOST)
        open()
        nfc.deliver()
        assertEquals(RegistrationUi.Waiting("Desk", holdStill = true), registration)
        assertTrue(spaces.items.isEmpty())
        nfc.deliver()
        assertOutcome(R.string.spaces_saved, OutcomeAction.NONE)
        assertEquals(1, bytes.issued)
    }

    @Test
    fun anIncompleteReadBeforeTheWriteAlsoKeepsWaitingAndWritesNothing() {
        tagIo.existing = ExistingTag.Incomplete
        open()
        nfc.deliver()
        assertEquals(RegistrationUi.Waiting("Desk", holdStill = true), registration)
        assertTrue(tagIo.attempts.isEmpty())
        tagIo.existing = ExistingTag.Blank
        nfc.deliver()
        assertOutcome(R.string.spaces_saved, OutcomeAction.NONE)
    }

    @Test
    fun aTagThatIsAlreadyASpaceIsNotWritten() {
        val value = ByteArray(16) { 9 }
        runBlocking { spaces.register("Garden", codec.hash(value), null) }
        tagIo.existing = ExistingTag.Fuga(value)
        open()
        nfc.deliver()
        assertOutcome(R.string.spaces_already_registered, OutcomeAction.TRY_ANOTHER)
        assertTrue(tagIo.attempts.isEmpty())
        assertEquals(listOf("Garden"), spaces.items.map { it.name })
        assertTrue(nfc.readerWanted)
    }

    @Test
    fun aRegisteredTagWithAnEmptyFreshReadButACachedFugaRecordIsNotWritten() {
        val value = ByteArray(16) { 9 }
        runBlocking { spaces.register("Garden", codec.hash(value), null) }
        tagIo.raw = codec.buildRecord(value) to FreshRead.Message(null)
        open()
        nfc.deliver()
        assertOutcome(R.string.spaces_already_registered, OutcomeAction.TRY_ANOTHER)
        assertTrue(tagIo.attempts.isEmpty())
        assertEquals(listOf("Garden"), spaces.items.map { it.name })
    }

    @Test
    fun aNonEmptyCachedMessageWithAnEmptyFreshReadHoldsStillWithTheSameToken() {
        tagIo.raw = byteArrayOf(0xD1.toByte(), 0x01, 0x03, 0x54, 0x02, 0x65, 0x6E) to FreshRead.Message(null)
        open()
        nfc.deliver()
        assertEquals(RegistrationUi.Waiting("Desk", holdStill = true), registration)
        assertTrue(tagIo.attempts.isEmpty())
        assertTrue(spaces.items.isEmpty())
        assertEquals(1, bytes.issued)

        // Still waiting with the original deadline (30 s from the start at 1000 ms): a good read just before it saves.
        clock.elapsed = 30_999
        tagIo.raw = null
        tagIo.existing = ExistingTag.Blank
        nfc.deliver()
        assertOutcome(R.string.spaces_saved, OutcomeAction.NONE)
        assertEquals(1, bytes.issued)
        assertEquals(1, tagIo.attempts.size)
    }

    @Test
    fun aFugaTagOfADeletedSpaceAndAForeignTagMayBeWritten() {
        tagIo.existing = ExistingTag.Fuga(ByteArray(16) { 7 })
        open()
        nfc.deliver()
        assertOutcome(R.string.spaces_saved, OutcomeAction.NONE)
        controller.dismissOutcome()

        tagIo.existing = ExistingTag.Foreign
        controller.startRegistering()
        controller.onNameChange("Other")
        controller.continueRegistration()
        nfc.deliver()
        assertOutcome(R.string.spaces_saved, OutcomeAction.NONE)
        assertEquals(2, spaces.items.size)
    }

    @Test
    fun anIncompatibleTagIsReported() {
        tagIo.existing = ExistingTag.Incompatible
        open()
        nfc.deliver()
        assertOutcome(R.string.spaces_incompatible, OutcomeAction.TRY_ANOTHER)
        assertTrue(tagIo.attempts.isEmpty())

        controller.dismissOutcome()
        tagIo.existing = ExistingTag.Blank
        tagIo.writeResults += WriteOutcome.INCOMPATIBLE
        controller.startRegistering()
        controller.onNameChange("Desk")
        controller.continueRegistration()
        nfc.deliver()
        assertOutcome(R.string.spaces_incompatible, OutcomeAction.TRY_ANOTHER)
        assertTrue(spaces.items.isEmpty())
    }

    @Test
    fun aDuplicateHashAtSaveTimeIsRefusedAndNothingIsSaved() {
        // The first token CountingBytes hands out is 1..16; a Space with its hash already exists.
        val firstToken = CountingBytes().next(16)
        runBlocking { spaces.register("Garden", codec.hash(firstToken), null) }
        open()
        nfc.deliver()
        assertOutcome(R.string.spaces_already_registered, OutcomeAction.NONE)
        assertEquals(1, spaces.items.size)
    }

    @Test
    fun aStorageFailureAtSaveSaysTheSpaceWasNotSaved() {
        spaces.failWrites = true
        open()
        nfc.deliver()
        assertOutcome(R.string.spaces_save_failed, OutcomeAction.RETRY)
        assertTrue(spaces.items.isEmpty())
    }

    @Test
    fun turningNfcOffWhileWaitingEndsTheWait() {
        open()
        nfc.flow.value = NfcAvailability.Disabled
        assertOutcome(R.string.spaces_register_nfc_off, OutcomeAction.NONE)
        assertTrue(nfc.readerWanted)
        nfc.deliver()
        assertTrue(tagIo.attempts.isEmpty())
    }

    @Test
    fun theReaderIsWantedOnlyWhileTheScreenIsShownAndAWaitIsOn() {
        controller.load()
        controller.startRegistering()
        controller.onNameChange("Desk")
        controller.continueRegistration()
        assertFalse(nfc.readerWanted) // screen not shown yet
        controller.onScreenShown()
        assertTrue(nfc.readerWanted)
        controller.onScreenHidden()
        assertFalse(nfc.readerWanted)
        assertEquals(RegistrationUi.None, registration)
        nfc.deliver()
        assertTrue(tagIo.attempts.isEmpty())
    }

    @Test
    fun readerModeIsNeverTurnedOffDuringAFullRegistrationWhileTheScreenIsVisible() {
        var duringWriteWanted: Boolean? = null
        var duringWriteState: RegistrationUi? = null
        tagIo.duringWrite = {
            duringWriteWanted = nfc.readerWanted
            duringWriteState = registration
            nfc.deliver() // a second tag while writing: ignored, only one tag at a time
        }
        open("Desk", 1)
        nfc.deliver()
        assertEquals(RegistrationUi.Writing("Desk"), duringWriteState)
        assertEquals(true, duringWriteWanted)
        assertOutcome(R.string.spaces_saved, OutcomeAction.NONE)
        assertEquals(1, tagIo.attempts.size)
        assertEquals(1, spaces.items.size)
        assertFalse(false in nfc.readerHistory)
        assertTrue(nfc.readerWanted)

        controller.dismissOutcome()
        assertFalse(false in nfc.readerHistory)
        controller.onScreenHidden()
        assertFalse(nfc.readerWanted)
        assertEquals(listOf(true, false), nfc.readerHistory)
    }

    @Test
    fun repeatedRefreshesAndStateUpdatesDoNotToggleTheReader() {
        open()
        val before = nfc.readerHistory.toList()
        repeat(3) { controller.load() }
        nfc.flow.value = NfcAvailability.Available
        controller.checkTimeout()
        controller.onScreenShown()
        assertFalse(false in nfc.readerHistory)
        assertEquals(before, nfc.readerHistory.take(before.size))
        assertEquals(1, nfc.readerHistory.size)
    }

    @Test
    fun aTagWhenNoRegistrationWaitsWritesNothingAndShowsNothing() {
        controller.load()
        controller.onScreenShown()
        assertTrue(nfc.readerWanted)
        nfc.deliver()
        assertTrue(tagIo.attempts.isEmpty())
        assertTrue(tagIo.attempts.isEmpty())
        assertEquals(RegistrationUi.None, registration)
        assertTrue(spaces.items.isEmpty())
    }

    @Test
    fun theFormAndStatesNeverRevealNamesInTheirText() {
        controller.load()
        controller.startRegistering()
        controller.onNameChange("Secret")
        assertFalse("Secret" in ui.form.toString())
        assertFalse("Secret" in RegistrationUi.Waiting("Secret", false).toString())
        assertFalse("Secret" in IntentionOption(1, "Secret").toString())
    }

    @Test
    fun registrationIsNotOfferedWhenNfcIsOff() {
        nfc.flow.value = NfcAvailability.Disabled
        controller.load()
        controller.startRegistering()
        assertEquals(null, ui.form)
    }
}
