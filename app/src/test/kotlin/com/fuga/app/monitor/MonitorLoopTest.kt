package com.fuga.app.monitor

import app.fuga.domain.model.PollingConfig
import app.fuga.domain.model.SessionPolicy
import app.fuga.domain.session.ClosedSession
import app.fuga.domain.session.CursorState
import app.fuga.domain.session.SessionTracker
import app.fuga.domain.session.TickScheduler
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNotNull
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import kotlin.random.Random

/**
 * MonitorLoop with a fake platform, clock and stores (task 7.8). Covers 4.4, 4.7, 4.13, 4.14, 4.17, 4.22, 4.23, 4.24, 4.26.
 * Every test that is not about the first run starts from a stored cursor at 0 so history in the fake is read.
 */
class MonitorLoopTest {
    private val a = "app.a"
    private val b = "app.b"

    private class Rig(
        val source: FakeUsageSource = FakeUsageSource(),
        val clock: FakeClock = FakeClock(wall = 1_000),
        val store: MemoryCheckpointStore = MemoryCheckpointStore(),
        val heartbeat: CheckpointHeartbeatStore = CheckpointHeartbeatStore(),
        var observed: Set<String> = setOf("app.a"),
        var permission: Boolean = true,
        toleranceMs: Long = 30_000,
    ) {
        val loop = MonitorLoop(
            source, clock, store, heartbeat,
            observedApps = { observed },
            usagePermission = { permission },
            tracker = SessionTracker(SessionPolicy(toleranceMs)),
            scheduler = TickScheduler(PollingConfig.provisionalNormal()),
        )

        /** A stored cursor at 0 with an empty tracker: the loop reads the whole fake history. */
        fun fromBeginning() = apply { store.saved = MonitorCheckpoint(CursorState(0), SessionTracker().initialState(), null) }

        suspend fun tickAt(now: Long): TickOutcome {
            clock.wall = now
            return loop.tick()
        }
    }

    // --- first run, cursor and heartbeat ---

    @Test
    fun firstRunStartsAtNowWithoutScanningHistory() = runBlocking {
        val r = Rig()
        r.source.events += resumed(500, a)
        assertEquals(TickOutcome.COMMITTED, r.tickAt(1_000))
        assertTrue(r.loop.openSessions.value.isEmpty())
        assertEquals(1_000L, r.store.saved!!.cursor.cursorMs)
        assertEquals(1_000L, r.heartbeat.read())
        // The event at 500 is never read later either: the cursor never moves back.
        r.tickAt(2_000)
        assertTrue(r.loop.openSessions.value.isEmpty())
    }

    @Test
    fun cursorAndHeartbeatAreSavedOnEveryTickEvenWithNoEvents() = runBlocking {
        val r = Rig().fromBeginning()
        for (i in 1..5) {
            assertEquals(TickOutcome.COMMITTED, r.tickAt(i * 10_000L))
            assertEquals(i, r.store.saves)
            assertEquals(i * 10_000L, r.heartbeat.read())
            assertEquals(i * 10_000L, r.store.saved!!.heartbeatMs)
        }
        assertEquals(0L, r.store.saved!!.cursor.cursorMs) // nothing happened, the cursor stays where it was
    }

    @Test
    fun resumesFromTheStoredCheckpoint() = runBlocking {
        val r = Rig().fromBeginning()
        r.source.events += resumed(2_000, a)
        r.tickAt(5_000)
        // A new loop (new process) over the same store continues the same Session.
        val second = Rig(r.source, r.clock, r.store, r.heartbeat)
        r.source.events += paused(6_000, a) // inside tolerance
        second.tickAt(10_000)
        assertEquals(listOf(2_000L), second.loop.openSessions.value.map { it.startedAtMs })
        assertTrue(second.loop.openSessions.value.single().inTolerance)
    }

    // --- permission and failures ---

    @Test
    fun missingPermissionDoesNothingAndWritesNoHeartbeat() = runBlocking {
        val r = Rig().fromBeginning()
        r.permission = false
        assertEquals(TickOutcome.PERMISSION_MISSING, r.tickAt(10_000))
        assertEquals(0, r.store.saves)
        assertEquals(0, r.source.queries)
        assertNull(r.heartbeat.read())
    }

    @Test
    fun aSecurityExceptionFromTheQueryIsCaughtWithNoHeartbeatAndRecovers() = runBlocking {
        val r = Rig().fromBeginning()
        r.source.failWith = SecurityException("usage access removed")
        assertEquals(TickOutcome.QUERY_FAILED, r.tickAt(10_000))
        assertEquals(0, r.store.saves)
        assertNull(r.heartbeat.read())
        r.source.failWith = null
        assertEquals(TickOutcome.COMMITTED, r.tickAt(20_000))
        assertEquals(20_000L, r.heartbeat.read())
    }

    @Test
    fun noObservedAppMeansNoQueryNoSaveNoHeartbeat() = runBlocking {
        val r = Rig(observed = emptySet()).fromBeginning()
        assertEquals(TickOutcome.NO_APPS, r.tickAt(10_000))
        assertEquals(0, r.store.saves)
        assertEquals(0, r.source.queries)
        assertNull(r.heartbeat.read())
    }

    @Test
    fun aFailingStoreLeavesThePreviousCheckpointAndTheNextTickLosesNothing() = runBlocking {
        val r = Rig().fromBeginning()
        r.source.events += resumed(2_000, a)
        r.tickAt(5_000)
        val before = r.store.saved!!
        val openBefore = r.loop.openSessions.value

        r.source.events += listOf(paused(6_000, a), resumed(100_000, b)) // b is not observed: anonymous leave
        r.store.failSaves = true
        assertEquals(TickOutcome.STORE_FAILED, r.tickAt(110_000))
        assertEquals(before, r.store.saved) // one transaction: nothing of the failed tick is stored
        assertEquals(5_000L, r.heartbeat.read()) // and no new heartbeat
        assertEquals(openBefore, r.loop.openSessions.value)

        r.store.failSaves = false
        assertEquals(TickOutcome.COMMITTED, r.tickAt(120_000))
        assertTrue(r.loop.openSessions.value.isEmpty()) // the Session ended at its leave (6 000) after the tolerance
        assertEquals(120_000L, r.store.saved!!.heartbeatMs)
    }

    @Test
    fun aFailingCheckpointLoadWritesNothing() = runBlocking {
        val r = Rig()
        r.store.failLoad = true
        assertEquals(TickOutcome.STORE_FAILED, r.tickAt(10_000))
        assertEquals(0, r.store.saves)
        assertNull(r.heartbeat.read())
    }

    // --- tracker behaviour through the loop ---

    @Test
    fun screenOffClosesTheSessionAtItsOwnTimestamp() = runBlocking {
        val r = Rig().fromBeginning()
        val closed = collectClosed(r)
        r.source.events += listOf(resumed(1_000, a), screenOff(2_500))
        r.tickAt(60_000)
        assertTrue(r.loop.openSessions.value.isEmpty())
        assertEquals(listOf(ClosedSession(a, 1_000, 2_500)), closed)
    }

    @Test
    fun durationComesFromEventTimestampsNotFromThePollTime() = runBlocking {
        val durations = (listOf(3_001L, 9_999L, 60_000L, 600_000L)).map { pollAt ->
            val r = Rig().fromBeginning()
            val closed = collectClosed(r)
            r.source.events += listOf(resumed(2_000, a), screenOff(3_000))
            r.tickAt(pollAt)
            closed.single().durationMs
        }
        assertEquals(listOf(1_000L, 1_000L, 1_000L, 1_000L), durations)
    }

    @Test
    fun aGapOfExactlyTheToleranceContinuesAndOneMillisecondMoreCloses() = runBlocking {
        val exact = Rig().fromBeginning()
        val exactClosed = collectClosed(exact)
        exact.source.events += listOf(resumed(1_000, a), paused(2_000, a), resumed(32_000, a)) // gap 30 000
        exact.tickAt(40_000)
        assertTrue(exactClosed.isEmpty())
        assertEquals(listOf(1_000L), exact.loop.openSessions.value.map { it.startedAtMs })

        val over = Rig().fromBeginning()
        val overClosed = collectClosed(over)
        over.source.events += listOf(resumed(1_000, a), paused(2_000, a), resumed(32_001, a)) // gap 30 001
        over.tickAt(40_000)
        assertEquals(listOf(ClosedSession(a, 1_000, 2_000)), overClosed)
        assertEquals(listOf(32_001L), over.loop.openSessions.value.map { it.startedAtMs })
    }

    @Test
    fun theWholeBatchIsAppliedBeforeAnythingIsPublished() = runBlocking {
        // Screen off about 1 s before the Threshold sits in the same batch as the start (4.24): no Session is ever shown open.
        val r = Rig().fromBeginning()
        r.source.events += listOf(resumed(1_000, a), screenOff(15_000))
        r.tickAt(16_000)
        assertTrue(r.loop.openSessions.value.isEmpty())
    }

    @Test
    fun aDeselectedAppDropsItsOpenSessionWithoutClosingOrStoringIt() = runBlocking {
        val r = Rig(observed = setOf(a, b)).fromBeginning()
        val closed = collectClosed(r)
        r.source.events += resumed(1_000, a)
        r.tickAt(5_000)
        assertEquals(listOf(a), r.loop.openSessions.value.map { it.appId })
        r.observed = setOf(b)
        r.tickAt(10_000)
        assertTrue(r.loop.openSessions.value.isEmpty())
        assertTrue(closed.isEmpty())
        assertTrue(r.store.saved!!.tracker.sessions.isEmpty())
    }

    // --- cursor boundary ---

    @Test
    fun theBoundaryDuplicateIsDroppedAndALegitimateEventAtTheSameTimestampIsKept() = runBlocking {
        val r = Rig().fromBeginning()
        r.source.events += resumed(4_000, a)
        r.tickAt(5_000)
        assertEquals(4_000L, r.store.saved!!.cursor.cursorMs)
        assertEquals(1, r.store.saved!!.cursor.keysAtCursor.size)

        // The platform returns the event at the cursor again; a different event at the same millisecond arrives too.
        r.source.events += paused(4_000, a)
        r.tickAt(6_000)
        assertEquals(2, r.source.lastReturned.size) // the platform repeated the boundary event
        assertEquals(2, r.store.saved!!.cursor.keysAtCursor.size) // the repeat added no key, the new event added one
        assertTrue(r.loop.openSessions.value.single().inTolerance) // the PAUSED was applied
    }

    @Test
    fun anOverlappingReadAfterARestartDoesNotChangeTheState() = runBlocking {
        val r = Rig().fromBeginning()
        r.source.events += listOf(resumed(2_000, a), paused(3_000, a))
        r.tickAt(4_000)
        val saved = r.store.saved!!
        // Same store, new loop, same events returned again by the inclusive boundary.
        val again = Rig(r.source, r.clock, r.store, CheckpointHeartbeatStore())
        again.tickAt(5_000)
        assertEquals(saved.tracker, r.store.saved!!.tracker)
        assertEquals(saved.cursor, r.store.saved!!.cursor)
    }

    @Test
    fun aCheckpointFromTheFutureIsAdjustedToNow() = runBlocking {
        val r = Rig()
        r.store.saved = MonitorCheckpoint(CursorState(9_000_000), SessionTracker().initialState(), null)
        r.source.events += resumed(1_500, a)
        assertEquals(TickOutcome.COMMITTED, r.tickAt(1_000))
        assertEquals(1_000L, r.store.saved!!.cursor.cursorMs)
        r.tickAt(2_000)
        assertEquals(listOf(1_500L), r.loop.openSessions.value.map { it.startedAtMs })
    }

    // --- Property 14 through the loop: the tick schedule does not change the result ---

    @Test
    fun anyTickScheduleGivesTheSameSessions() = runBlocking {
        val rnd = Random(20261115)
        repeat(150) { iteration ->
            val events = randomEvents(rnd)
            val end = (events.maxOfOrNull { it.atMs } ?: 0L) + 120_000

            val whole = Rig().fromBeginning().also { it.source.events += events }
            val wholeClosed = collectClosed(whole)
            whole.tickAt(end)

            val split = Rig().fromBeginning().also { it.source.events += events }
            val splitClosed = collectClosed(split)
            var t = 0L
            val times = ArrayList<Long>()
            while (t < end) {
                t += rnd.nextLong(1, 40_000)
                times += minOf(t, end)
            }
            times.forEach { split.tickAt(it) }
            split.tickAt(end)

            val order = compareBy<ClosedSession>({ it.startedAtMs }, { it.endedAtMs }, { it.appId })
            assertEquals(wholeClosed.sortedWith(order), splitClosed.sortedWith(order), "iteration $iteration")
            assertEquals(whole.loop.openSessions.value, split.loop.openSessions.value, "iteration $iteration")
            assertEquals(whole.store.saved!!.tracker.sessions, split.store.saved!!.tracker.sessions, "iteration $iteration")
        }
    }

    private fun randomEvents(rnd: Random): List<RawEvent> {
        var t = 1_000L
        val out = ArrayList<RawEvent>()
        repeat(rnd.nextInt(0, 25)) {
            t += listOf(0L, 1L, 500L, 29_999L, 30_000L, 30_001L, 60_000L).random(rnd)
            out += when (rnd.nextInt(7)) {
                0, 1 -> resumed(t, a)
                2 -> paused(t, a)
                3 -> stopped(t, a)
                4 -> resumed(t, "other.pkg")
                5 -> screenOff(t)
                else -> screenOn(t)
            }
        }
        return out
    }

    private fun collectClosed(r: Rig): MutableList<ClosedSession> {
        val list = ArrayList<ClosedSession>()
        // Unconfined: collects as soon as the loop emits; the scope lives as long as the test.
        CoroutineScope(Dispatchers.Unconfined).launch { r.loop.closedSessions.collect { list += it } }
        return list
    }

    // --- run(): cadence and stop conditions on virtual time ---

    @Test
    fun runTicksEveryTenSecondsOnTheMonotonicClockAndStopsWhenThePermissionIsGone() = runTest {
        val clock = object : app.fuga.domain.model.Clock {
            override fun nowWallMs() = 1_000_000 + testScheduler.currentTime
            override fun elapsedRealtimeMs() = testScheduler.currentTime
            override fun zone(): java.time.ZoneId = java.time.ZoneId.of("UTC")
        }
        val elapsedAtTick = ArrayList<Long>()
        var ticks = 0
        val store = MemoryCheckpointStore()
        val loop = MonitorLoop(
            FakeUsageSource(), clock, store, CheckpointHeartbeatStore(),
            observedApps = { setOf(a) },
            usagePermission = {
                elapsedAtTick += testScheduler.currentTime
                ++ticks <= 3
            },
            tracker = SessionTracker(),
            scheduler = TickScheduler(PollingConfig.provisionalNormal()),
        )
        val stop = loop.run()
        assertEquals(LoopStop.PERMISSION_MISSING, stop)
        assertEquals(listOf(0L, 10_000L, 20_000L, 30_000L), elapsedAtTick)
        assertEquals(3, store.saves)
        assertNotNull(store.saved)
    }

    @Test
    fun runStopsWhenTheLastObservedAppIsGone() = runTest {
        var n = 0
        val loop = MonitorLoop(
            FakeUsageSource(), FakeClock(wall = 5), MemoryCheckpointStore(), CheckpointHeartbeatStore(),
            observedApps = { if (++n <= 2) setOf(a) else emptySet() },
            usagePermission = { true },
            tracker = SessionTracker(),
            scheduler = TickScheduler(PollingConfig.provisionalNormal()),
        )
        assertEquals(LoopStop.NO_APPS, loop.run())
    }
}
