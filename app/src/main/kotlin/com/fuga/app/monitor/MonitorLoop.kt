package com.fuga.app.monitor

import app.fuga.domain.detection.HeartbeatStore
import app.fuga.domain.model.Clock
import app.fuga.domain.session.ClosedSession
import app.fuga.domain.session.Cursor
import app.fuga.domain.session.CursorState
import app.fuga.domain.session.SessionSnapshot
import app.fuga.domain.session.SessionTracker
import app.fuga.domain.session.TickScheduler
import app.fuga.domain.session.TrackerState
import com.fuga.app.platform.usage.UsageEventsSource
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.channels.BufferOverflow
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow

/**
 * Receives each open Session after a committed tick (4.4). Implemented by the InvitationCoordinator. It must be cheap for a
 * Session that is already evaluated or below its Threshold: it is called on every tick.
 */
fun interface SessionEvaluator {
    suspend fun evaluate(session: SessionSnapshot)
}

/** Result of one [MonitorLoop.tick]. Only [COMMITTED] writes a heartbeat. */
enum class TickOutcome { COMMITTED, PERMISSION_MISSING, NO_APPS, QUERY_FAILED, STORE_FAILED }

/** Why [MonitorLoop.run] returned. The loop ends only on these two; everything else is retried on the next tick. */
enum class LoopStop { PERMISSION_MISSING, NO_APPS }

/**
 * The detection loop (task 7.3, design "MonitorLoop"). A plain class: the service owns the coroutine, tests call [tick].
 *
 * One tick:
 * 1. no Usage_Permission -> nothing happens, no heartbeat ([TickOutcome.PERMISSION_MISSING]); no Observed_App -> same
 *    ([TickOutcome.NO_APPS], 1.5);
 * 2. read the Observed_App set; first run (no checkpoint) or a Person start ([freshStart]) starts the cursor at now, with
 *    no history scan and no old tracker state (B2-H1);
 * 3. drop the open Sessions of apps that are no longer observed;
 * 4. query from the cursor (inclusive) to now, map non-observed apps to the anonymous signal (in the source);
 * 5. stable-sort by timestamp, remove the boundary duplicates ([Cursor.dedupAtCursor]);
 * 6. apply the WHOLE batch to the tracker, then settle tolerance expiry at now (4.24). Durations come from event
 *    timestamps (4.17);
 * 7. save cursor + tracker state + heartbeat in ONE store call (one Room transaction), on every tick (D2-N3, 4.22);
 * 8. only after the save succeeded: move the in-memory state, write the heartbeat view, publish the open Sessions and
 *    the closed ones.
 *
 * A failure in step 4 or 7 leaves the previous checkpoint and the in-memory state untouched, so the next tick
 * reprocesses the same events; every tracker transition is idempotent (Property 14), so nothing is counted twice.
 * Exceptions (for example [SecurityException] when usage access was removed) are caught: no crash and no heartbeat.
 *
 * Nothing here is logged. Raw events are never stored (only the cursor, digests and the tracker state).
 *
 * @param usagePermission true while the Usage_Permission is granted (read every tick).
 * @param observedApps snapshot of the OBSERVED app package names (deselected apps are not in it, B2-H2).
 * @param freshStart true when this run was requested by the Person from a visible screen (B2-H1: no retroactive
 *   Invitations). False when Android restarts the service (null intent): the persisted checkpoint resumes, which only
 *   holds events and Sessions that came after the Person's last start.
 */
class MonitorLoop(
    private val source: UsageEventsSource,
    private val clock: Clock,
    private val checkpoints: MonitorCheckpointStore,
    private val heartbeat: HeartbeatStore,
    private val observedApps: suspend () -> Set<String>,
    private val usagePermission: () -> Boolean,
    private val tracker: SessionTracker,
    private val scheduler: TickScheduler,
    private val evaluator: SessionEvaluator? = null,
    private val schedulerProvider: (() -> TickScheduler)? = null,
    private val freshStart: Boolean = false,
    /** Called after each committed tick, once the Sessions were evaluated (History retention, 10.8). A failure never stops the loop. */
    private val onCommitted: (suspend () -> Unit)? = null,
) {
    private var loaded = false
    private var cursor: CursorState = CursorState(0)
    private var state: TrackerState = tracker.initialState()

    private val open = MutableStateFlow<List<SessionSnapshot>>(emptyList())

    /** Open Sessions after the last committed tick, for the evaluation step (B2). In memory only. */
    val openSessions: StateFlow<List<SessionSnapshot>> = open

    private val closedFlow = MutableSharedFlow<ClosedSession>(extraBufferCapacity = 64, onBufferOverflow = BufferOverflow.DROP_OLDEST)

    /** Sessions closed by committed ticks. In memory only; nothing is persisted. */
    val closedSessions: SharedFlow<ClosedSession> = closedFlow

    suspend fun tick(): TickOutcome {
        if (!usagePermission()) return TickOutcome.PERMISSION_MISSING
        val now = clock.nowWallMs()
        val observed = try {
            observedApps()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            return TickOutcome.STORE_FAILED
        }
        if (observed.isEmpty()) return TickOutcome.NO_APPS
        try {
            if (!loaded) load(now)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            return TickOutcome.STORE_FAILED
        }

        // A checkpoint in the future (the clock went back) is adjusted to now (design "Outside the tracker").
        val from = if (cursor.cursorMs > now) CursorState(now) else cursor
        val batch = try {
            source.query(from.cursorMs, now, observed)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            return TickOutcome.QUERY_FAILED
        }

        val ordered = batch.sortedBy { it.atMs } // stable: ties keep arrival order
        val fresh = Cursor.dedupAtCursor(from, ordered)
        val kept = state.copy(sessions = state.sessions.filterKeys { it in observed })
        val applied = tracker.apply(kept, fresh)
        val settled = tracker.settle(applied.state, now)
        val newCursor = Cursor.advanceToLatest(from, fresh)

        try {
            checkpoints.save(MonitorCheckpoint(newCursor, settled.state, now))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            return TickOutcome.STORE_FAILED
        }

        cursor = newCursor
        state = settled.state
        heartbeat.write(now)
        open.value = tracker.openSessions(state, now)
        for (c in applied.closed + settled.closed) closedFlow.tryEmit(c)
        evaluateOpenSessions()
        runOnCommitted()
        return TickOutcome.COMMITTED
    }

    /**
     * Step 6 of the cycle (design "MonitorLoop", 4.4): only after the whole batch was applied and saved, every open
     * Session goes to the evaluator, which decides if its Threshold was reached and evaluates it exactly once (DD2). A
     * Session in tolerance is passed with its frozen duration (leave minus start). A failure here never undoes the
     * committed tick and never stops the loop; the evaluator marks nothing when it fails, so the next tick retries.
     */
    private suspend fun evaluateOpenSessions() {
        val target = evaluator ?: return
        for (session in open.value) {
            try {
                target.evaluate(session)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                // Nothing is logged: the Session identifies an app.
            }
        }
    }

    private suspend fun runOnCommitted() {
        val hook = onCommitted ?: return
        try {
            hook()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            // The hook retries at its own next check; nothing is logged.
        }
    }

    private suspend fun load(now: Long) {
        // B2-H1: when the Person started (or re-enabled) detection, the cursor starts at now, taken from the injected clock,
        // and the saved checkpoint is discarded. A Session that began before this instant is never evaluated; one that
        // begins at or after it is processed normally. The first committed tick overwrites the old checkpoint.
        val saved = if (freshStart) null else checkpoints.load()
        if (saved == null) {
            cursor = CursorState(now) // first run or Person start: start at now, no history scan
            state = tracker.initialState()
        } else {
            cursor = saved.cursor
            state = saved.tracker
        }
        loaded = true
    }

    /**
     * Runs ticks on the monotonic clock until the permission or the last Observed_App is gone. Cancel the coroutine to
     * stop it. The wait comes from [TickScheduler] (10 s normal, PROVISIONAL, injected).
     */
    suspend fun run(): LoopStop {
        while (true) {
            val startedAt = clock.elapsedRealtimeMs()
            when (tick()) {
                TickOutcome.PERMISSION_MISSING -> return LoopStop.PERMISSION_MISSING
                TickOutcome.NO_APPS -> return LoopStop.NO_APPS
                else -> Unit
            }
            val inForeground = state.sessions.values.any { !it.inTolerance }
            // Read on every iteration: a change of mode (Demo_Mode) changes the interval from the next wait.
            val current = schedulerProvider?.invoke() ?: scheduler
            delay(current.nextDelayMs(startedAt, clock.elapsedRealtimeMs(), inForeground))
        }
    }
}
