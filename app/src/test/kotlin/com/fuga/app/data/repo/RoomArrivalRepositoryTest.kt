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
import com.fuga.app.data.db.IntentionEntity
import com.fuga.app.data.db.SpaceEntity
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Arrival store on an in-memory Room database (tasks 9.5, 9.6; requirements 9.4, 9.8, 10.16; DD3, A6). The Invitations are
 * written through the real [RoomInvitationRepository], so the acceptance time is the real `responded_at_ms`.
 */
@RunWith(AndroidJUnit4::class)
class RoomArrivalRepositoryTest {
    private val context: Context = ApplicationProvider.getApplicationContext()
    private lateinit var db: FugaDatabase
    private lateinit var arrivals: RoomArrivalRepository
    private lateinit var invitations: RoomInvitationRepository

    private val minute = 60_000L
    private val t0 = 1_700_000_000_000L

    @Before
    fun setUp() {
        db = Room.inMemoryDatabaseBuilder(context, FugaDatabase::class.java).build()
        arrivals = RoomArrivalRepository(db)
        invitations = RoomInvitationRepository(db)
        runBlocking {
            db.intentions().insert(IntentionEntity(text = "Read", isActive = true)) // id 1
            db.intentions().insert(IntentionEntity(text = "Walk", isActive = true)) // id 2
            db.spaces().insert(SpaceEntity(name = "Desk", tokenHash = ByteArray(32) { 1 }, intentionId = 1)) // id 1
            db.spaces().insert(SpaceEntity(name = "Park", tokenHash = ByteArray(32) { 2 }, intentionId = 2)) // id 2
            db.spaces().insert(SpaceEntity(name = "Hall", tokenHash = ByteArray(32) { 3 }, intentionId = null)) // id 3
        }
    }

    @After
    fun tearDown() = db.close()

    /** An Invitation for [intentionId] that the Person answered with [response] at [atMs]. Returns the record id. */
    private fun invitation(key: String, response: UserResponse, atMs: Long, intentionId: Long = 1, demo: Boolean = false): Long = runBlocking {
        val draft = InvitationDraft(
            sessionKey = SessionKeys.of(key, 1), decidedAtMs = atMs - 1_000, localDay = "2026-06-01", appId = key,
            sessionDurationSeconds = 900, offeredIntentionId = intentionId, demo = demo, sessionStartedAtMs = 1,
        )
        val id = (invitations.commitDecision(draft, LimitsState()) as DecisionCommit.Committed).id
        invitations.respond(id, response, intentionId, atMs) { it }
        id
    }

    private fun accepted(key: String, atMs: Long, intentionId: Long = 1, demo: Boolean = false) =
        invitation(key, UserResponse.ACCEPTED, atMs, intentionId, demo)

    private fun record(spaceId: Long, atMs: Long, demo: Boolean = false) = runBlocking { arrivals.record(spaceId, atMs, demo) }

    private fun linked(commit: ArrivalCommit): Long? = (commit as ArrivalCommit.Recorded).invitationId

    // ---- storing

    @Test
    fun anArrivalWithoutAnInvitationIsStoredAsItsOwnRecordWithSpaceTimeAndDemoFlag() = runBlocking {
        val commit = record(1, t0) as ArrivalCommit.Recorded
        assertNull(commit.invitationId)
        val row = arrivals.observeAll().first().single()
        assertEquals(ArrivalRecord(commit.id, 1, t0, null, false), row)
        assertEquals(true, (record(1, t0 + 10, demo = true) as ArrivalCommit.Recorded).let { arrivals.observeAll().first().first().demo })
    }

    @Test
    fun theArrivalRowHoldsNoTokenHashOrNameColumn() {
        val columns = mutableListOf<String>()
        db.openHelper.readableDatabase.query("PRAGMA table_info(`arrival`)").use { c ->
            while (c.moveToNext()) columns += c.getString(c.getColumnIndexOrThrow("name"))
        }
        assertEquals(listOf("id", "space_id", "arrived_at_ms", "invitation_id", "demo"), columns)
    }

    @Test
    fun listsNewestFirst() = runBlocking {
        record(1, t0)
        record(2, t0 + 2 * minute)
        record(3, t0 + minute)
        assertEquals(listOf(2L, 3L, 1L), arrivals.observeAll().first().map { it.spaceId })
        assertEquals(3, arrivals.count())
    }

    @Test
    fun aSpaceThatNoLongerExistsWritesNothing() = runBlocking {
        assertEquals(ArrivalCommit.SpaceMissing, record(99, t0))
        assertEquals(0, arrivals.count())
    }

    // ---- DD3 link rule through the repository

    @Test
    fun anArrivalWithinSixtyMinutesAfterTheAcceptanceLinksToThatInvitation() {
        val inv = accepted("a", t0)
        assertEquals(inv, linked(record(1, t0 + 30 * minute)))
    }

    @Test
    fun exactlySixtyMinutesLinksAndOneMillisecondLaterIsIndependent() {
        val inv = accepted("a", t0)
        assertEquals(inv, linked(record(1, t0 + 60 * minute)))
        val other = accepted("b", t0 + 5 * minute, intentionId = 2)
        assertNull(linked(record(2, t0 + 5 * minute + 60 * minute + 1)))
        assertEquals(other, linked(record(2, t0 + 5 * minute + 60 * minute - 1)))
    }

    @Test
    fun theMostRecentAcceptedInvitationWinsWhenTwoQualify() {
        accepted("a", t0)
        val newer = accepted("b", t0 + 20 * minute)
        assertEquals(newer, linked(record(1, t0 + 30 * minute)))
    }

    @Test
    fun aSecondArrivalForTheSameInvitationIsIndependent() {
        val inv = accepted("a", t0)
        assertEquals(inv, linked(record(1, t0 + 10 * minute)))
        assertNull(linked(record(1, t0 + 20 * minute)))
        // The unique index is the safety net: one Arrival per Invitation.
        assertEquals(1, runBlocking { arrivals.observeAll().first() }.count { it.invitationId == inv })
    }

    @Test
    fun onlyAnAcceptedInvitationForTheIntentionOfThatSpaceLinks() {
        invitation("n", UserResponse.NOT_NOW, t0)
        invitation("l", UserResponse.LATER, t0)
        invitation("i", UserResponse.IGNORED, t0)
        accepted("other", t0, intentionId = 2)
        assertNull(linked(record(1, t0 + minute))) // Desk is for Intention 1: only not_now, later, ignored and another Intention exist
        assertNull(linked(record(3, t0 + minute))) // a Space with no Intention never links
        // An Invitation still pending (no response) does not link either.
        runBlocking {
            invitations.commitDecision(
                InvitationDraft(SessionKeys.of("p", 1), t0, "2026-06-01", "p", 900, 1, false, 1),
                LimitsState(),
            )
        }
        assertNull(linked(record(1, t0 + 2 * minute)))
    }

    @Test
    fun aDemoInvitationLinksOnlyToADemoArrival() {
        val demoInv = accepted("d", t0, demo = true)
        assertNull(linked(record(1, t0 + minute, demo = false)))
        assertEquals(demoInv, linked(record(1, t0 + 2 * minute, demo = true)))
        val normalInv = accepted("n", t0 + 10 * minute, intentionId = 2)
        assertNull(linked(record(2, t0 + 11 * minute, demo = true)))
        assertEquals(normalInv, linked(record(2, t0 + 12 * minute, demo = false)))
    }

    @Test
    fun anAcceptanceStampedAfterTheArrivalDoesNotLinkWhenTheClockWentBackwards() {
        accepted("a", t0 + 30 * minute)
        assertNull(linked(record(1, t0)))
    }

    // ---- A6

    @Test
    fun deletingASpaceKeepsItsArrivalWithTheTimeAndANullSpace() = runBlocking {
        val inv = accepted("a", t0)
        record(1, t0 + minute)
        record(2, t0 + 2 * minute)
        assertEquals(1, db.spaces().delete(1))
        val rows = arrivals.observeAll().first().sortedBy { it.arrivedAtMs }
        assertEquals(2, rows.size)
        assertNull(rows[0].spaceId)
        assertEquals(t0 + minute, rows[0].arrivedAtMs)
        assertEquals(inv, rows[0].invitationId) // the link to the Invitation stays
        assertEquals(2L, rows[1].spaceId)
    }

    @Test
    fun deletingTheInvitationRecordKeepsTheArrival() = runBlocking {
        val inv = accepted("a", t0)
        record(1, t0 + minute)
        db.openHelper.writableDatabase.execSQL("DELETE FROM invitation_record WHERE id = $inv")
        val row = arrivals.observeAll().first().single()
        assertNull(row.invitationId)
        assertEquals(1L, row.spaceId)
    }

    // ---- 5: an Arrival does not change the limits

    @Test
    fun recordingAnArrivalLeavesTheLimitStateAndTheInvitationRecordsUntouched() = runBlocking {
        val state = LimitsState(dailyCount = 2, dailyDateKey = "2026-06-01", consecutiveRejections = 2, rejectionsDateKey = "2026-06-01", pausedUntilMs = t0 + 5 * minute, lastOfferedIntentionId = 1)
        val inv = accepted("a", t0)
        // Written last, so the stored limit state is the non-trivial one.
        invitations.commitDecision(
            InvitationDraft(SessionKeys.of("z", 1), t0, "2026-06-01", "z", 900, 1, false, 1),
            state,
        )
        val limitsBefore = db.limitState().load()
        val recordsBefore = invitations.observeAll().first()
        assertTrue(limitsBefore != null)
        assertEquals(inv, linked(record(1, t0 + minute))) // linked on purpose: even a linked Arrival changes no counter
        record(1, t0 + 2 * minute)
        record(3, t0 + 3 * minute)
        assertEquals(limitsBefore, db.limitState().load())
        assertEquals(recordsBefore, invitations.observeAll().first())
    }
}
