package com.fuga.app.data.repo

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import app.fuga.domain.history.RetentionPolicy
import app.fuga.domain.invitation.InvitationDraft
import app.fuga.domain.invitation.SessionKeys
import app.fuga.domain.model.LimitsState
import app.fuga.domain.model.UserResponse
import com.fuga.app.data.db.ArrivalEntity
import com.fuga.app.data.db.DemoLimitStateEntity
import com.fuga.app.data.db.FugaDatabase
import com.fuga.app.data.db.IntentionEntity
import com.fuga.app.data.db.LimitStateEntity
import com.fuga.app.data.db.ObservedAppEntity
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
 * The separate Demo LimitState (owner approval 21 Nov 2026) on an in-memory Room database: each mode reads and writes only its
 * own row, a response follows the record's mode, and "Reset demo limits" clears only the Demo row.
 */
@RunWith(AndroidJUnit4::class)
class DemoLimitsRoomTest {
    private val context: Context = ApplicationProvider.getApplicationContext()
    private lateinit var db: FugaDatabase
    private lateinit var invitations: RoomInvitationRepository
    private lateinit var limits: RoomLimitStateRepository

    private val now = 1_800_000_000_000L
    private val normalRow = LimitStateEntity(1, 3, "2026-11-20", 2, "2026-11-20", now + 5, 1)
    private val demoRow = DemoLimitStateEntity(1, 4, "2026-11-21", 1, "2026-11-21", now + 9, 2)

    @Before
    fun setUp() {
        db = Room.inMemoryDatabaseBuilder(context, FugaDatabase::class.java).build()
        invitations = RoomInvitationRepository(db)
        limits = RoomLimitStateRepository(db)
    }

    @After
    fun tearDown() = db.close()

    private fun draft(key: Int, demo: Boolean) = InvitationDraft(
        sessionKey = SessionKeys.of("pkg.app", key.toLong()), decidedAtMs = now, localDay = "2026-11-21", appId = "pkg.app",
        sessionDurationSeconds = 900, offeredIntentionId = 1, demo = demo, sessionStartedAtMs = key.toLong(),
    )

    private fun state(count: Int) = LimitsState(dailyCount = count, dailyDateKey = "2026-11-21", lastOfferedIntentionId = 1)

    @Test
    fun aDecisionWritesOnlyTheRowOfItsMode() = runBlocking {
        db.limitState().upsert(normalRow)
        invitations.commitDecision(draft(1, demo = true), state(1))
        assertEquals(normalRow, db.limitState().load()) // the normal row is untouched
        assertEquals(1, db.demoLimitState().load()!!.dailyCount)
        invitations.commitDecision(draft(2, demo = false), state(9))
        assertEquals(9, db.limitState().load()!!.dailyCount)
        assertEquals(1, db.demoLimitState().load()!!.dailyCount) // the Demo row is untouched by a normal decision
    }

    @Test
    fun eachModeReadsOnlyItsOwnRowAndTheOtherStaysEmptyUntilWritten() = runBlocking {
        assertEquals(LimitsState(), limits.load(demo = true))
        assertEquals(LimitsState(), limits.load(demo = false))
        invitations.commitDecision(draft(1, demo = true), state(2))
        assertEquals(2, limits.load(demo = true).dailyCount)
        assertEquals(LimitsState(), limits.load(demo = false)) // turning Demo_Mode on never copies counters
        assertNull(db.limitState().load())
    }

    @Test
    fun aResponseChangesTheStateOfTheModeTheInvitationWasDecidedIn() = runBlocking {
        db.limitState().upsert(normalRow)
        val demoId = (invitations.commitDecision(draft(1, demo = true), state(1)) as DecisionCommit.Committed).id
        // Whatever the current mode is, a Demo record's response is applied to the Demo row.
        invitations.respond(demoId, UserResponse.NOT_NOW, null, now) { it.copy(consecutiveRejections = it.consecutiveRejections + 1) }
        assertEquals(1, db.demoLimitState().load()!!.consecutiveRejections)
        assertEquals(normalRow, db.limitState().load())
        val normalId = (invitations.commitDecision(draft(2, demo = false), state(5)) as DecisionCommit.Committed).id
        invitations.respond(normalId, UserResponse.LATER, null, now) { it.copy(pausedUntilMs = now + 3_600_000) }
        assertEquals(now + 3_600_000, db.limitState().load()!!.pausedUntilMs)
        assertNull(db.demoLimitState().load()!!.pausedUntilMs)
    }

    @Test
    fun resetClearsOnlyTheDemoStateAndNothingElse() = runBlocking {
        // Everything the reset must never touch.
        db.intentions().insert(IntentionEntity(text = "Read", isActive = true))
        db.spaces().insert(SpaceEntity(name = "Desk", tokenHash = ByteArray(32) { 1 }, intentionId = 1))
        db.observedApps().insertIfAbsent(ObservedAppEntity("pkg.app", "Feed", 15, 1))
        val id = (invitations.commitDecision(draft(1, demo = true), state(1)) as DecisionCommit.Committed).id
        invitations.respond(id, UserResponse.ACCEPTED, 1, now) { it }
        db.arrivals().insert(ArrivalEntity(spaceId = 1, arrivedAtMs = now, invitationId = id, demo = true))
        db.limitState().upsert(normalRow)
        db.demoLimitState().upsert(demoRow)
        val record = db.invitations().byId(id)
        val intentions = db.intentions().observeAll().first()
        val spaces = db.spaces().observeAll().first().map { it.name to it.tokenHash.toList() to it.intentionId }
        val apps = db.observedApps().observeAll().first()
        val arrivals = db.arrivals().observeAll().first()

        limits.clearDemo()

        assertNull(db.demoLimitState().load())
        assertEquals(LimitsState(), limits.load(demo = true)) // daily count, rejections and Pause are all back to empty
        assertEquals(normalRow, db.limitState().load())
        assertEquals(record, db.invitations().byId(id))
        assertEquals(intentions, db.intentions().observeAll().first())
        assertEquals(spaces, db.spaces().observeAll().first().map { it.name to it.tokenHash.toList() to it.intentionId })
        assertEquals(apps, db.observedApps().observeAll().first())
        assertEquals(arrivals, db.arrivals().observeAll().first())
        assertEquals(1, db.invitations().count())
    }

    @Test
    fun deletingTheHistoryAndTheRetentionNeverResetEitherLimitState() = runBlocking {
        val history = RoomHistoryRepository(db, RetentionPolicy(90), listCap = 1_000)
        val id = (invitations.commitDecision(draft(1, demo = true), state(1)) as DecisionCommit.Committed).id
        invitations.respond(id, UserResponse.NOT_NOW, null, now) { it }
        db.limitState().upsert(normalRow)
        db.demoLimitState().upsert(demoRow)
        history.purgeExpired(now + 200L * 24 * 3_600_000)
        history.deleteAll()
        assertEquals(0, db.invitations().count())
        assertEquals(normalRow, db.limitState().load())
        assertEquals(demoRow, db.demoLimitState().load())
    }

    @Test
    fun resettingAnEmptyDemoStateIsHarmless() = runBlocking {
        db.limitState().upsert(normalRow)
        limits.clearDemo()
        limits.clearDemo()
        assertEquals(normalRow, db.limitState().load())
        assertTrue(limits.load(demo = true) == LimitsState())
    }
}
