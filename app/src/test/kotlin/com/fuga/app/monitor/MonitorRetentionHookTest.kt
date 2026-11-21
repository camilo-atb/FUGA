package com.fuga.app.monitor

import app.fuga.domain.model.PollingConfig
import app.fuga.domain.model.SessionPolicy
import app.fuga.domain.session.SessionTracker
import app.fuga.domain.session.TickScheduler
import kotlinx.coroutines.runBlocking
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

/** The monitor cycle calls the History retention after a committed tick, and a failing hook never stops the loop (10.4, 10.8). */
class MonitorRetentionHookTest {
    private class Rig(hook: suspend () -> Unit) {
        val clock = FakeClock(wall = 1_000)
        val store = MemoryCheckpointStore()
        val loop = MonitorLoop(
            FakeUsageSource(), clock, store, CheckpointHeartbeatStore(),
            observedApps = { setOf("app.a") },
            usagePermission = { true },
            tracker = SessionTracker(SessionPolicy()),
            scheduler = TickScheduler(PollingConfig.provisionalNormal()),
            onCommitted = hook,
        )
    }

    @Test
    fun theHookRunsAfterEveryCommittedTick() = runBlocking {
        var calls = 0
        val r = Rig { calls++ }
        assertEquals(TickOutcome.COMMITTED, r.loop.tick())
        assertEquals(1, calls)
        r.clock.wall = 2_000
        r.loop.tick()
        assertEquals(2, calls)
    }

    @Test
    fun theHookDoesNotRunWhenTheTickDidNotCommit() = runBlocking {
        var calls = 0
        val r = Rig { calls++ }
        r.store.failSaves = true
        assertEquals(TickOutcome.STORE_FAILED, r.loop.tick())
        assertEquals(0, calls)
    }

    @Test
    fun aFailingHookNeverChangesTheOutcomeOfTheTick() = runBlocking {
        val r = Rig { error("storage failed") }
        assertEquals(TickOutcome.COMMITTED, r.loop.tick())
        assertEquals(1L * 1_000, r.store.saved!!.cursor.cursorMs)
    }
}
