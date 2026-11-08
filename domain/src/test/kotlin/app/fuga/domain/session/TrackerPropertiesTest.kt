package app.fuga.domain.session

import app.fuga.domain.engine.DefaultInsightEngine
import app.fuga.domain.limits.LimitsPolicy
import app.fuga.domain.model.Decision
import app.fuga.domain.model.DecisionInput
import app.fuga.domain.model.IntentionRef
import app.fuga.domain.model.Language
import app.fuga.domain.model.LimitsSettings
import app.fuga.domain.model.LimitsState
import app.fuga.domain.model.SessionFacts
import app.fuga.domain.model.SessionPolicy
import app.fuga.domain.model.SignalKind
import app.fuga.domain.model.UsageSignal
import app.fuga.domain.support.BASE_MS
import app.fuga.domain.support.Fixtures
import app.fuga.domain.support.THRESHOLDS_SECONDS
import app.fuga.domain.support.UTC
import app.fuga.domain.support.partition
import app.fuga.domain.support.propRandom
import app.fuga.domain.support.signalSequence
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class TrackerPropertiesTest {

    private fun foldAll(tracker: SessionTracker, signals: List<UsageSignal>): TrackerStep = tracker.apply(tracker.initialState(), signals)

    private fun foldParts(tracker: SessionTracker, parts: List<List<UsageSignal>>): TrackerStep {
        var state = tracker.initialState()
        val closed = ArrayList<ClosedSession>()
        for (p in parts) {
            val step = tracker.apply(state, p)
            state = step.state
            closed += step.closed
        }
        return TrackerStep(state, closed)
    }

    // Feature: fuga-mvp, Property 14: Session reconstruction does not depend on batch slicing
    // **Validates: Requirements 4.4, 4.7, 4.13, 4.14**
    @Test
    fun property14_batchSlicingAndIdempotence() = propRandom { r ->
        val tracker = SessionTracker(SessionPolicy(listOf(0L, 1_000L, 30_000L, 45_000L).random(r)))
        val signals = r.signalSequence()
        val whole = foldAll(tracker, signals)
        assertEquals(whole, foldParts(tracker, r.partition(signals)))
        // Applying each signal twice in a row leaves the same state (and closes nothing more).
        assertEquals(whole, foldAll(tracker, signals.flatMap { listOf(it, it) }))
        // Per-signal application equals the batch.
        assertEquals(whole, foldParts(tracker, signals.map { listOf(it) }))
    }

    // Feature: fuga-mvp, Property 14 (edge rule and forced close): gap <= tolerance continues, gap > tolerance ends at the leave
    // **Validates: Requirements 4.13, 4.17, 4.19**
    @Test
    fun property14_edgeRuleAndForcedClose() = propRandom { r ->
        val tolerance = listOf(0L, 1L, 1_000L, 30_000L, 45_000L).random(r)
        val tracker = SessionTracker(SessionPolicy(tolerance))
        val a = "pkg.a"
        val t0 = r.nextLong(1_000L, 1_000_000L)
        val t1 = t0 + r.nextLong(0, 3_600_000)
        val gap = listOf(0L, 1L, tolerance - 1, tolerance, tolerance + 1, r.nextLong(0, 200_000)).filter { it >= 0 }.random(r)
        val leaves = listOf(
            listOf(UsageSignal.background(t1, a)),
            listOf(UsageSignal.stopped(t1, a)), // forced close without ACTIVITY_PAUSED
            listOf(UsageSignal.foreground(t1, null)), // another package
            listOf(UsageSignal.foreground(t1, "pkg.b")), // another Observed_App
            listOf(UsageSignal.background(t1, a), UsageSignal.stopped(t1 + minOf(gap, 5), a)), // later leave events keep the first timestamp
        )
        val leave = leaves.random(r)
        val back = UsageSignal.foreground(t1 + gap, a)
        val step = foldAll(tracker, listOf(UsageSignal.foreground(t0, a)) + leave + back)
        val closedA = step.closed.filter { it.appId == a }
        if (gap <= tolerance) {
            assertTrue(closedA.isEmpty(), "gap $gap <= tolerance $tolerance must continue")
            assertEquals(OpenSession(a, t0, t0, false), step.state.sessions.getValue(a))
        } else {
            assertEquals(listOf(ClosedSession(a, t0, t1)), closedA)
            assertEquals(t1 - t0, closedA.single().durationMs)
            assertEquals(t1 + gap, step.state.sessions.getValue(a).startedAtMs)
        }
    }

    // Feature: fuga-mvp, Property 14 (screen): screen off closes at once with no tolerance; screen on opens nothing
    // **Validates: Requirements 4.14**
    @Test
    fun property14_screenRules() = propRandom { r ->
        val tracker = SessionTracker(SessionPolicy(30_000))
        val signals = r.signalSequence()
        var state = tracker.initialState()
        val closed = ArrayList<ClosedSession>()
        for (s in signals) {
            val before = state
            val step = tracker.apply(state, listOf(s))
            state = step.state
            closed += step.closed
            if (s.kind == SignalKind.SCREEN_NON_INTERACTIVE) assertTrue(state.sessions.isEmpty(), "screen off leaves no open Session")
            if (s.kind == SignalKind.SCREEN_INTERACTIVE) {
                for ((app, o) in state.sessions) assertEquals(before.sessions[app]?.startedAtMs, o.startedAtMs, "screen on opened a Session")
            }
        }
        val screenOff = signals.filter { it.kind == SignalKind.SCREEN_NON_INTERACTIVE }.map { it.atMs }
        for (c in closed) for (s in screenOff) assertFalse(c.startedAtMs < s && c.endedAtMs > s, "a Session contains time after screen off")
        // Durations come from event timestamps only.
        val stamps = signals.map { it.atMs }.toSet()
        for (c in closed) {
            assertTrue(c.startedAtMs in stamps && c.endedAtMs in stamps && c.durationMs >= 0)
        }
    }

    // Feature: fuga-mvp, Property 27: The whole batch is applied before the Threshold check
    // **Validates: Requirements 4.4, 4.5**
    @Test
    fun property27_leaveBeforeThresholdNeverInvites() = propRandom { r ->
        val tracker = SessionTracker(SessionPolicy(30_000))
        val thresholdSeconds = THRESHOLDS_SECONDS.random(r)
        val a = "pkg.a"
        val t0 = BASE_MS
        val leaveAt = t0 + r.nextLong(0, thresholdSeconds * 1000) // duration strictly below the Threshold
        val leave = listOf(
            UsageSignal.background(leaveAt, a), UsageSignal.stopped(leaveAt, a),
            UsageSignal.foreground(leaveAt, null), UsageSignal.screenNonInteractive(leaveAt),
        ).random(r)
        val signals = listOf(UsageSignal.foreground(t0, a), leave)
        val poll = t0 + thresholdSeconds * 1000 + r.nextLong(0, 2 * 3_600_000) // poll time later than the Threshold
        // Any slicing of the batch gives the same outcome; evaluation happens after everything was applied.
        val outcomes = r.partition(signals).let { parts -> evaluate(foldParts(tracker, parts).state, tracker, poll, thresholdSeconds) }
        assertTrue(outcomes.none { it }, "left before the Threshold but invited")
        assertEquals(evaluate(foldAll(tracker, signals).state, tracker, poll, thresholdSeconds), outcomes)
    }

    // Feature: fuga-mvp, Property 27 (positive control and split equivalence)
    // **Validates: Requirements 4.4, 4.5**
    @Test
    fun property27_splitEquivalenceAndPositiveControl() = propRandom { r ->
        val tracker = SessionTracker(SessionPolicy(30_000))
        val thresholdSeconds = THRESHOLDS_SECONDS.random(r)
        val a = "pkg.a"
        // Control: still in the foreground at the poll -> exactly one Invitation.
        val poll = BASE_MS + thresholdSeconds * 1000 + r.nextLong(0, 3_600_000)
        val still = foldAll(tracker, listOf(UsageSignal.foreground(BASE_MS, a))).state
        assertEquals(listOf(true), evaluate(still, tracker, poll, thresholdSeconds))
        // Split equivalence on random single-app sequences.
        val signals = r.signalSequence(apps = listOf(a), base = BASE_MS)
        val last = signals.maxOfOrNull { it.atMs } ?: BASE_MS
        val now = maxOf(last, BASE_MS) + r.nextLong(0, 10 * 60_000)
        val whole = evaluate(foldAll(tracker, signals).state, tracker, now, thresholdSeconds)
        assertEquals(whole, evaluate(foldParts(tracker, r.partition(signals)).state, tracker, now, thresholdSeconds))
    }

    /** One evaluation per open Session after the whole batch was applied; true = Invite. */
    private fun evaluate(state: TrackerState, tracker: SessionTracker, nowMs: Long, thresholdSeconds: Long): List<Boolean> {
        val engine = DefaultInsightEngine(LimitsPolicy(), Fixtures.spy())
        return tracker.openSessions(state, nowMs).map { snap ->
            val input = DecisionInput(
                session = SessionFacts("k", snap.appId, "App", snap.durationSeconds, false),
                thresholdSeconds = thresholdSeconds,
                intentions = listOf(IntentionRef(1, "Read", true)),
                preferredIntentionId = null,
                limits = LimitsState(),
                settings = LimitsSettings(), // 22:00-08:00; BASE_MS is 09:00 UTC and runs stay under 4 hours
                nowMs = nowMs, zone = UTC, language = Language.EN, demo = false,
            )
            engine.decide(input) is Decision.Invite
        }
    }
}
