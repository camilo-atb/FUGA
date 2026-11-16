package com.fuga.app.invitations

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import app.fuga.domain.invitation.InvitationDraft
import app.fuga.domain.invitation.InvitationNotificationIds
import app.fuga.domain.invitation.SessionKeys
import app.fuga.domain.limits.LimitsPolicy
import app.fuga.domain.model.LimitsSettings
import app.fuga.domain.model.LimitsState
import app.fuga.domain.model.SkipReason
import app.fuga.domain.model.UserResponse
import com.fuga.app.data.db.FugaDatabase
import com.fuga.app.data.repo.DecisionCommit
import com.fuga.app.data.repo.ResponseCommit
import com.fuga.app.data.repo.RoomInvitationRepository
import com.fuga.app.data.repo.RoomLimitStateRepository
import com.fuga.app.monitor.FakeClock
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import java.time.Instant
import java.time.ZoneId
import kotlin.random.Random

/** Records what the notification side was asked to do. */
class FakeNotificationControl : InvitationNotificationControl {
    val cancelled = ArrayList<Long>()
    var active: Set<Int> = emptySet()
    override fun cancel(recordId: Long) {
        cancelled += recordId
    }

    override fun activeNotificationIds(): Set<Int> = active
}

/**
 * Every response in ONE transaction with the limit state (DD5), only the first kept, the exact limit effects of 7.9 to
 * 7.12 and 8.5 to 8.8, and the reconciliation (7.17, 7.18) on a real in-memory Room database.
 */
@RunWith(AndroidJUnit4::class)
class InvitationResponderTest {
    private val context: Context = ApplicationProvider.getApplicationContext()
    private lateinit var db: FugaDatabase
    private lateinit var repo: RoomInvitationRepository
    private lateinit var limitStates: RoomLimitStateRepository
    private var failInsideTransaction = false
    private val noon = Instant.parse("2026-06-01T12:00:00Z").toEpochMilli()
    private val clock = FakeClock(wall = noon)
    private val control = FakeNotificationControl()
    private lateinit var responder: InvitationResponder
    private val policy = LimitsPolicy()
    private val zone = ZoneId.of("UTC")

    @Before
    fun setUp() {
        db = Room.inMemoryDatabaseBuilder(context, FugaDatabase::class.java).build()
        repo = RoomInvitationRepository(db) { if (failInsideTransaction) error("forced failure inside the transaction") }
        limitStates = RoomLimitStateRepository(db)
        responder = InvitationResponder(repo, clock, control)
    }

    @After
    fun tearDown() = db.close()

    private var counter = 0L

    private suspend fun pending(published: Boolean = true, publishedAt: Long = noon - 60_000): Long {
        val start = ++counter * 1_000
        val draft = InvitationDraft(
            SessionKeys.of("pkg.app", start), noon - 120_000, "2026-06-01", "pkg.app", 900, offeredIntentionId = 1, demo = false,
            sessionStartedAtMs = start,
        )
        val id = (repo.commitDecision(draft, limitStates.load().copy(dailyCount = 1, dailyDateKey = "2026-06-01")) as DecisionCommit.Committed).id
        if (published) repo.markPublished(id, InvitationNotificationIds.of(id), publishedAt)
        return id
    }

    private suspend fun seed(state: LimitsState) {
        db.limitState().upsert(
            com.fuga.app.data.db.LimitStateEntity(
                dailyCount = state.dailyCount, dailyDateKey = state.dailyDateKey, consecutiveRejections = state.consecutiveRejections,
                rejectionsDateKey = state.rejectionsDateKey, pausedUntilMs = state.pausedUntilMs, lastOfferedIntentionId = state.lastOfferedIntentionId,
            ),
        )
    }

    // --- what each response does (table in the B2b report) ---

    @Test
    fun laterSetsAPauseOfExactly60MinutesAndCountsNoRejection() = runBlocking {
        seed(LimitsState(dailyCount = 1, dailyDateKey = "2026-06-01", consecutiveRejections = 2, rejectionsDateKey = "2026-06-01"))
        val id = pending()
        assertEquals(ResponseCommit.Applied, responder.respond(id, UserResponse.LATER))
        val state = limitStates.load()
        assertEquals(noon + 60 * 60_000L, state.pausedUntilMs)
        assertEquals(2, state.consecutiveRejections) // neither added nor reset
        assertEquals(UserResponse.LATER, repo.byId(id)!!.response)
        assertEquals(noon, repo.byId(id)!!.respondedAtMs)
        assertEquals(listOf(id), control.cancelled)
    }

    @Test
    fun laterNeverShortensALongerPause() = runBlocking {
        seed(LimitsState(pausedUntilMs = noon + 3 * 60 * 60_000L))
        responder.respond(pending(), UserResponse.LATER)
        assertEquals(noon + 3 * 60 * 60_000L, limitStates.load().pausedUntilMs)
    }

    @Test
    fun notNowCountsOneRejectionAndSetsNoPause() = runBlocking {
        val id = pending()
        assertEquals(ResponseCommit.Applied, responder.respond(id, UserResponse.NOT_NOW))
        val state = limitStates.load()
        assertEquals(1, state.consecutiveRejections)
        assertEquals("2026-06-01", state.rejectionsDateKey)
        assertNull(state.pausedUntilMs)
        assertEquals(UserResponse.NOT_NOW, repo.byId(id)!!.response)
    }

    @Test
    fun ignoredCountsOneRejectionLikeNotNow() = runBlocking {
        val id = pending()
        responder.respond(id, UserResponse.IGNORED)
        assertEquals(1, limitStates.load().consecutiveRejections)
        assertNull(limitStates.load().pausedUntilMs)
        assertEquals(UserResponse.IGNORED, repo.byId(id)!!.response)
    }

    @Test
    fun threeRejectionsOnTheSameDaySpaceTheInvitationsUntilTomorrow() = runBlocking {
        repeat(3) { responder.respond(pending(), if (it == 1) UserResponse.IGNORED else UserResponse.NOT_NOW) }
        val state = limitStates.load()
        assertEquals(3, state.consecutiveRejections)
        assertEquals(SkipReason.REJECTION_SPACING, policy.firstBlock(state, LimitsSettings(), noon + 1, zone, false))
        // Tomorrow the counter is stale and nothing blocks.
        assertNull(policy.firstBlock(state, LimitsSettings(), noon + 24 * 3_600_000L, zone, false))
    }

    @Test
    fun anAcceptedChoiceStoresTheChosenIntentionAndResetsTheRejectionCounter() = runBlocking {
        responder.respond(pending(), UserResponse.NOT_NOW)
        responder.respond(pending(), UserResponse.NOT_NOW)
        val id = pending()
        responder.respond(id, UserResponse.ACCEPTED, chosenIntentionId = 9)
        val record = repo.byId(id)!!
        assertEquals(UserResponse.ACCEPTED, record.response)
        assertEquals(9L, record.chosenIntentionId)
        assertEquals(0, limitStates.load().consecutiveRejections)
    }

    @Test
    fun closedNoIntentionAndNotDeliveredChangeNoCounterAndNoPause() = runBlocking {
        val before = LimitsState(dailyCount = 1, dailyDateKey = "2026-06-01", consecutiveRejections = 2, rejectionsDateKey = "2026-06-01")
        seed(before)
        responder.respond(pending(), UserResponse.CLOSED_NO_INTENTION)
        assertEquals(before, limitStates.load())
        responder.respond(pending(), UserResponse.NOT_DELIVERED)
        assertEquals(before, limitStates.load())
    }

    // --- first response wins, one transaction ---

    @Test
    fun aSecondResponseChangesNothingNotEvenTheLimitState() = runBlocking {
        val id = pending()
        assertEquals(ResponseCommit.Applied, responder.respond(id, UserResponse.NOT_NOW))
        val stateAfterFirst = limitStates.load()
        val record = repo.byId(id)!!
        for (r in listOf(UserResponse.LATER, UserResponse.IGNORED, UserResponse.ACCEPTED)) {
            clock.wall += 5_000
            assertEquals(ResponseCommit.AlreadyClosed, responder.respond(id, r, chosenIntentionId = 4))
        }
        assertEquals(record, repo.byId(id)) // response, chosen id and responded time all unchanged
        assertEquals(stateAfterFirst, limitStates.load())
    }

    @Test
    fun anUnknownRecordIsNotFoundAndWritesNothing() = runBlocking {
        assertEquals(ResponseCommit.NotFound, responder.respond(999, UserResponse.NOT_NOW))
        assertEquals(LimitsState(), limitStates.load())
    }

    @Test
    fun aFailureInsideTheTransactionRollsBackTheRecordAndTheLimitStateTogether() = runBlocking {
        val id = pending()
        val before = limitStates.load()
        failInsideTransaction = true
        try {
            responder.respond(id, UserResponse.NOT_NOW)
            fail("must throw")
        } catch (e: IllegalStateException) {
            // expected
        }
        assertNull(repo.byId(id)!!.response)
        assertNull(repo.byId(id)!!.respondedAtMs)
        assertEquals(before, limitStates.load())
        assertTrue(control.cancelled.isEmpty()) // the notification stays when nothing was stored
        failInsideTransaction = false
        assertEquals(ResponseCommit.Applied, responder.respond(id, UserResponse.NOT_NOW))
        assertEquals(1, limitStates.load().consecutiveRejections)
    }

    // Feature: fuga-mvp, Properties 8 and 9 end to end: responses stored through the repository follow LimitsPolicy.
    // **Validates: Requirements 7.9, 7.10, 7.11, 8.5, 8.7, 8.8**
    @Test
    fun property_anySequenceOfResponsesKeepsOnlyTheFirstPerRecordAndFollowsTheLimitsPolicy() = runBlocking {
        val all = UserResponse.entries
        repeat(120) { iteration ->
            val r = Random(iteration)
            clock.wall = noon + r.nextLong(0, 5) * 24 * 3_600_000L + r.nextLong(0, 80_000_000L)
            val ids = (1..r.nextInt(1, 6)).map { pending() }
            var model = limitStates.load()
            val closed = HashSet<Long>()
            repeat(r.nextInt(1, 10)) {
                val id = ids[r.nextInt(ids.size)]
                val response = all[r.nextInt(all.size)]
                clock.wall += r.nextLong(0, 3_000_000L)
                val result = responder.respond(id, response, if (response == UserResponse.ACCEPTED) 5L else null)
                if (closed.add(id)) {
                    assertEquals(ResponseCommit.Applied, result)
                    model = policy.onResponse(model, response, clock.wall, zone, LimitsSettings())
                } else {
                    assertEquals(ResponseCommit.AlreadyClosed, result)
                }
                assertEquals(model, limitStates.load())
            }
        }
    }

    // --- reconciliation (7.17, 7.18) ---

    @Test
    fun reconcileClosesOnlyRecordsWhoseNotificationIsGone() = runBlocking {
        val gone = pending()
        val showing = pending()
        control.active = setOf(InvitationNotificationIds.of(showing))
        assertEquals(1, responder.reconcilePending())
        assertEquals(UserResponse.IGNORED, repo.byId(gone)!!.response)
        assertNull(repo.byId(showing)!!.response)
        assertEquals(1, limitStates.load().consecutiveRejections) // counted as a Rejection (8.7)
    }

    @Test
    fun reconcileIgnoresIdsFugaDidNotPostAndNeverTouchesAShowingRecord() = runBlocking {
        val showing = pending()
        control.active = setOf(0, 1, 77, InvitationNotificationIds.of(showing))
        assertEquals(0, responder.reconcilePending())
        assertNull(repo.byId(showing)!!.response)
        assertEquals(LimitsState(dailyCount = 1, dailyDateKey = "2026-06-01"), limitStates.load())
    }

    @Test
    fun reconcileLeavesUnpublishedOrphansRespondedRecordsProtectedRecordsAndVeryRecentOnesAlone() = runBlocking {
        val orphan = pending(published = false)
        val answered = pending().also { responder.respond(it, UserResponse.LATER) }
        val protectedId = pending()
        val recent = pending(publishedAt = noon - 1_000)
        val rejectionsBefore = limitStates.load().consecutiveRejections
        assertEquals(0, responder.reconcilePending(protectedRecordIds = setOf(protectedId)))
        assertNull(repo.byId(orphan)!!.response)
        assertEquals(UserResponse.LATER, repo.byId(answered)!!.response)
        assertNull(repo.byId(protectedId)!!.response)
        assertNull(repo.byId(recent)!!.response)
        assertEquals(rejectionsBefore, limitStates.load().consecutiveRejections)
    }

    @Test
    fun reconcileTwiceClosesEachRecordOnce() = runBlocking {
        pending()
        assertEquals(1, responder.reconcilePending())
        assertEquals(0, responder.reconcilePending())
        assertEquals(1, limitStates.load().consecutiveRejections)
    }

    @Test
    fun anExpiryThatFiresTheDeleteIntentAfterAnAnswerChangesNothing() = runBlocking {
        val id = pending()
        responder.respond(id, UserResponse.ACCEPTED, 3)
        val state = limitStates.load()
        ActionReceiver.handle(responder, id, UserResponse.IGNORED)
        assertEquals(UserResponse.ACCEPTED, repo.byId(id)!!.response)
        assertEquals(state, limitStates.load())
    }

    @Test
    fun theReceiverHandlerSwallowsAStorageErrorAndLeavesTheRecordPending() = runBlocking {
        val id = pending()
        failInsideTransaction = true
        ActionReceiver.handle(responder, id, UserResponse.NOT_NOW) // must not throw
        failInsideTransaction = false
        assertNull(repo.byId(id)!!.response)
        assertFalse(control.cancelled.contains(id))
    }
}
