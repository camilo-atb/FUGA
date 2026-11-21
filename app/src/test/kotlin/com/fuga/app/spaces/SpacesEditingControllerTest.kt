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
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

/** Editing (rename, Intention, delete) and reading a tag outside a registration, through the controller with fakes. */
@RunWith(AndroidJUnit4::class)
class SpacesEditingControllerTest {
    private val scope = CoroutineScope(Dispatchers.Unconfined)
    private val intentions = FakeIntentionRepository(listOf("Read", "Walk", "Cook"))
    private val spaces = FakeSpaceRepository(intentions)
    private val nfc = FakeNfcSpaceManager(NfcAvailability.Available)
    private val tagIo = FakeTagIo()
    private val codec = NfcTokenCodec()
    private val arrivalRepo = FakeArrivalRepository()
    private val controller = newSpacesController(spaces, intentions, nfc, scope, tagIo, arrivalRepository = arrivalRepo)
    private val ui get() = controller.state.value

    @After
    fun tearDown() = scope.cancel()

    private fun register(name: String, seed: Int, intentionId: Long? = null) =
        runBlocking { spaces.register(name, fakeHash(seed), intentionId) }

    private fun open() {
        controller.load()
        controller.onScreenShown()
    }

    private fun space(id: Long) = spaces.items.first { it.id == id }

    // ---- rename

    @Test
    fun renameSavesTheTrimmedNameAndKeepsTheHash() {
        register("Desk", 1)
        open()
        controller.startRename(1)
        controller.onRenameChange("  Den  ")
        controller.saveRename()
        assertEquals("Den", space(1).name)
        assertArrayEquals(fakeHash(1), space(1).tokenHash)
        assertNull(ui.edit)
        assertEquals(R.string.spaces_renamed, ui.notice!!.resId)
        assertTrue(tagIo.attempts.isEmpty())
        assertEquals(0, tagIo.reads)
    }

    @Test
    fun anEmptyOrTooLongNameIsRefusedAndTheOldNameStays() {
        register("Desk", 1)
        open()
        controller.startRename(1)
        controller.onRenameChange("   ")
        controller.saveRename()
        assertEquals("Desk", space(1).name)
        val first = (ui.edit as SpaceEdit.Rename).error!!
        assertEquals(R.string.spaces_name_required, first.message.resId)
        assertTrue(first.onNameField)
        controller.onRenameChange("a".repeat(51))
        controller.saveRename()
        val second = (ui.edit as SpaceEdit.Rename).error!!
        assertEquals(R.string.spaces_name_too_long, second.message.resId)
        assertEquals(listOf<Any>(50), second.message.args)
        assertEquals("a".repeat(51), (ui.edit as SpaceEdit.Rename).name)
        assertEquals("Desk", space(1).name)
        assertNull(ui.notice)
    }

    @Test
    fun aFailedWriteKeepsTheNameAndSaysTheOperationWasNotCompleted() {
        register("Desk", 1)
        open()
        controller.startRename(1)
        controller.onRenameChange("Den")
        spaces.failWrites = true
        controller.saveRename()
        assertEquals("Desk", space(1).name)
        assertEquals(R.string.spaces_op_failed, (ui.edit as SpaceEdit.Rename).error!!.message.resId)
        assertEquals("Den", (ui.edit as SpaceEdit.Rename).name)
    }

    // ---- Intention

    @Test
    fun linkingAndUnlinkingAnIntentionWritesAtOnceAndKeepsTheHash() {
        register("Desk", 1)
        open()
        controller.startRelink(1)
        controller.chooseIntention(2)
        assertEquals(2L, space(1).intentionId)
        assertEquals(R.string.spaces_intention_set, ui.notice!!.resId)
        assertNull(ui.edit)
        controller.startRelink(1)
        controller.chooseIntention(null)
        assertNull(space(1).intentionId)
        assertEquals(R.string.spaces_intention_removed, ui.notice!!.resId)
        assertArrayEquals(fakeHash(1), space(1).tokenHash)
        assertTrue(tagIo.attempts.isEmpty())
    }

    @Test
    fun anArchivedIntentionIsRefusedAndTheLinkStays() {
        register("Desk", 1, 1)
        runBlocking { intentions.archive(2) }
        open()
        controller.startRelink(1)
        controller.chooseIntention(2)
        assertEquals(1L, space(1).intentionId)
        assertEquals(R.string.spaces_intention_inactive, (ui.edit as SpaceEdit.Relink).error!!.resId)
    }

    @Test
    fun anIntentionThatAlreadyHasASpaceIsRefused() {
        register("Desk", 1, 1)
        register("Garden", 2)
        open()
        controller.startRelink(2)
        controller.chooseIntention(1)
        assertNull(space(2).intentionId)
        assertEquals(1L, space(1).intentionId)
        assertEquals(R.string.spaces_intention_linked, (ui.edit as SpaceEdit.Relink).error!!.resId)
    }

    // ---- delete

    @Test
    fun deleteRemovesTheSpaceAndItsHashAndNeverTouchesTheTag() {
        register("Desk", 1)
        register("Garden", 2)
        open()
        controller.askDelete(1)
        assertTrue(ui.edit is SpaceEdit.ConfirmDelete)
        controller.confirmDelete()
        assertEquals(listOf("Garden"), spaces.items.map { it.name })
        assertNull(runBlocking { spaces.findByHash(fakeHash(1)) })
        assertEquals(R.string.spaces_deleted, ui.notice!!.resId)
        assertTrue(tagIo.attempts.isEmpty())
        assertEquals(0, tagIo.reads)
        // Never restored by itself.
        controller.load()
        assertEquals(listOf("Garden"), (ui.load as SpacesLoad.Ready).spaces.map { it.name })
    }

    @Test
    fun cancellingTheDeleteKeepsTheSpace() {
        register("Desk", 1)
        open()
        controller.askDelete(1)
        controller.cancelEdit()
        assertEquals(1, spaces.items.size)
        assertNull(ui.edit)
    }

    @Test
    fun aFailedDeleteKeepsTheSpaceAndSaysSo() {
        register("Desk", 1)
        open()
        controller.askDelete(1)
        spaces.failWrites = true
        controller.confirmDelete()
        assertEquals(1, spaces.items.size)
        assertEquals(R.string.spaces_op_failed, ui.notice!!.resId)
    }

    @Test
    fun deletingFreesTheSlotAtTheLimit() {
        repeat(5) { register("S$it", it + 1) }
        open()
        controller.startRegistering()
        assertEquals(R.string.spaces_limit_reached, ui.limitMessage!!.resId)
        controller.askDelete(1)
        controller.confirmDelete()
        assertNull(ui.limitMessage)
        controller.startRegistering()
        assertTrue(ui.form != null)
    }

    // ---- limit

    @Test
    fun atTheLimitPressingRegisterShowsTheMessageAndOpensNothing() {
        repeat(5) { register("S$it", it + 1) }
        open()
        controller.startRegistering()
        assertNull(ui.form)
        assertEquals(RegistrationUi.None, ui.registration)
        assertEquals(listOf<Any>(5), ui.limitMessage!!.args)
        assertEquals(5, spaces.items.size)
        assertTrue(tagIo.attempts.isEmpty())
    }

    // ---- reading outside a registration

    private val knownValue = ByteArray(16) { (it + 40).toByte() }

    private fun registerKnown() = runBlocking { spaces.register("Desk", codec.hash(knownValue), null) }

    private fun readWith(existing: ExistingTag) {
        tagIo.existing = existing
        nfc.deliver()
    }

    @Test
    fun aTagOfAStoredSpaceIsRecognizedWithItsNameAndNothingChanges() {
        registerKnown()
        open()
        val before = spaces.items
        readWith(ExistingTag.Fuga(knownValue.copyOf()))
        // A Recognized read is not a read result card: it records an Arrival and shows the short confirmation.
        assertNull(ui.readResult)
        assertEquals(R.string.spaces_arrival_noted, ui.arrivalNotice!!.resId)
        assertEquals(listOf<Any>("Desk"), ui.arrivalNotice!!.args)
        assertEquals(1, arrivalRepo.recorded.size)
        assertEquals(before, spaces.items)
        assertTrue(tagIo.attempts.isEmpty())
    }

    @Test
    fun aFugaTagWithoutAStoredHashIsUnregistered() {
        registerKnown()
        open()
        readWith(ExistingTag.Fuga(ByteArray(16) { 99 }))
        assertEquals(R.string.spaces_read_unregistered, ui.readResult!!.resId)
        assertEquals(1, spaces.items.size)
        assertTrue(tagIo.attempts.isEmpty())
    }

    @Test
    fun aDeletedSpacesTagReadsAsUnregistered() {
        registerKnown()
        open()
        controller.askDelete(1)
        controller.confirmDelete()
        readWith(ExistingTag.Fuga(knownValue.copyOf()))
        assertEquals(R.string.spaces_read_unregistered, ui.readResult!!.resId)
    }

    @Test
    fun aCompleteReadThatIsNotFugaIsInvalidFormat() {
        open()
        readWith(ExistingTag.Foreign)
        assertEquals(R.string.spaces_read_invalid, ui.readResult!!.resId)
        readWith(ExistingTag.Incompatible)
        assertEquals(R.string.spaces_read_invalid, ui.readResult!!.resId)
    }

    @Test
    fun anIncompleteOrEmptyReadAsksToHoldStillAndIsNeverInvalidFormat() {
        open()
        readWith(ExistingTag.Incomplete)
        assertEquals(R.string.spaces_read_incomplete, ui.readResult!!.resId)
        readWith(ExistingTag.Blank)
        assertEquals(R.string.spaces_read_incomplete, ui.readResult!!.resId)
        assertTrue(tagIo.attempts.isEmpty())
    }

    @Test
    fun aStorageErrorWhileCheckingSaysTheTagCouldNotBeChecked() {
        open()
        spaces.failReads = true
        readWith(ExistingTag.Fuga(knownValue.copyOf()))
        assertEquals(R.string.spaces_read_unchecked, ui.readResult!!.resId)
    }

    @Test
    fun theResultIsClearedWhenTheScreenIsLeftOrClosed() {
        open()
        readWith(ExistingTag.Foreign)
        controller.dismissReadResult()
        assertNull(ui.readResult)
        readWith(ExistingTag.Foreign)
        controller.onScreenHidden()
        assertNull(ui.readResult)
    }

    @Test
    fun aScreenDisposedByADestroyedActivityKeepsTheReadResultAndASecondScreenKeepsEverything() {
        register("Desk", 1)
        open()
        controller.onLaunchMessage(codec.buildRecord(ByteArray(16) { 9 }))
        assertEquals(R.string.spaces_read_unregistered, ui.readResult!!.resId)
        // A second composition (a second Activity instance) appears; the first one is disposed: nothing changes.
        controller.onScreenShown()
        controller.onScreenHidden()
        assertEquals(R.string.spaces_read_unregistered, ui.readResult!!.resId)
        // The last screen is disposed because its Activity is going away: the result stays for the next instance.
        controller.onScreenHidden(activityGoingAway = true)
        assertEquals(R.string.spaces_read_unregistered, ui.readResult!!.resId)
        // Leaving the screen on purpose still clears it.
        controller.onScreenShown()
        controller.onScreenHidden()
        assertNull(ui.readResult)
    }

    @Test
    fun theNoticeOfAnEditNamesTheEditedSpaceAndTheDeleteNoticeNamesNone() {
        register("Desk", 1)
        register("Den", 2)
        open()
        controller.startRename(1)
        controller.onRenameChange("Study")
        controller.saveRename()
        assertEquals(1L, ui.noticeSpaceId)
        controller.startRelink(2)
        controller.chooseIntention(null)
        assertEquals(2L, ui.noticeSpaceId)
        assertEquals(R.string.spaces_intention_removed, ui.notice!!.resId)
        controller.askDelete(2)
        controller.confirmDelete()
        assertEquals(R.string.spaces_deleted, ui.notice!!.resId)
        assertNull(ui.noticeSpaceId)
    }

    @Test
    fun aLaterLaunchMessageReplacesTheEarlierResult() {
        register("Desk", 1)
        open()
        controller.onLaunchMessage(null)
        controller.onLaunchMessage(codec.buildRecord(ByteArray(16) { 9 }))
        assertEquals(R.string.spaces_read_unregistered, ui.readResult!!.resId)
    }

    @Test
    fun aTagDuringAWaitingRegistrationStillRegistersAndShowsNoReadResult() {
        open()
        controller.startRegistering()
        controller.onNameChange("Desk")
        controller.continueRegistration()
        nfc.deliver()
        assertEquals(1, spaces.items.size)
        assertNull(ui.readResult)
    }

    @Test
    fun aLaunchMessageIsClassifiedLikeAReadAndWritesNothing() {
        registerKnown()
        open()
        controller.onLaunchMessage(codec.buildRecord(knownValue))
        assertEquals(R.string.spaces_arrival_noted, ui.arrivalNotice!!.resId)
        controller.onLaunchMessage(codec.buildRecord(ByteArray(16) { 7 }))
        assertEquals(R.string.spaces_read_unregistered, ui.readResult!!.resId)
        // Another kind of result replaces the confirmation, and records no Arrival.
        assertNull(ui.arrivalNotice)
        assertEquals(1, arrivalRepo.recorded.size)
        controller.onLaunchMessage(byteArrayOf(0xD1.toByte(), 0x01, 0x03, 0x54, 0x02, 0x65, 0x6E))
        assertEquals(R.string.spaces_read_invalid, ui.readResult!!.resId)
        controller.onLaunchMessage(null)
        assertEquals(R.string.spaces_read_incomplete, ui.readResult!!.resId)
        assertEquals(1, spaces.items.size)
        assertEquals(0, tagIo.reads)
        assertTrue(tagIo.attempts.isEmpty())
    }
}
