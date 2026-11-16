package com.fuga.app.monitor

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import app.fuga.domain.model.PollingConfig
import app.fuga.domain.model.SessionPolicy
import app.fuga.domain.model.UsageSignal
import app.fuga.domain.session.CursorState
import app.fuga.domain.session.EventKey
import app.fuga.domain.session.OpenSession
import app.fuga.domain.session.SessionTracker
import app.fuga.domain.session.TickScheduler
import app.fuga.domain.session.TrackerState
import com.fuga.app.data.db.FugaDatabase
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

/** Room tests of the checkpoint store (3.2, 7.3, 7.10) on Robolectric with an in-memory database. */
@RunWith(AndroidJUnit4::class)
class RoomMonitorCheckpointStoreTest {
    private val context: Context = ApplicationProvider.getApplicationContext()
    private lateinit var db: FugaDatabase
    private var failInsideTransaction = false
    private lateinit var store: RoomMonitorCheckpointStore

    @Before
    fun setUp() {
        db = Room.inMemoryDatabaseBuilder(context, FugaDatabase::class.java).build()
        store = RoomMonitorCheckpointStore(db) { if (failInsideTransaction) error("forced failure inside the transaction") }
    }

    @After
    fun tearDown() = db.close()

    private fun checkpoint(cursor: Long, heartbeat: Long?, appId: String = "obs.one") = MonitorCheckpoint(
        CursorState(cursor, setOf(EventKey.of(UsageSignal.foreground(cursor, appId, "Cls")), EventKey.of(UsageSignal.screenInteractive(cursor)))),
        TrackerState(mapOf(appId to OpenSession(appId, cursor - 5, cursor - 1, true)), cursor),
        heartbeat,
    )

    @Test
    fun noRowMeansFirstRun() = runBlocking {
        assertNull(store.load())
        assertNull(store.readHeartbeat())
    }

    @Test
    fun roundTripKeepsCursorKeysTrackerAndHeartbeat() = runBlocking {
        val cp = checkpoint(10_000, 10_500)
        store.save(cp)
        assertEquals(cp, store.load())
        assertEquals(10_500L, store.readHeartbeat())
    }

    @Test
    fun saveReplacesTheSingleRow() = runBlocking {
        store.save(checkpoint(1_000, 1_000))
        store.save(checkpoint(2_000, 2_000))
        assertEquals(checkpoint(2_000, 2_000), store.load())
        db.openHelper.readableDatabase.query("SELECT COUNT(*) FROM monitor_checkpoint").use {
            it.moveToFirst()
            assertEquals(1, it.getInt(0))
        }
    }

    @Test
    fun aFailureInsideTheTransactionRollsBackCursorTrackerAndHeartbeatTogether() = runBlocking {
        val first = checkpoint(1_000, 1_000)
        store.save(first)
        failInsideTransaction = true
        try {
            store.save(checkpoint(9_000, 9_000, appId = "obs.two"))
            fail("the save must fail")
        } catch (_: IllegalStateException) {
            // expected
        }
        failInsideTransaction = false
        assertEquals(first, store.load()) // nothing of the failed save is visible
        assertEquals(1_000L, store.readHeartbeat())
    }

    @Test
    fun aRowThatCannotBeDecodedReadsAsNoCheckpoint() = runBlocking {
        db.openHelper.writableDatabase.execSQL(
            "INSERT INTO monitor_checkpoint (id, cursor_ms, keys_at_cursor, tracker_state, heartbeat_ms) VALUES (1, 5, '', 'garbage', 7)",
        )
        assertNull(store.load())
    }

    @Test
    fun theRowTextNeverShowsInToString() = runBlocking {
        store.save(checkpoint(1_000, 1_000, appId = "obs.secretish"))
        val entity = db.monitorCheckpoint().load()!!
        assertFalse(entity.toString().contains("obs.secretish"))
    }

    // --- end to end: nothing of a non-observed app can be written ---

    @Test
    fun theLoopStoresOnlyObservedIdsAndDigestsNeverNonObservedPackagesOrClasses() = runBlocking {
        val secret: String = "com.secret.bank"
        val secretClass = "com.secret.bank.LoginActivity"
        val source = FakeUsageSource().also {
            it.events += listOf(
                RawEvent(1_000, android.app.usage.UsageEvents.Event.ACTIVITY_RESUMED, "obs.one", "ObsMain"),
                RawEvent(2_000, android.app.usage.UsageEvents.Event.ACTIVITY_PAUSED, "obs.one", "ObsMain"),
                RawEvent(2_000, android.app.usage.UsageEvents.Event.ACTIVITY_RESUMED, secret, secretClass),
                RawEvent(3_000, android.app.usage.UsageEvents.Event.ACTIVITY_PAUSED, secret, secretClass),
                RawEvent(3_000, android.app.usage.UsageEvents.Event.ACTIVITY_STOPPED, secret, secretClass),
                RawEvent(4_000, android.app.usage.UsageEvents.Event.ACTIVITY_RESUMED, secret, secretClass),
            )
        }
        val clock = FakeClock(wall = 10_000)
        store.save(MonitorCheckpoint(CursorState(0), SessionTracker().initialState(), null))
        val heartbeat = CheckpointHeartbeatStore()
        val loop = MonitorLoop(
            source, clock, store, heartbeat,
            observedApps = { setOf("obs.one") },
            usagePermission = { true },
            tracker = SessionTracker(SessionPolicy()),
            scheduler = TickScheduler(PollingConfig.provisionalNormal()),
        )
        assertEquals(TickOutcome.COMMITTED, loop.tick())
        clock.wall = 100_000
        assertEquals(TickOutcome.COMMITTED, loop.tick())

        val dump = StringBuilder()
        db.openHelper.readableDatabase.query("SELECT * FROM monitor_checkpoint").use { c ->
            assertTrue(c.moveToFirst())
            for (i in 0 until c.columnCount) dump.append(c.getColumnName(i)).append('=').append(c.getString(i)).append('\n')
        }
        val text = dump.toString()
        assertFalse(text.contains(secret))
        assertFalse(text.contains("secret"))
        assertFalse(text.contains(secretClass))
        assertFalse(text.contains("ObsMain")) // classes are only inside digests
        assertEquals(100_000L, db.monitorCheckpoint().heartbeat())
        assertEquals(100_000L, heartbeat.read())
    }
}
