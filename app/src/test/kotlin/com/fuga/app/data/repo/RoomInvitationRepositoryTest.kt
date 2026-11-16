package com.fuga.app.data.repo

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import app.fuga.domain.invitation.InvitationDraft
import app.fuga.domain.invitation.SessionKeys
import app.fuga.domain.model.LimitsState
import app.fuga.domain.model.UserResponse
import com.fuga.app.data.db.FugaDatabase
import kotlinx.coroutines.flow.first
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

/** Room tests of the Invitation record and limit state stores (tasks 3.5, 8.3) on Robolectric with an in-memory database. */
@RunWith(AndroidJUnit4::class)
class RoomInvitationRepositoryTest {
    private val context: Context = ApplicationProvider.getApplicationContext()
    private lateinit var db: FugaDatabase
    private var failInsideTransaction = false
    private lateinit var repo: RoomInvitationRepository
    private lateinit var limits: RoomLimitStateRepository

    @Before
    fun setUp() {
        db = Room.inMemoryDatabaseBuilder(context, FugaDatabase::class.java).build()
        repo = RoomInvitationRepository(db) { if (failInsideTransaction) error("forced failure inside the transaction") }
        limits = RoomLimitStateRepository(db)
    }

    @After
    fun tearDown() = db.close()

    private fun draft(startedAtMs: Long = 1_000, app: String = "pkg.app", demo: Boolean = false) = InvitationDraft(
        sessionKey = SessionKeys.of(app, startedAtMs), decidedAtMs = 5_000, localDay = "2026-06-01", appId = app,
        sessionDurationSeconds = 900, offeredIntentionId = 7, demo = demo, sessionStartedAtMs = startedAtMs,
    )

    private val after = LimitsState(dailyCount = 1, dailyDateKey = "2026-06-01", lastOfferedIntentionId = 7)

    @Test
    fun noLimitRowMeansTheEmptyState() = runBlocking {
        assertEquals(LimitsState(), limits.load())
    }

    @Test
    fun commitWritesAPendingRecordAndTheLimitStateTogether() = runBlocking {
        val commit = repo.commitDecision(draft(), after) as DecisionCommit.Committed
        val record = repo.byId(commit.id)!!
        assertNull(record.response)
        assertNull(record.chosenIntentionId)
        assertNull(record.publishedAtMs)
        assertNull(record.respondedAtMs)
        assertNull(record.notificationId)
        assertEquals(7L, record.offeredIntentionId)
        assertEquals("2026-06-01", record.localDay)
        assertEquals(5_000L, record.decidedAtMs)
        assertEquals(900L, record.sessionDurationSeconds)
        assertFalse(record.demo)
        assertEquals(after, limits.load())
        assertTrue(repo.hasSession(draft().sessionKey))
    }

    @Test
    fun theSessionStartEventTimeIsStoredForTheOfflineDelayMeasurement() = runBlocking {
        val id = (repo.commitDecision(draft(startedAtMs = 1_234), after) as DecisionCommit.Committed).id
        assertEquals(1_234L, repo.byId(id)!!.sessionStartedAtMs)
        repo.markPublished(id, 42, 17_500)
        // Threshold 15 s: reached at 1 234 + 15 000 = 16 234; published at 17 500: 1 266 ms.
        assertEquals(1_266L, com.fuga.app.invitations.publicationDelayMs(repo.byId(id)!!, 15))
    }

    @Test
    fun theDemoFlagIsStored() = runBlocking {
        val id = (repo.commitDecision(draft(demo = true), after) as DecisionCommit.Committed).id
        assertTrue(repo.byId(id)!!.demo)
    }

    @Test
    fun aSecondRecordForTheSameSessionIsRefusedAndWritesNothingMore() = runBlocking {
        repo.commitDecision(draft(), after)
        val other = LimitsState(dailyCount = 2, dailyDateKey = "2026-06-01", lastOfferedIntentionId = 9)
        assertEquals(DecisionCommit.Duplicate, repo.commitDecision(draft(), other))
        assertEquals(1, repo.count())
        assertEquals(after, limits.load()) // the duplicate did not touch the counters
    }

    @Test
    fun aFailureInsideTheTransactionRollsBackBothWrites() = runBlocking {
        failInsideTransaction = true
        try {
            repo.commitDecision(draft(), after)
            fail("must throw")
        } catch (e: IllegalStateException) {
            // expected
        }
        assertEquals(0, repo.count())
        assertFalse(repo.hasSession(draft().sessionKey))
        assertEquals(LimitsState(), limits.load())
        failInsideTransaction = false
        assertTrue(repo.commitDecision(draft(), after) is DecisionCommit.Committed) // the Session can still be recorded
    }

    @Test
    fun publishingMarksTheRecordOnceAndOnlyWhilePending() = runBlocking {
        val id = (repo.commitDecision(draft(), after) as DecisionCommit.Committed).id
        assertTrue(repo.markPublished(id, 42, 6_000))
        assertFalse(repo.markPublished(id, 43, 7_000))
        val record = repo.byId(id)!!
        assertEquals(6_000L, record.publishedAtMs)
        assertEquals(42, record.notificationId)
        assertNull(record.response)
    }

    @Test
    fun onlyTheFirstResponseIsKept() = runBlocking {
        val id = (repo.commitDecision(draft(), after) as DecisionCommit.Committed).id
        assertTrue(repo.finalizeWithoutChoice(id, UserResponse.NOT_DELIVERED, 6_000))
        assertFalse(repo.finalizeWithoutChoice(id, UserResponse.IGNORED, 7_000))
        assertFalse(repo.markPublished(id, 1, 8_000)) // a closed record is never published afterwards
        val record = repo.byId(id)!!
        assertEquals(UserResponse.NOT_DELIVERED, record.response)
        assertEquals(6_000L, record.respondedAtMs)
        assertEquals(after, limits.load()) // closing as not delivered changes no counter
    }

    @Test
    fun everyResponseSurvivesTheStoredFormRoundTrip() {
        for (r in UserResponse.entries) assertEquals(r, responseFromStored(r.toStored()))
        assertNull(responseFromStored(null))
        assertNull(responseFromStored("something_else"))
    }

    @Test
    fun listIsNewestFirst() = runBlocking {
        repo.commitDecision(draft(startedAtMs = 1).copy(decidedAtMs = 100), after)
        repo.commitDecision(draft(startedAtMs = 2).copy(decidedAtMs = 300), after)
        repo.commitDecision(draft(startedAtMs = 3).copy(decidedAtMs = 200), after)
        assertEquals(listOf(300L, 200L, 100L), repo.observeAll().first().map { it.decidedAtMs })
    }

    @Test
    fun theRecordKeepsReferencesOnlyNoIntentionTextAndNoPlainSessionKey() = runBlocking {
        repo.commitDecision(draft(app = "very.private.package"), after)
        val columns = ArrayList<String>()
        db.openHelper.readableDatabase.query("SELECT * FROM invitation_record").use { c ->
            columns += c.columnNames
            assertTrue(c.moveToFirst())
            val key = c.getString(c.getColumnIndexOrThrow("session_key"))
            assertFalse(key.contains("private"))
            assertEquals(64, key.length)
        }
        // Exactly the fields of 10.1 plus the technical columns; no column can hold an Intention text.
        assertEquals(
            listOf(
                "id", "session_key", "decided_at_ms", "local_day", "package_name", "session_duration_seconds",
                "session_started_at_ms", "offered_intention_id", "chosen_intention_id", "response", "demo", "published_at_ms", "responded_at_ms",
                "notification_id",
            ),
            columns,
        )
    }
}
