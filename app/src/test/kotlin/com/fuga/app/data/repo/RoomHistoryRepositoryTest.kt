package com.fuga.app.data.repo

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import app.fuga.domain.history.HistoryApp
import app.fuga.domain.history.HistoryEntry
import app.fuga.domain.history.HistoryIntention
import app.fuga.domain.history.HistoryRatoTime
import app.fuga.domain.history.HistorySpace
import app.fuga.domain.rato.RatoDisplay
import app.fuga.domain.history.RetentionPolicy
import app.fuga.domain.invitation.SessionKeys
import app.fuga.domain.model.UserResponse
import app.fuga.domain.session.OpenSession
import app.fuga.domain.session.TrackerState
import com.fuga.app.data.db.ArrivalEntity
import com.fuga.app.data.db.FugaDatabase
import com.fuga.app.data.db.IntentionEntity
import com.fuga.app.data.db.InvitationRecordEntity
import com.fuga.app.data.db.LimitStateEntity
import com.fuga.app.data.db.MonitorCheckpointEntity
import com.fuga.app.data.db.ObservedAppEntity
import com.fuga.app.data.db.SpaceEntity
import com.fuga.app.monitor.CheckpointCodec
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

/**
 * The History store on an in-memory Room database (tasks 10.1 to 10.6; requirements 10.1, 10.3, 10.7, 10.8, 10.10, 10.11,
 * 10.14, 10.16; A6). Records are written straight through the DAOs so every time and response is controlled.
 */
@RunWith(AndroidJUnit4::class)
class RoomHistoryRepositoryTest {
    private val context: Context = ApplicationProvider.getApplicationContext()
    private lateinit var db: FugaDatabase
    private lateinit var history: RoomHistoryRepository

    private val day = 24L * 60 * 60 * 1000
    private val now = 1_800_000_000_000L

    @Before
    fun setUp() {
        db = Room.inMemoryDatabaseBuilder(context, FugaDatabase::class.java).build()
        history = RoomHistoryRepository(db, RetentionPolicy(90), listCap = 1_000)
        runBlocking {
            db.intentions().insert(IntentionEntity(text = "Read", isActive = true)) // id 1
            db.intentions().insert(IntentionEntity(text = "Walk", isActive = true)) // id 2
            db.spaces().insert(SpaceEntity(name = "Desk", tokenHash = ByteArray(32) { 1 }, intentionId = 1)) // id 1
            db.spaces().insert(SpaceEntity(name = "Park", tokenHash = ByteArray(32) { 2 }, intentionId = 2)) // id 2
            db.observedApps().insertIfAbsent(ObservedAppEntity("pkg.known", "Reader app", 15, null))
        }
    }

    @After
    fun tearDown() = db.close()

    private var keyCounter = 0

    private fun record(
        atMs: Long,
        response: String? = "accepted",
        chosen: Long? = 1,
        pkg: String = "pkg.known",
        demo: Boolean = false,
        sessionKey: String = "key${keyCounter++}",
        published: Boolean = true,
    ): Long = runBlocking {
        db.invitations().insertIfAbsent(
            InvitationRecordEntity(
                sessionKey = sessionKey, decidedAtMs = atMs, localDay = "2026-01-01", packageName = pkg,
                sessionDurationSeconds = 900, sessionStartedAtMs = atMs - 900_000, offeredIntentionId = 1,
                chosenIntentionId = chosen, response = response, demo = demo,
                publishedAtMs = if (published) atMs else null, respondedAtMs = if (response != null) atMs + 1 else null,
                notificationId = null,
            ),
        )
    }

    private fun arrival(atMs: Long, spaceId: Long? = 1, invitationId: Long? = null, demo: Boolean = false): Long =
        runBlocking { db.arrivals().insert(ArrivalEntity(spaceId = spaceId, arrivedAtMs = atMs, invitationId = invitationId, demo = demo)) }

    private fun entries(): List<HistoryEntry> = runBlocking { history.observeEntries().first() }

    private fun kinds(list: List<HistoryEntry>) = list.map { (if (it is HistoryEntry.Arrival) "A" else "I") + it.id }

    // ---- 10.1: one merged list

    @Test
    fun anEmptyDatabaseGivesAnEmptyList() {
        assertEquals(emptyList<HistoryEntry>(), entries())
    }

    @Test
    fun invitationsAndArrivalsAreOneListNewestFirstWithTheirFields() {
        val i1 = record(1_000, "accepted", chosen = 1)
        val i2 = record(3_000, "not_now", chosen = null, demo = true)
        val a1 = arrival(2_000, spaceId = 1, invitationId = i1)
        val a2 = arrival(4_000, spaceId = 2)
        val list = entries()
        assertEquals(listOf("A$a2", "I$i2", "A$a1", "I$i1"), kinds(list))
        val first = list[3] as HistoryEntry.Invitation
        assertEquals(UserResponse.ACCEPTED, first.response)
        assertEquals(HistoryIntention.Present("Read"), first.intention)
        assertEquals(HistoryApp.Known("Reader app"), first.app)
        assertEquals(false, first.demo)
        val second = list[1] as HistoryEntry.Invitation
        assertEquals(UserResponse.NOT_NOW, second.response)
        assertEquals(HistoryIntention.None, second.intention)
        assertEquals(true, second.demo)
        assertEquals(true, (list[2] as HistoryEntry.Arrival).afterInvitation)
        assertEquals(HistorySpace.Named("Desk"), (list[2] as HistoryEntry.Arrival).space)
        assertEquals(false, (list[0] as HistoryEntry.Arrival).afterInvitation)
    }

    @Test
    fun everyResponseHasItsOwnLabelKindAndAPendingRecordIsNotListed() {
        val stored = listOf("accepted", "not_now", "later", "ignored", "not_delivered", "closed_no_intention")
        stored.forEachIndexed { n, s -> record(1_000L + n, s, chosen = null) }
        record(9_000, response = null, chosen = null) // pending: the Invitation has not ended
        val list = entries()
        assertEquals(6, list.size)
        assertEquals(UserResponse.entries.toSet(), list.map { (it as HistoryEntry.Invitation).response }.toSet())
    }

    @Test
    fun anUnknownStoredResponseIsNotInventedIntoALabel() {
        record(1_000, "something_else")
        assertEquals(emptyList<HistoryEntry>(), entries())
    }

    @Test
    fun equalTimestampsHaveAFixedOrderArrivalFirstThenTheHigherId() {
        val i1 = record(5_000)
        val i2 = record(5_000)
        val a1 = arrival(5_000)
        val a2 = arrival(5_000)
        assertEquals(listOf("A$a2", "A$a1", "I$i2", "I$i1"), kinds(entries()))
        // Reading again gives the same list.
        assertEquals(kinds(entries()), kinds(entries()))
    }

    @Test
    fun theListIsCappedToTheNewestEntries() {
        val capped = RoomHistoryRepository(db, RetentionPolicy(90), listCap = 3)
        record(1_000)
        record(2_000)
        arrival(3_000)
        arrival(4_000)
        record(5_000)
        val list = runBlocking { capped.observeEntries().first() }
        assertEquals(listOf(5_000L, 4_000L, 3_000L), list.map { it.atMs })
    }

    @Test
    fun theStoredInstantIsWhatIsListedWhateverTheDeviceZone() {
        record(1_700_000_000_000L)
        arrival(1_700_000_000_000L + 3_600_000)
        val previous = java.util.TimeZone.getDefault()
        try {
            for (zone in listOf("UTC", "Europe/Madrid", "Pacific/Auckland")) {
                java.util.TimeZone.setDefault(java.util.TimeZone.getTimeZone(zone))
                assertEquals(listOf(1_700_000_000_000L + 3_600_000, 1_700_000_000_000L), entries().map { it.atMs })
            }
        } finally {
            java.util.TimeZone.setDefault(previous)
        }
    }

    // ---- the app label

    @Test
    fun anAppThatIsNotKnownShowsNoNameAndADeselectedAppKeepsItsLabel() {
        record(1_000, pkg = "pkg.unknown")
        record(2_000, pkg = "pkg.known")
        runBlocking { db.observedApps().setObserved("pkg.known", false) }
        val list = entries().map { it as HistoryEntry.Invitation }
        assertEquals(HistoryApp.Known("Reader app"), list[0].app)
        assertEquals(HistoryApp.Unknown, list[1].app)
    }

    // ---- 10.14: Intention deleted / archived

    @Test
    fun aDeletedIntentionShowsAsDeletedAndAnArchivedOneKeepsItsText() {
        record(1_000, chosen = 1)
        record(2_000, chosen = 2)
        runBlocking {
            db.intentions().delete(1)
            db.intentions().setActive(2, false)
        }
        val list = entries().map { it as HistoryEntry.Invitation }
        assertEquals(HistoryIntention.Present("Walk"), list[0].intention) // archived: the text stays
        assertEquals(HistoryIntention.Deleted, list[1].intention)
    }

    @Test
    fun aNewIntentionNeverTakesTheIdOfADeletedOne() {
        record(1_000, chosen = 2)
        runBlocking {
            db.intentions().delete(2)
            db.intentions().insert(IntentionEntity(text = "Rest", isActive = true))
        }
        assertEquals(HistoryIntention.Deleted, (entries().single() as HistoryEntry.Invitation).intention)
    }

    // ---- A6: Space removed

    @Test
    fun aDeletedSpaceKeepsItsArrivalWithItsTimeAndShowsSpaceRemovedWithoutChangingOtherEntries() {
        val i1 = record(1_000)
        val a1 = arrival(2_000, spaceId = 1)
        val a2 = arrival(3_000, spaceId = 2)
        val before = entries()
        runBlocking { db.spaces().delete(1) }
        val after = entries()
        assertEquals(before.size, after.size)
        assertEquals(listOf("A$a2", "A$a1", "I$i1"), kinds(after))
        assertEquals(2_000L, after[1].atMs)
        assertEquals(HistorySpace.Removed, (after[1] as HistoryEntry.Arrival).space)
        // Nothing else changed.
        assertEquals(before[0], after[0])
        assertEquals(before[2], after[2])
    }

    @Test
    fun aNewSpaceWithTheSameNameNeverPicksUpTheOldArrival() {
        val old = arrival(1_000, spaceId = 1)
        runBlocking {
            db.spaces().delete(1)
            val newId = db.spaces().insert(SpaceEntity(name = "Desk", tokenHash = ByteArray(32) { 9 }, intentionId = null))
            assertTrue(newId != 1L)
        }
        val fresh = arrival(2_000, spaceId = 3)
        val list = entries()
        assertEquals(listOf("A$fresh", "A$old"), kinds(list))
        assertEquals(HistorySpace.Named("Desk"), (list[0] as HistoryEntry.Arrival).space)
        assertEquals(HistorySpace.Removed, (list[1] as HistoryEntry.Arrival).space)
    }

    // ---- 10.7, 10.10, 10.15: delete all

    private fun limitRow() = LimitStateEntity(
        dailyCount = 3, dailyDateKey = "2026-01-01", consecutiveRejections = 2, rejectionsDateKey = "2026-01-01",
        pausedUntilMs = now + day, lastOfferedIntentionId = 1,
    )

    @Test
    fun deleteAllRemovesEndedRecordsAndArrivalsAndKeepsEverythingElse() {
        val i1 = record(1_000)
        record(2_000, response = null, chosen = null, sessionKey = "pending") // a live Invitation
        arrival(3_000, invitationId = i1)
        arrival(4_000)
        runBlocking { db.limitState().upsert(limitRow()) }

        val result = runBlocking { history.deleteAll() }

        assertEquals(HistoryWrite.Done(3), result)
        assertEquals(emptyList<HistoryEntry>(), entries())
        runBlocking {
            assertEquals(0, db.arrivals().count())
            assertEquals(1, db.invitations().count()) // only the pending one
            assertEquals(2, db.intentions().observeAll().first().size)
            assertEquals(2, db.spaces().count())
            assertNotNull(db.observedApps().anyByPackage("pkg.known"))
            // The daily count, the rejections, the Pause and the last offered Intention are untouched (RN10, 10.7).
            assertEquals(limitRow(), db.limitState().load())
        }
    }

    @Test
    fun deleteAllOnAnEmptyHistoryIsDoneAndRepeatable() {
        assertEquals(HistoryWrite.Done(0), runBlocking { history.deleteAll() })
        assertEquals(HistoryWrite.Done(0), runBlocking { history.deleteAll() })
    }

    @Test
    fun aFailureInsideDeleteAllRollsEverythingBack() {
        val failing = RoomHistoryRepository(db, RetentionPolicy(90), 1_000, beforeCommit = { error("storage failed") })
        record(1_000)
        arrival(2_000)
        assertEquals(HistoryWrite.Failed, runBlocking { failing.deleteAll() })
        assertEquals(2, entries().size)
        runBlocking {
            assertEquals(1, db.invitations().count())
            assertEquals(1, db.arrivals().count())
        }
    }

    // ---- 10.8, 10.10: retention

    @Test
    fun retentionKeepsARecordExactlyAtTheLimitAndDeletesOneMillisecondOlder() {
        val atLimit = record(now - 90 * day)
        val older = record(now - 90 * day - 1)
        val newer = record(now - 90 * day + 1)
        val arrAtLimit = arrival(now - 90 * day)
        arrival(now - 90 * day - 1)

        val result = runBlocking { history.purgeExpired(now) }

        assertEquals(HistoryWrite.Done(2), result)
        val ids = kinds(entries())
        assertTrue("I$older" !in ids)
        assertEquals(setOf("I$atLimit", "I$newer", "A$arrAtLimit"), ids.toSet())
    }

    @Test
    fun retentionIsIdempotentAndLeavesPendingRecordsAndLimitStateAlone() {
        record(now - 200 * day)
        record(now - 200 * day, response = null, chosen = null, sessionKey = "pending-old")
        runBlocking { db.limitState().upsert(limitRow()) }
        assertEquals(HistoryWrite.Done(1), runBlocking { history.purgeExpired(now) })
        assertEquals(HistoryWrite.Done(0), runBlocking { history.purgeExpired(now) })
        runBlocking {
            assertEquals(1, db.invitations().count())
            assertEquals(limitRow(), db.limitState().load())
        }
    }

    @Test
    fun deletingAnOldInvitationKeepsItsArrivalAsAnIndependentOne() {
        val old = record(now - 100 * day)
        val a = arrival(now - 80 * day, invitationId = old) // the arrival is newer than the retention limit
        runBlocking { history.purgeExpired(now) }
        val left = entries().single() as HistoryEntry.Arrival
        assertEquals(a, left.id)
        assertEquals(false, left.afterInvitation) // the link went with the record (ON DELETE SET NULL)
    }

    @Test
    fun aRecordWhoseSessionIsStillOpenIsKeptSoItsSessionKeyCannotBeUsedAgain() {
        val startedAt = now - 100 * day
        val key = SessionKeys.of("pkg.known", startedAt)
        val id = record(now - 100 * day, sessionKey = key)
        val tracker = TrackerState(mapOf("pkg.known" to OpenSession("pkg.known", startedAt, startedAt, false)), startedAt)
        runBlocking {
            db.monitorCheckpoint().upsert(MonitorCheckpointEntity(cursorMs = now, keysAtCursor = "", trackerState = CheckpointCodec.encodeTracker(tracker), heartbeatMs = now))
        }

        assertEquals(HistoryWrite.Done(0), runBlocking { history.purgeExpired(now) })
        // The unique Session key still refuses a second Invitation for the open Session.
        val duplicate = record(now - 100 * day, sessionKey = key)
        assertEquals(-1L, duplicate)
        assertEquals(listOf("I$id"), kinds(entries()))

        // Once the Session is closed (the tracker no longer holds it) the next check removes the record.
        runBlocking {
            db.monitorCheckpoint().upsert(MonitorCheckpointEntity(cursorMs = now, keysAtCursor = "", trackerState = CheckpointCodec.encodeTracker(TrackerState()), heartbeatMs = now))
        }
        assertEquals(HistoryWrite.Done(1), runBlocking { history.purgeExpired(now) })
    }

    @Test
    fun anUnreadableCheckpointProtectsNothingAndStillWorks() {
        record(now - 100 * day)
        runBlocking { db.monitorCheckpoint().upsert(MonitorCheckpointEntity(cursorMs = 0, keysAtCursor = "", trackerState = "garbage", heartbeatMs = null)) }
        assertEquals(HistoryWrite.Done(1), runBlocking { history.purgeExpired(now) })
    }

    @Test
    fun aFailedRetentionKeepsEveryRecord() {
        val failing = RoomHistoryRepository(db, RetentionPolicy(90), 1_000, beforeCommit = { error("storage failed") })
        record(now - 100 * day)
        arrival(now - 100 * day)
        assertEquals(HistoryWrite.Failed, runBlocking { failing.purgeExpired(now) })
        assertEquals(2, entries().size)
        // The next check, with storage working, removes them.
        assertEquals(HistoryWrite.Done(2), runBlocking { history.purgeExpired(now) })
    }

    // ---- 10.11 and 10.17: counts

    @Test
    fun countsComeFromTheRecordsAndNothingIsStoredForSkips() {
        val i1 = record(1_000, "accepted", chosen = 1)
        record(2_000, "not_now", chosen = null)
        record(3_000, "not_delivered", chosen = null, published = false)
        record(4_000, response = null, chosen = null) // pending, published
        arrival(5_000, invitationId = i1)
        arrival(6_000)
        val c = runBlocking { history.counts() }
        assertEquals(4, c.decided)
        assertEquals(3, c.published)
        assertEquals(1, c.byResponse.getValue(UserResponse.ACCEPTED))
        assertEquals(1, c.byResponse.getValue(UserResponse.NOT_NOW))
        assertEquals(1, c.byResponse.getValue(UserResponse.NOT_DELIVERED))
        assertEquals(1, c.withChosenIntention)
        assertEquals(1, c.arrivalsLinkedToInvitations)
        assertEquals(4, runBlocking { db.invitations().count() }) // counting wrote nothing
    }

    // ---- the list follows the database

    @Test
    fun theFlowEmitsAgainWhenARecordIsDeleted() = runBlocking {
        record(1_000)
        assertEquals(1, history.observeEntries().first().size)
        history.deleteAll()
        assertEquals(0, history.observeEntries().first().size)
    }

    // ---- the Rato (task 20.9; D32-N7, N9, N14; requirements 18.14, 18.15, 18.18)

    private fun rato(
        startMs: Long,
        seconds: Long? = 42 * 60L,
        arrivalId: Long? = null,
        spaceId: Long? = null,
        intention: String = "Read",
        space: String? = null,
        unclosed: Boolean = false,
        demo: Boolean = false,
        closed: Boolean = true,
    ): Long = runBlocking {
        db.ratos().insert(
            com.fuga.app.data.db.RatoEntity(
                startedAtMs = startMs,
                endedAtMs = if (closed) startMs + (seconds ?: 0) * 1000 else null,
                durationSeconds = if (closed) seconds else null,
                startedBy = if (arrivalId != null) "NFC" else "MANUAL",
                endedBy = if (!closed) null else if (unclosed) "AUTO_CAP" else "MANUAL",
                unclosed = unclosed,
                intentionId = 1, spaceId = spaceId, arrivalId = arrivalId,
                intentionTextSnapshot = intention, spaceNameSnapshot = space, demo = demo,
            ),
        )
    }

    private fun minutes(n: Int) = HistoryRatoTime.Closed(RatoDisplay.Minutes(n))

    @Test
    fun theArrivalRowGainsTheTimeAndThereIsNoSecondRowForTheRato() {
        val a = arrival(5_000, spaceId = 1)
        rato(5_000, arrivalId = a, spaceId = 1, space = "Desk")
        val list = entries()
        assertEquals(1, list.size)
        val row = list.single() as HistoryEntry.Arrival
        assertEquals(minutes(42), row.rato)
        assertEquals(HistorySpace.Named("Desk"), row.space)
    }

    @Test
    fun anArrivalWithoutARatoHasNoTimeAndAfterAnInvitationIsKept() {
        val i = record(1_000)
        val plain = arrival(2_000, spaceId = 1, invitationId = i)
        val withRato = arrival(9_000, spaceId = 2)
        rato(9_000, seconds = 120, arrivalId = withRato, spaceId = 2, space = "Park")
        val rows = entries().filterIsInstance<HistoryEntry.Arrival>().associateBy { it.id }
        assertEquals(null, rows.getValue(plain).rato)
        assertTrue(rows.getValue(plain).afterInvitation)
        assertEquals(minutes(2), rows.getValue(withRato).rato)
    }

    @Test
    fun aManualRatoIsItsOwnRowWithTheCopiedIntentionAndTheDemoFlag() {
        val id = rato(7_000, seconds = 15 * 60L, demo = true)
        val row = entries().single() as HistoryEntry.RatoEntry
        assertEquals(id, row.id)
        assertEquals(7_000L, row.atMs)
        assertEquals("Read", row.intentionText)
        assertEquals(null, row.spaceName)
        assertEquals(minutes(15), row.time)
        assertTrue(row.demo)
    }

    @Test
    fun aRatoWhoseArrivalWasRemovedIsItsOwnRowAndKeepsTheSpaceName() {
        val a = arrival(5_000, spaceId = 1)
        rato(5_000, arrivalId = a, spaceId = 1, space = "Desk")
        runBlocking { db.arrivals().deleteAll() } // the retention removed the Arrival: the Rato's reference becomes NULL
        val row = entries().single() as HistoryEntry.RatoEntry
        assertEquals("Desk", row.spaceName)
        assertEquals(minutes(42), row.time)
    }

    @Test
    fun anActiveRatoIsNeverListedAloneOrOnItsArrivalRow() {
        rato(3_000, closed = false)
        val a = arrival(4_000, spaceId = 1)
        rato(4_000, arrivalId = a, spaceId = 1, closed = false)
        val list = entries()
        assertEquals(1, list.size)
        assertEquals(null, (list.single() as HistoryEntry.Arrival).rato)
    }

    @Test
    fun underAMinuteIsLessThanOneMinuteAndAnUnclosedRatoIsUnfinishedWithoutTheTwelveHours() {
        rato(1_000, seconds = 59)
        rato(2_000, seconds = 12 * 3600L, unclosed = true)
        val a = arrival(3_000, spaceId = 1)
        rato(3_000, seconds = 12 * 3600L, arrivalId = a, spaceId = 1, space = "Desk", unclosed = true)
        val byAt = entries().associateBy { it.atMs }
        assertEquals(HistoryRatoTime.Closed(RatoDisplay.LessThanOneMinute), (byAt.getValue(1_000) as HistoryEntry.RatoEntry).time)
        assertEquals(HistoryRatoTime.Unfinished, (byAt.getValue(2_000) as HistoryEntry.RatoEntry).time)
        assertEquals(HistoryRatoTime.Unfinished, (byAt.getValue(3_000) as HistoryEntry.Arrival).rato)
    }

    @Test
    fun theCopiesSurviveTheIntentionBeingDeletedAndTheSpaceBeingRemoved() {
        val a = arrival(5_000, spaceId = 1)
        rato(5_000, arrivalId = a, spaceId = 1, space = "Desk", intention = "Read")
        rato(6_000, intention = "Read")
        runBlocking {
            db.spaces().delete(1)
            db.intentions().delete(1)
        }
        val list = entries()
        assertEquals("Read", (list[0] as HistoryEntry.RatoEntry).intentionText) // never "Intention deleted"
        val arrivalRow = list[1] as HistoryEntry.Arrival
        assertEquals(HistorySpace.Removed, arrivalRow.space)
        assertEquals(minutes(42), arrivalRow.rato)
    }

    @Test
    fun theThreeKindsShareOneListNewestFirst() {
        val i = record(1_000)
        val r = rato(2_000)
        val a = arrival(3_000, spaceId = 1)
        assertEquals(listOf("A$a", "R$r", "I$i"), entries().map { (if (it is HistoryEntry.Arrival) "A" else if (it is HistoryEntry.RatoEntry) "R" else "I") + it.id })
    }

    @Test
    fun theListCapAppliesToTheRatoRowsToo() {
        val capped = RoomHistoryRepository(db, RetentionPolicy(90), listCap = 2)
        rato(1_000); rato(2_000); rato(3_000)
        val list = runBlocking { capped.observeEntries().first() }
        assertEquals(listOf(3_000L, 2_000L), list.map { it.atMs })
    }

    @Test
    fun deletingTheHistoryRemovesClosedRatosAndKeepsTheActiveOne() {
        rato(1_000)
        rato(2_000, closed = false)
        runBlocking { history.deleteAll() }
        assertEquals(0, entries().size)
        assertEquals(1, runBlocking { db.ratos().count() })
    }

    @Test
    fun theFlowEmitsAgainWhenARatoEnds() = runBlocking {
        val a = arrival(5_000, spaceId = 1)
        val id = rato(5_000, arrivalId = a, spaceId = 1, closed = false)
        assertEquals(null, (history.observeEntries().first().single() as HistoryEntry.Arrival).rato)
        db.ratos().close(id, 5_000 + 600_000, 600, "MANUAL", false)
        assertEquals(minutes(10), (history.observeEntries().first().single() as HistoryEntry.Arrival).rato)
    }
}
