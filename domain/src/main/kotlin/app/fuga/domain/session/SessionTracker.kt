package app.fuga.domain.session

import app.fuga.domain.model.SessionPolicy
import app.fuga.domain.model.SignalKind
import app.fuga.domain.model.UsageSignal

/**
 * A Session that is not closed yet: either in the foreground or in tolerance after a leave.
 *
 * @property lastActiveMs while [inTolerance]: the leave timestamp (first leave since the last return). While in the
 *   foreground it equals [startedAtMs] and is not used.
 */
data class OpenSession(
    val appId: String,
    val startedAtMs: Long,
    val lastActiveMs: Long,
    val inTolerance: Boolean,
) {
    override fun toString(): String =
        "OpenSession(app=#${Integer.toHexString(appId.hashCode())}, startedAtMs=$startedAtMs, lastActiveMs=$lastActiveMs, inTolerance=$inTolerance)"
}

/** A closed Session. Both instants are event timestamps (never poll time). */
data class ClosedSession(val appId: String, val startedAtMs: Long, val endedAtMs: Long) {
    val durationMs: Long get() = endedAtMs - startedAtMs

    override fun toString(): String =
        "ClosedSession(app=#${Integer.toHexString(appId.hashCode())}, startedAtMs=$startedAtMs, endedAtMs=$endedAtMs)"
}

/** Persistable tracker state. [lastEventMs] is the newest signal timestamp applied (older ones are ignored). */
data class TrackerState(
    val sessions: Map<String, OpenSession> = emptyMap(),
    val lastEventMs: Long? = null,
)

data class TrackerStep(val state: TrackerState, val closed: List<ClosedSession>)

/** View of an open Session at a given instant, for the evaluation step of the loop. */
data class SessionSnapshot(
    val appId: String,
    val startedAtMs: Long,
    val durationMs: Long,
    val inTolerance: Boolean,
) {
    val durationSeconds: Long get() = durationMs / 1000

    override fun toString(): String =
        "SessionSnapshot(app=#${Integer.toHexString(appId.hashCode())}, startedAtMs=$startedAtMs, durationMs=$durationMs, inTolerance=$inTolerance)"
}

/**
 * Pure Session reconstruction (design.md, "Session reconstruction"). No clock, no I/O, no logging.
 *
 * Rules (all PROVISIONAL, D2 open; the tolerance comes from [policy]):
 * - A leave is `BACKGROUND` or `STOPPED` of the Observed_App, or a `FOREGROUND` of another package (null or another
 *   Observed_App), even without a prior `BACKGROUND` (forced close).
 * - Gap = timestamp of the return `FOREGROUND(app)` minus the leave timestamp. Gap <= tolerance keeps the Session
 *   (exactly the tolerance continues). Gap > tolerance closes it at the leave timestamp.
 * - `SCREEN_NON_INTERACTIVE` closes every Session at once, no tolerance: open at the signal time, in tolerance at the
 *   leave timestamp. `SCREEN_INTERACTIVE` opens nothing.
 * - Duration comes from event timestamps only.
 * - Signals older than [TrackerState.lastEventMs] are ignored. Every transition is idempotent, so a batch split
 *   anywhere, or reprocessed, gives the same state (Property 14).
 */
class SessionTracker(val policy: SessionPolicy = SessionPolicy()) {

    fun initialState(): TrackerState = TrackerState()

    /** Applies the whole [signals] list in order. */
    fun apply(state: TrackerState, signals: List<UsageSignal>): TrackerStep {
        var sessions = state.sessions
        var last = state.lastEventMs
        val closed = ArrayList<ClosedSession>()
        for (s in signals) {
            if (last != null && s.atMs < last) continue
            sessions = applyOne(sessions, s, closed)
            last = s.atMs
        }
        return TrackerStep(TrackerState(sessions, last), closed)
    }

    /**
     * Materializes tolerance expiry with no new signal: every Session in tolerance whose leave is more than the
     * tolerance before [nowMs] is closed at its leave timestamp. Not needed for correctness of [apply].
     */
    fun settle(state: TrackerState, nowMs: Long): TrackerStep {
        val closed = ArrayList<ClosedSession>()
        val kept = LinkedHashMap<String, OpenSession>()
        for ((app, s) in state.sessions.toSortedMap()) {
            if (expired(s, nowMs)) closed += ClosedSession(app, s.startedAtMs, s.lastActiveMs) else kept[app] = s
        }
        return TrackerStep(state.copy(sessions = kept), closed)
    }

    /**
     * Open Sessions at [nowMs], ordered by appId. A Session in foreground lasts `now - start`; in tolerance it is frozen
     * at `leave - start`. Sessions whose tolerance already expired at [nowMs] are not listed (see [settle]).
     * Does not mutate.
     */
    fun openSessions(state: TrackerState, nowMs: Long): List<SessionSnapshot> =
        state.sessions.toSortedMap().values.filter { !expired(it, nowMs) }.map {
            val duration = if (it.inTolerance) it.lastActiveMs - it.startedAtMs else maxOf(0L, nowMs - it.startedAtMs)
            SessionSnapshot(it.appId, it.startedAtMs, duration, it.inTolerance)
        }

    private fun expired(s: OpenSession, atMs: Long) = s.inTolerance && atMs - s.lastActiveMs > policy.toleranceMs

    private fun applyOne(
        input: Map<String, OpenSession>,
        s: UsageSignal,
        closed: MutableList<ClosedSession>,
    ): Map<String, OpenSession> {
        val map = LinkedHashMap(input)
        // 1. Tolerance expiry: a session in tolerance whose gap to this signal exceeds the tolerance ends at its leave.
        for (app in map.keys.sorted()) {
            val cur = map.getValue(app)
            if (expired(cur, s.atMs)) {
                closed += ClosedSession(app, cur.startedAtMs, cur.lastActiveMs)
                map.remove(app)
            }
        }
        when (s.kind) {
            SignalKind.SCREEN_NON_INTERACTIVE -> {
                for (app in map.keys.sorted()) {
                    val cur = map.getValue(app)
                    val end = if (cur.inTolerance) cur.lastActiveMs else s.atMs
                    closed += ClosedSession(app, cur.startedAtMs, end)
                }
                map.clear()
            }
            SignalKind.SCREEN_INTERACTIVE -> Unit
            SignalKind.FOREGROUND -> {
                // Every other open Session in the foreground has been left (switch, or an anonymous package).
                for (app in map.keys.toList()) {
                    if (app == s.appId) continue
                    leave(map, app, s.atMs)
                }
                val id = s.appId
                if (id != null) {
                    val cur = map[id]
                    when {
                        cur == null -> map[id] = OpenSession(id, s.atMs, s.atMs, inTolerance = false)
                        cur.inTolerance -> map[id] = cur.copy(inTolerance = false, lastActiveMs = cur.startedAtMs) // gap <= tolerance here
                        else -> Unit
                    }
                }
            }
            SignalKind.BACKGROUND, SignalKind.STOPPED -> leave(map, s.appId!!, s.atMs)
        }
        return map
    }

    /** Foreground -> in tolerance at [atMs]. Already in tolerance or no Session: no change. */
    private fun leave(map: MutableMap<String, OpenSession>, app: String, atMs: Long) {
        val cur = map[app] ?: return
        if (cur.inTolerance) return
        map[app] = cur.copy(inTolerance = true, lastActiveMs = atMs)
    }
}
