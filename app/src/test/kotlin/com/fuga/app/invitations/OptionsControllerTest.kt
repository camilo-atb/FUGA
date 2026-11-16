package com.fuga.app.invitations

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import app.fuga.domain.invitation.InvitationDraft
import app.fuga.domain.invitation.InvitationNotificationIds
import app.fuga.domain.invitation.SessionKeys
import app.fuga.domain.model.LimitsState
import app.fuga.domain.model.UserResponse
import com.fuga.app.data.db.FugaDatabase
import com.fuga.app.data.repo.DecisionCommit
import com.fuga.app.data.repo.RoomInvitationRepository
import com.fuga.app.data.repo.RoomLimitStateRepository
import com.fuga.app.intentions.FakeIntentionRepository
import com.fuga.app.monitor.FakeClock
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import java.time.Instant

/** The options screen's state holder (7.5 to 7.7, 7.15) over a real in-memory Room database. */
@RunWith(AndroidJUnit4::class)
class OptionsControllerTest {
    private val context: Context = ApplicationProvider.getApplicationContext()
    private lateinit var db: FugaDatabase
    private lateinit var repo: RoomInvitationRepository
    private lateinit var limitStates: RoomLimitStateRepository
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val noon = Instant.parse("2026-06-01T12:00:00Z").toEpochMilli()
    private val clock = FakeClock(wall = noon)
    private val control = FakeNotificationControl()
    private val intentions = FakeIntentionRepository(listOf("Read", "Walk", "Cook", "Draw", "Sleep")) // ids 1..5
    private lateinit var controller: OptionsController
    private var counter = 0L

    @Before
    fun setUp() {
        db = Room.inMemoryDatabaseBuilder(context, FugaDatabase::class.java).build()
        repo = RoomInvitationRepository(db)
        limitStates = RoomLimitStateRepository(db)
        val responder = InvitationResponder(repo, clock, control)
        controller = OptionsController(repo, intentions, responder, control, scope)
    }

    @After
    fun tearDown() {
        scope.cancel()
        db.close()
    }

    private fun record(offered: Long = 1): Long = runBlocking {
        val start = ++counter * 1_000
        val draft = InvitationDraft(SessionKeys.of("pkg", start), noon - 90_000, "2026-06-01", "pkg", 900, offered, false, start)
        val id = (repo.commitDecision(draft, LimitsState(dailyCount = 1, dailyDateKey = "2026-06-01", lastOfferedIntentionId = offered)) as DecisionCommit.Committed).id
        repo.markPublished(id, InvitationNotificationIds.of(id), noon - 60_000)
        id
    }

    private fun await(what: String = "state", cond: () -> Boolean) {
        val end = System.currentTimeMillis() + 5_000
        while (!cond()) {
            if (System.currentTimeMillis() > end) fail("timed out waiting for $what, state=${controller.state.value}")
            Thread.sleep(10)
        }
    }

    private fun choose() = controller.state.value as OptionsUiState.Choose

    private fun texts(list: List<app.fuga.domain.model.IntentionRef>) = list.map { it.text }

    private fun open(id: Long): OptionsUiState {
        controller.open(id)
        await { controller.state.value !is OptionsUiState.Loading }
        return controller.state.value
    }

    @Test
    fun openShowsUpToThreeActiveIntentionsOfferedFirstAndRemovesTheNotification() {
        val id = record(offered = 4)
        open(id)
        assertEquals(listOf("Draw", "Read", "Walk"), texts(choose().options)) // offered first, then by id, at most 3
        assertNull(choose().others)
        assertEquals(listOf(id), control.cancelled)
        assertEquals(setOf(id), controller.openRecordIds())
    }

    @Test
    fun otherOptionsListsEveryActiveIntentionWithTheOfferedOneFirst() {
        val id = record(offered = 2)
        open(id)
        controller.showOtherOptions()
        await { (controller.state.value as? OptionsUiState.Choose)?.others != null }
        assertEquals(listOf("Walk", "Read", "Cook", "Draw", "Sleep"), texts(choose().others!!))
    }

    @Test
    fun archivedIntentionsAreNeverOffered() = runBlocking {
        intentions.archive(1)
        intentions.archive(3)
        val id = record(offered = 1) // the offered one was archived while pending (7.15)
        open(id)
        assertEquals(listOf("Walk", "Draw", "Sleep"), texts(choose().options))
    }

    @Test
    fun choosingAnIntentionStoresAcceptedWithItsIdResetsTheCounterAndShowsTheCalmConfirmation() = runBlocking {
        db.limitState().upsert(com.fuga.app.data.db.LimitStateEntity(dailyCount = 1, dailyDateKey = "2026-06-01", consecutiveRejections = 2, rejectionsDateKey = "2026-06-01", pausedUntilMs = null, lastOfferedIntentionId = 1))
        val id = record()
        open(id)
        controller.choose(2)
        await { controller.state.value is OptionsUiState.Accepted }
        assertEquals("Walk", (controller.state.value as OptionsUiState.Accepted).text)
        val stored = repo.byId(id)!!
        assertEquals(UserResponse.ACCEPTED, stored.response)
        assertEquals(2L, stored.chosenIntentionId)
        assertEquals(0, limitStates.load().consecutiveRejections)
        assertTrue(controller.openRecordIds().isEmpty())
        controller.choose(3) // a second tap changes nothing
        Thread.sleep(100)
        assertEquals(2L, repo.byId(id)!!.chosenIntentionId)
    }

    @Test
    fun noActiveIntentionClosesTheRecordWithoutARejection() = runBlocking {
        listOf(1L, 2L, 3L, 4L, 5L).forEach { intentions.archive(it) }
        val id = record()
        assertEquals(OptionsUiState.NoIntention, open(id))
        assertEquals(UserResponse.CLOSED_NO_INTENTION, repo.byId(id)!!.response)
        assertEquals(0, limitStates.load().consecutiveRejections)
        assertNull(limitStates.load().pausedUntilMs)
    }

    @Test
    fun theLastIntentionArchivedWhileTheScreenIsOpenClosesTheRecordOnChoose() = runBlocking {
        val id = record()
        open(id)
        listOf(1L, 2L, 3L, 4L, 5L).forEach { intentions.archive(it) }
        controller.choose(1)
        await { controller.state.value == OptionsUiState.NoIntention }
        assertEquals(UserResponse.CLOSED_NO_INTENTION, repo.byId(id)!!.response)
    }

    @Test
    fun anIntentionArchivedWhileTheScreenIsOpenIsRefusedAndTheListRefreshes() = runBlocking {
        val id = record()
        open(id)
        intentions.archive(2)
        controller.choose(2)
        await("refresh") { (controller.state.value as? OptionsUiState.Choose)?.options?.none { it.id == 2L } == true }
        assertNull(repo.byId(id)!!.response)
    }

    @Test
    fun anAlreadyClosedRecordShowsTheClosedMessageAndChangesNothing() = runBlocking {
        val id = record()
        InvitationResponder(repo, clock, control).respond(id, UserResponse.NOT_NOW)
        val before = limitStates.load()
        assertEquals(OptionsUiState.Closed, open(id))
        assertEquals(before, limitStates.load())
        assertEquals(UserResponse.NOT_NOW, repo.byId(id)!!.response)
    }

    @Test
    fun anUnknownRecordShowsTheClosedMessage() {
        assertEquals(OptionsUiState.Closed, open(12_345))
    }

    @Test
    fun laterStoresTheSixtyMinutePauseAndNoRejection() = runBlocking {
        val id = record()
        open(id)
        controller.later()
        await { controller.state.value is OptionsUiState.Dismissed }
        assertEquals(UserResponse.LATER, repo.byId(id)!!.response)
        assertEquals(noon + 60 * 60_000L, limitStates.load().pausedUntilMs)
        assertEquals(0, limitStates.load().consecutiveRejections)
    }

    @Test
    fun notNowStoresARejectionAndIsAlwaysAvailable() = runBlocking {
        val id = record()
        open(id)
        controller.notNow()
        await { controller.state.value is OptionsUiState.Dismissed }
        assertEquals(UserResponse.NOT_NOW, repo.byId(id)!!.response)
        assertEquals(1, limitStates.load().consecutiveRejections)
    }

    @Test
    fun leavingWithoutAnswerKeepsTheRecordPendingAndStopsProtectingIt() = runBlocking {
        val id = record()
        open(id)
        controller.leave()
        assertEquals(OptionsUiState.Idle, controller.state.value)
        assertTrue(controller.openRecordIds().isEmpty())
        assertNull(repo.byId(id)!!.response)
        // The reconciliation then closes it as ignored: the notification is gone and the record is old enough.
        assertEquals(1, InvitationResponder(repo, clock, control).reconcilePending(controller.openRecordIds()))
        assertEquals(UserResponse.IGNORED, repo.byId(id)!!.response)
    }

    @Test
    fun aRecordWhoseScreenIsOpenIsProtectedFromTheReconciliation() = runBlocking {
        val id = record()
        open(id)
        assertEquals(0, InvitationResponder(repo, clock, control).reconcilePending(controller.openRecordIds()))
        assertNull(repo.byId(id)!!.response)
    }
}
