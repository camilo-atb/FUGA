package com.fuga.app.intentions

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

/** JVM tests of the Intentions screen state (tasks 6.4, 6.6). The repository is the test fake over the domain rules. */
@OptIn(ExperimentalCoroutinesApi::class)
class IntentionsControllerTest {

    private fun TestScope.controller(repo: FakeIntentionRepository, onCreated: () -> Unit = {}) =
        IntentionsController(repo, backgroundScope as CoroutineScope, onCreated)

    private val IntentionsController.ready get() = state.value.load as IntentionsLoad.Ready

    @Test
    fun startsEmptyAndReady() = runTest(UnconfinedTestDispatcher()) {
        val c = controller(FakeIntentionRepository())
        assertEquals(IntentionsLoad.Ready(emptyList(), emptyList()), c.state.value.load)
    }

    @Test
    fun createSavesTrimmedTextClearsTheFieldAndReportsIt() = runTest(UnconfinedTestDispatcher()) {
        val repo = FakeIntentionRepository()
        var created = 0
        val c = controller(repo) { created++ }
        c.onDraftChange("  Read a chapter  ")
        c.create()
        assertEquals(listOf("Read a chapter"), c.ready.active.map { it.text })
        assertEquals("", c.state.value.draft)
        assertEquals(IntentionNotice.CREATED, c.state.value.notice)
        assertEquals(1, created)
    }

    @Test
    fun emptyTextIsRefusedAndNothingChanges() = runTest(UnconfinedTestDispatcher()) {
        val repo = FakeIntentionRepository()
        var created = 0
        val c = controller(repo) { created++ }
        c.onDraftChange("   ")
        c.create()
        assertEquals(IntentionNotice.TEXT_REQUIRED, c.state.value.notice)
        assertEquals("   ", c.state.value.draft)
        assertTrue(repo.items.isEmpty())
        assertEquals(0, created)
    }

    @Test
    fun tooLongTextIsRefusedAndTheTypedTextStays() = runTest(UnconfinedTestDispatcher()) {
        val repo = FakeIntentionRepository()
        val c = controller(repo)
        val typed = "a".repeat(81)
        c.onDraftChange(typed)
        c.create()
        assertEquals(IntentionNotice.TEXT_TOO_LONG, c.state.value.notice)
        assertEquals(typed, c.state.value.draft)
        assertTrue(repo.items.isEmpty())
    }

    @Test
    fun typingClearsAFieldMessageButNotAStatusMessage() = runTest(UnconfinedTestDispatcher()) {
        val c = controller(FakeIntentionRepository())
        c.create()
        assertEquals(IntentionNotice.TEXT_REQUIRED, c.state.value.notice)
        c.onDraftChange("R")
        assertNull(c.state.value.notice)
        c.onDraftChange("Read")
        c.create()
        c.onDraftChange("x")
        assertEquals(IntentionNotice.CREATED, c.state.value.notice)
    }

    @Test
    fun sixthActiveIsRefusedWithTheLimitMessage() = runTest(UnconfinedTestDispatcher()) {
        val repo = FakeIntentionRepository(listOf("1", "2", "3", "4", "5"))
        val c = controller(repo)
        c.onDraftChange("Six")
        c.create()
        assertEquals(IntentionNotice.ACTIVE_LIMIT_CREATE, c.state.value.notice)
        assertEquals("Six", c.state.value.draft)
        assertEquals(5, c.ready.active.size)
    }

    @Test
    fun archiveAndReactivateMoveTheIntentionBetweenSections() = runTest(UnconfinedTestDispatcher()) {
        val repo = FakeIntentionRepository(listOf("Walk", "Read"))
        val c = controller(repo)
        c.archive(1)
        assertEquals(listOf("Read"), c.ready.active.map { it.text })
        assertEquals(listOf("Walk"), c.ready.archived.map { it.text })
        assertEquals(IntentionNotice.ARCHIVED, c.state.value.notice)
        c.reactivate(1)
        assertEquals(listOf("Walk", "Read"), c.ready.active.map { it.text })
        assertTrue(c.ready.archived.isEmpty())
        assertEquals(IntentionNotice.REACTIVATED, c.state.value.notice)
    }

    @Test
    fun reactivatingAtTheLimitIsRefusedAndKeepsItArchived() = runTest(UnconfinedTestDispatcher()) {
        val repo = FakeIntentionRepository(listOf("1", "2", "3", "4", "5"))
        val c = controller(repo)
        c.archive(1)
        c.onDraftChange("New fifth")
        c.create()
        c.reactivate(1)
        assertEquals(IntentionNotice.ACTIVE_LIMIT_REACTIVATE, c.state.value.notice)
        assertEquals(listOf(1L), c.ready.archived.map { it.id })
        assertEquals(5, c.ready.active.size)
    }

    @Test
    fun deleteAsksFirstAndCancelChangesNothing() = runTest(UnconfinedTestDispatcher()) {
        val repo = FakeIntentionRepository(listOf("Walk"))
        val c = controller(repo)
        val target = c.ready.active.single()
        c.requestDelete(target)
        assertEquals(target, c.state.value.pendingDelete)
        assertEquals(1, repo.items.size) // nothing changed before the confirmation
        c.cancelDelete()
        assertNull(c.state.value.pendingDelete)
        assertEquals(1, repo.items.size)

        c.requestDelete(target)
        c.confirmDelete()
        assertNull(c.state.value.pendingDelete)
        assertTrue(repo.items.isEmpty())
        assertEquals(IntentionNotice.DELETED, c.state.value.notice)
    }

    @Test
    fun aFailedWriteKeepsTheStateAndTheTypedText() = runTest(UnconfinedTestDispatcher()) {
        val repo = FakeIntentionRepository(listOf("Walk"))
        val c = controller(repo)
        repo.failWrites = true
        c.onDraftChange("Read")
        c.create()
        assertEquals(IntentionNotice.NOT_COMPLETED, c.state.value.notice)
        assertEquals("Read", c.state.value.draft)
        c.archive(1)
        c.requestDelete(c.ready.active.single())
        c.confirmDelete()
        assertEquals(IntentionNotice.NOT_COMPLETED, c.state.value.notice)
        assertEquals(listOf("Walk"), c.ready.active.map { it.text })
        assertTrue(c.ready.archived.isEmpty())
    }

    @Test
    fun aMissingIntentionIsReportedAsNotCompleted() = runTest(UnconfinedTestDispatcher()) {
        val c = controller(FakeIntentionRepository())
        c.archive(42)
        assertEquals(IntentionNotice.NOT_COMPLETED, c.state.value.notice)
    }

    @Test
    fun aReadErrorShowsTheErrorStateAndRetryRecovers() = runTest(UnconfinedTestDispatcher()) {
        val repo = FakeIntentionRepository(listOf("Walk")).apply { failReads = true }
        val c = controller(repo)
        assertEquals(IntentionsLoad.Failed, c.state.value.load)
        repo.failReads = false
        c.load()
        assertEquals(listOf("Walk"), c.ready.active.map { it.text })
    }

    @Test
    fun clearNoticeRemovesTheLastMessage() = runTest(UnconfinedTestDispatcher()) {
        val c = controller(FakeIntentionRepository())
        c.create()
        c.clearNotice()
        assertNull(c.state.value.notice)
    }
}
