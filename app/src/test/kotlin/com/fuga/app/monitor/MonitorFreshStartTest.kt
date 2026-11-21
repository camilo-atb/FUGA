package com.fuga.app.monitor

import app.fuga.domain.model.PollingConfig
import app.fuga.domain.model.SessionPolicy
import app.fuga.domain.session.CursorState
import app.fuga.domain.session.SessionSnapshot
import app.fuga.domain.session.SessionTracker
import app.fuga.domain.session.TickScheduler
import kotlinx.coroutines.runBlocking
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

/**
 * B2-H1 (owner decision 20-21 Nov 2026): no retroactive Invitations. When the Person starts detection the cursor starts at
 * "now" (injected clock) and the saved checkpoint is discarded; a Session that began before that instant is never
 * evaluated, one that begins at or after it is processed normally. When Android restarts the service the checkpoint resumes.
 */
class MonitorFreshStartTest {
    private val a = "app.a"
    private val start = 100_000L

    private class Rig(fresh: Boolean, val clock: FakeClock, val store: MemoryCheckpointStore, val source: FakeUsageSource) {
        val evaluated = ArrayList<SessionSnapshot>()
        val loop = MonitorLoop(
            source, clock, store, CheckpointHeartbeatStore(),
            observedApps = { setOf("app.a") },
            usagePermission = { true },
            tracker = SessionTracker(SessionPolicy(30_000)),
            scheduler = TickScheduler(PollingConfig.provisionalNormal()),
            evaluator = { evaluated += it },
            freshStart = fresh,
        )

        suspend fun tickAt(now: Long) {
            clock.wall = now
            loop.tick()
        }
    }

    /** A checkpoint left by an earlier run: cursor at 0 and an open Session of the app that began at 1 000. */
    private fun staleStore(): MemoryCheckpointStore {
        val tracker = SessionTracker()
        val withSession = tracker.apply(tracker.initialState(), listOf(signal(1_000))).state
        return MemoryCheckpointStore(MonitorCheckpoint(CursorState(0), withSession, 5_000))
    }

    private fun signal(at: Long) =
        com.fuga.app.platform.usage.UsageEventMapper.map(at, android.app.usage.UsageEvents.Event.ACTIVITY_RESUMED, "app.a", "Main", setOf("app.a"), OWN)!!

    @Test
    fun aPersonStartIgnoresASessionThatBeganBeforeTheStartEvenWithAStaleCheckpoint() = runBlocking {
        val source = FakeUsageSource().apply { events += resumed(1_000, a) } // the app is in use since long before
        val r = Rig(fresh = true, FakeClock(wall = start), staleStore(), source)
        r.tickAt(start)
        r.tickAt(start + 10_000)
        r.tickAt(start + 2_000_000) // far past any Threshold
        assertTrue(r.evaluated.isEmpty(), "no Session may be evaluated: it began before the start")
        assertTrue(r.store.saved!!.cursor.cursorMs >= start)
    }

    @Test
    fun theCursorStartsAtTheInjectedClockNowAndTheOldCheckpointIsOverwritten() = runBlocking {
        val r = Rig(fresh = true, FakeClock(wall = start), staleStore(), FakeUsageSource())
        r.tickAt(start)
        assertEquals(start, r.store.saved!!.cursor.cursorMs)
        assertTrue(r.store.saved!!.tracker.sessions.isEmpty())
    }

    @Test
    fun aSessionStartingExactlyAtTheStartInstantIsProcessedNormally() = runBlocking {
        val source = FakeUsageSource().apply { events += resumed(start, a) }
        val r = Rig(fresh = true, FakeClock(wall = start), staleStore(), source)
        r.tickAt(start) // the query end is exclusive: the event at the start instant comes with the next query
        r.tickAt(start + 1_000)
        assertEquals(listOf(start), r.evaluated.map { it.startedAtMs }.distinct())
    }

    @Test
    fun aSessionThatBeganBeforeTheStartAndContinuesAfterIsNeverEvaluatedButANewOneIs() = runBlocking {
        val source = FakeUsageSource().apply { events += resumed(90_000, a) } // began 10 s before the start
        val r = Rig(fresh = true, FakeClock(wall = start), staleStore(), source)
        r.tickAt(start)
        r.tickAt(start + 20_000) // still in the app: nothing opened, nothing to evaluate
        assertTrue(r.evaluated.isEmpty())
        source.events += screenOff(start + 25_000) // the old use ends
        r.tickAt(start + 30_000)
        assertTrue(r.evaluated.isEmpty())
        source.events += screenOn(start + 40_000)
        source.events += resumed(start + 41_000, a) // a NEW Session after the start
        r.tickAt(start + 50_000)
        assertEquals(listOf(start + 41_000), r.evaluated.map { it.startedAtMs }.distinct())
    }

    @Test
    fun whenAndroidRestartsTheServiceTheCheckpointResumesAndKeepsASessionThatBeganAfterThePersonStart() = runBlocking {
        // Not a Person start: the stored tracker holds a Session that began after the Person's start (before the crash).
        val r = Rig(fresh = false, FakeClock(wall = start), staleStore(), FakeUsageSource())
        r.tickAt(start)
        assertFalse(r.evaluated.isEmpty(), "the resumed Session is passed to the evaluator")
        assertEquals(1_000L, r.evaluated.first().startedAtMs)
    }
}
