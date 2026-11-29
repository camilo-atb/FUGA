package com.fuga.app.data.repo

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import app.fuga.domain.history.RetentionPolicy
import app.fuga.domain.model.Clock
import app.fuga.domain.rato.EndRato
import app.fuga.domain.rato.EndRatoResult
import app.fuga.domain.rato.ObserveActiveRato
import app.fuga.domain.rato.RatoEndedBy
import app.fuga.domain.rato.RatoStartedBy
import app.fuga.domain.rato.StartRato
import app.fuga.domain.rato.StartRatoRequest
import app.fuga.domain.rato.StartRatoResult
import com.fuga.app.data.db.ArrivalEntity
import com.fuga.app.data.db.FugaDatabase
import com.fuga.app.data.db.IntentionEntity
import com.fuga.app.data.db.LimitStateEntity
import com.fuga.app.data.db.RatoEntity
import com.fuga.app.data.db.SpaceEntity
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import java.time.ZoneId

/**
 * The Rato store on an in-memory Room database (tasks 20.3 and 20.4; requirements 18.3, 18.7, 18.9, 18.13, 18.19, 10.7, 10.8;
 * D32-N9, N11, N14). The domain use cases run on top of the real repository, with an injected Clock.
 */
@RunWith(AndroidJUnit4::class)
class RoomRatoRepositoryTest {
    private val context: Context = ApplicationProvider.getApplicationContext()
    private lateinit var db: FugaDatabase
    private lateinit var repo: RatoRepository
    private val clock = TestClock(1_800_000_000_000L)
    private val hour = 3_600_000L
    private val day = 24L * hour

    private class TestClock(var wall: Long) : Clock {
        override fun nowWallMs(): Long = wall
        override fun elapsedRealtimeMs(): Long = 0
        override fun zone(): ZoneId = ZoneId.of("UTC")
    }

    @Before
    fun setUp() {
        db = Room.inMemoryDatabaseBuilder(context, FugaDatabase::class.java).build()
        repo = RatoRepository(db)
        runBlocking {
            db.intentions().insert(IntentionEntity(text = "Read", isActive = true)) // id 1
            db.spaces().insert(SpaceEntity(name = "Desk", tokenHash = ByteArray(32) { 1 }, intentionId = 1)) // id 1
            db.spaces().insert(SpaceEntity(name = "Park", tokenHash = ByteArray(32) { 2 }, intentionId = null)) // id 2
        }
    }

    @After
    fun tearDown() = db.close()

    private fun start() = StartRato(repo, clock)
    private fun end() = EndRato(repo, clock)
    private fun manual(demo: Boolean = false) = StartRatoRequest(RatoStartedBy.MANUAL, 1, "Read", demo = demo)

    private fun closedRow(startedAtMs: Long, arrivalId: Long? = null, spaceId: Long? = null) = RatoEntity(
        startedAtMs = startedAtMs, endedAtMs = startedAtMs + 600_000, durationSeconds = 600, startedBy = "MANUAL", endedBy = "MANUAL",
        unclosed = false, intentionId = 1, spaceId = spaceId, arrivalId = arrivalId, intentionTextSnapshot = "Read",
        spaceNameSnapshot = if (spaceId != null) "Desk" else null, demo = false,
    )

    private fun activeRow(startedAtMs: Long) = closedRow(startedAtMs).copy(endedAtMs = null, durationSeconds = null, endedBy = null)

    // ---- One active Rato (18.3)

    @Test
    fun startsAndASecondStartIsRefusedWithoutWriting() = runBlocking {
        val first = (start()(manual()) as StartRatoResult.Started).rato
        assertTrue(first.isActive)
        clock.wall += 1_000
        val second = start()(manual())
        assertTrue(second is StartRatoResult.AlreadyActive && second.active.id == first.id)
        assertEquals(1, repo.count())
    }

    @Test
    fun theDaoReturnsMinusOneWhenARatoIsAlreadyActive() = runBlocking {
        assertTrue(db.ratos().startIfNoneActive(activeRow(1_000)) > 0)
        assertEquals(-1L, db.ratos().startIfNoneActive(activeRow(2_000)))
        assertEquals(1, db.ratos().count())
    }

    @Test
    fun concurrentStartsLeaveExactlyOneActiveRow() {
        val results = runBlocking { (1..8).map { async(Dispatchers.IO) { start()(manual()) } }.awaitAll() }
        assertEquals(1, results.count { it is StartRatoResult.Started })
        assertEquals(7, results.count { it is StartRatoResult.AlreadyActive })
        assertEquals(1, runBlocking { db.ratos().allActive().size })
    }

    // ---- End, duration, source of truth (18.7, 18.9)

    @Test
    fun endStoresTheDurationAndALaterEndFindsNoActiveRato() = runBlocking {
        start()(manual())
        clock.wall += 42 * 60_000L + 30_000
        val ended = (end()(RatoEndedBy.MANUAL) as EndRatoResult.Ended).rato
        assertEquals(42 * 60L + 30, ended.durationSeconds)
        assertEquals(RatoEndedBy.MANUAL, ended.endedBy)
        assertFalse(ended.unclosed)
        assertEquals(EndRatoResult.NoActive, end()(RatoEndedBy.MANUAL))
        assertNull(repo.active())
    }

    @Test
    fun aRatoUnderSixtySecondsIsSavedAndANegativeSpanIsZero() = runBlocking {
        start()(manual())
        clock.wall += 59_000
        assertEquals(59L, (end()(RatoEndedBy.NFC) as EndRatoResult.Ended).rato.durationSeconds)
        clock.wall += 10_000
        start()(manual())
        clock.wall -= 5_000
        assertEquals(0L, (end()(RatoEndedBy.MANUAL) as EndRatoResult.Ended).rato.durationSeconds)
        assertEquals(2, repo.count())
    }

    @Test
    fun theActiveRatoSurvivesANewRepositoryOverTheSameDatabase() = runBlocking {
        val started = (start()(manual(demo = true)) as StartRatoResult.Started).rato
        val reopened = RatoRepository(db) // process death: nothing lives in memory
        val seen = ObserveActiveRato(reopened, clock).current()
        assertEquals(started.id, seen!!.id)
        assertEquals(started.startedAtMs, seen.startedAtMs)
        assertTrue(seen.demo)
        assertEquals(started.id, reopened.observeActive().first()!!.id)
    }

    // ---- 12-hour automatic close (D32-N9)

    @Test
    fun twelveHoursClosesAsAutoCapAndTwelveHoursMinusOneMillisecondDoesNot() = runBlocking {
        val started = (start()(manual()) as StartRatoResult.Started).rato
        clock.wall = started.startedAtMs + 12 * hour - 1
        assertNotNull(ObserveActiveRato(repo, clock).current())
        clock.wall = started.startedAtMs + 12 * hour
        assertNull(ObserveActiveRato(repo, clock).current())
        val row = db.ratos().byId(started.id)!!
        assertEquals("AUTO_CAP", row.endedBy)
        assertTrue(row.unclosed)
        assertEquals(started.startedAtMs + 12 * hour, row.endedAtMs)
        assertEquals(43_200L, row.durationSeconds)
    }

    @Test
    fun aForgottenRatoNeverBlocksANewStart() = runBlocking {
        start()(manual())
        clock.wall += 30 * hour
        assertTrue(start()(manual()) is StartRatoResult.Started)
        assertEquals(1, db.ratos().allActive().size)
        assertEquals(2, repo.count())
    }

    @Test
    fun severalActiveRowsFromACorruptStateAreAllClosedAndTheNewestIsReturned() = runBlocking {
        db.ratos().insert(activeRow(1_000))
        db.ratos().insert(activeRow(2_000))
        val closed = repo.endActive(RatoEndedBy.MANUAL, 5_000)!!
        assertEquals(2_000L, closed.startedAtMs)
        assertTrue(db.ratos().allActive().isEmpty())
    }

    // ---- Snapshots, foreign keys (18.13, D32-N11, D32-N14)

    @Test
    fun deletingTheSpaceOrTheArrivalKeepsTheRatoAndClearsTheReference() = runBlocking {
        val arrivalId = db.arrivals().insert(ArrivalEntity(spaceId = 1, arrivedAtMs = 5_000, invitationId = null, demo = false))
        val r1 = db.ratos().insert(closedRow(10_000, arrivalId = arrivalId, spaceId = 1))
        db.spaces().delete(1)
        assertNull(db.ratos().byId(r1)!!.spaceId)
        assertEquals(arrivalId, db.ratos().byId(r1)!!.arrivalId)
        assertEquals("Desk", db.ratos().byId(r1)!!.spaceNameSnapshot)
        // Deleting the Arrival (History delete or retention) also keeps the Rato.
        db.arrivals().deleteAll()
        assertNull(db.ratos().byId(r1)!!.arrivalId)
        assertEquals(1, db.ratos().count())
    }

    @Test
    fun theIntentionHasNoForeignKeyAndTheSnapshotSurvivesItsDeletion() = runBlocking {
        val id = db.ratos().insert(closedRow(10_000))
        db.intentions().delete(1)
        val row = db.ratos().byId(id)!!
        assertEquals(1L, row.intentionId)
        assertEquals("Read", row.intentionTextSnapshot)
    }

    @Test
    fun anArrivalOffersAtMostOneRato() = runBlocking {
        val arrivalId = db.arrivals().insert(ArrivalEntity(spaceId = 1, arrivedAtMs = 5_000, invitationId = null, demo = false))
        db.ratos().insert(closedRow(10_000, arrivalId = arrivalId))
        assertTrue(runCatching { db.ratos().insert(closedRow(20_000, arrivalId = arrivalId)) }.isFailure)
        db.ratos().insert(closedRow(30_000)) // independent Ratos: many NULL arrival ids are fine
        db.ratos().insert(closedRow(40_000))
        assertEquals(3, db.ratos().count())
    }

    @Test
    fun theSnapshotsAreNeverPartOfToString() {
        assertFalse(closedRow(1, spaceId = 1).toString().contains("Read"))
        assertFalse(closedRow(1, spaceId = 1).toString().contains("Desk"))
    }

    // ---- History cleanup (18.19, 10.7, 10.8)

    private val history get() = RoomHistoryRepository(db, RetentionPolicy(90), listCap = 1_000)

    @Test
    fun deleteAllRemovesClosedRatosKeepsTheActiveOneAndLeavesLimitStateAlone() = runBlocking {
        db.limitState().upsert(LimitStateEntity(1, 3, "2026-06-01", 2, "2026-06-01", 777, 1))
        db.ratos().insert(closedRow(1_000))
        db.ratos().insert(closedRow(2_000))
        val activeId = db.ratos().insert(activeRow(3_000))
        val result = history.deleteAll() as HistoryWrite.Done
        assertEquals(2, result.removed)
        assertEquals(listOf(activeId), db.ratos().allActive().map { it.id })
        assertEquals(1, db.ratos().count())
        assertEquals(LimitStateEntity(1, 3, "2026-06-01", 2, "2026-06-01", 777, 1), db.limitState().load())
    }

    @Test
    fun retentionDeletesClosedRatosStrictlyOlderThan90DaysByStartTime() = runBlocking {
        val now = 1_800_000_000_000L
        val cutoff = now - 90 * day
        val old = db.ratos().insert(closedRow(cutoff - 1))
        val boundary = db.ratos().insert(closedRow(cutoff))
        val recent = db.ratos().insert(closedRow(now - day))
        val oldActive = db.ratos().insert(activeRow(cutoff - 5 * day)) // an old but still active Rato is never purged
        val result = history.purgeExpired(now) as HistoryWrite.Done
        assertEquals(1, result.removed)
        assertNull(db.ratos().byId(old))
        assertNotNull(db.ratos().byId(boundary))
        assertNotNull(db.ratos().byId(recent))
        assertNotNull(db.ratos().byId(oldActive))
    }

    @Test
    fun aFailedDeleteRollsBackTheRatosToo() = runBlocking {
        db.ratos().insert(closedRow(1_000))
        db.ratos().insert(activeRow(2_000))
        val failing = RoomHistoryRepository(db, RetentionPolicy(90), 1_000, beforeCommit = { error("storage failed") })
        assertEquals(HistoryWrite.Failed, failing.deleteAll())
        assertEquals(2, db.ratos().count())
        assertEquals(HistoryWrite.Failed, failing.purgeExpired(1_800_000_000_000L))
        assertEquals(2, db.ratos().count())
    }
}
