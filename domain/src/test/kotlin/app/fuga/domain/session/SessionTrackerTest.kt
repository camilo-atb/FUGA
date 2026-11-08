package app.fuga.domain.session

import app.fuga.domain.model.SessionPolicy
import app.fuga.domain.model.UsageSignal
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class SessionTrackerTest {
    private val tolerance = 30_000L // PROVISIONAL, D2 open (explicit in the test, not read from a constant of the logic)
    private val tracker = SessionTracker(SessionPolicy(tolerance))
    private val a = "pkg.a"

    private fun run(vararg s: UsageSignal) = tracker.apply(tracker.initialState(), s.toList())

    private fun leaveAndReturn(leave: UsageSignal, gap: Long): TrackerStep =
        run(UsageSignal.foreground(1_000, a), leave, UsageSignal.foreground(leave.atMs + gap, a))

    @Test
    fun gapOf29999MsContinues() {
        val step = leaveAndReturn(UsageSignal.background(100_000, a), 29_999)
        assertTrue(step.closed.isEmpty())
        assertEquals(1_000, step.state.sessions.getValue(a).startedAtMs)
    }

    @Test
    fun gapOfExactly30000MsContinues() {
        val step = leaveAndReturn(UsageSignal.background(100_000, a), 30_000)
        assertTrue(step.closed.isEmpty())
        assertEquals(1_000, step.state.sessions.getValue(a).startedAtMs)
    }

    @Test
    fun gapOf30001MsEndsAtTheLeaveTimestampAndOpensANewSession() {
        val step = leaveAndReturn(UsageSignal.background(100_000, a), 30_001)
        assertEquals(listOf(ClosedSession(a, 1_000, 100_000)), step.closed)
        assertEquals(130_001, step.state.sessions.getValue(a).startedAtMs)
    }

    @Test
    fun forcedCloseWithStoppedAndNoPausedUsesTheSameRule() {
        assertTrue(leaveAndReturn(UsageSignal.stopped(100_000, a), 30_000).closed.isEmpty())
        assertEquals(listOf(ClosedSession(a, 1_000, 100_000)), leaveAndReturn(UsageSignal.stopped(100_000, a), 30_001).closed)
    }

    @Test
    fun resumedOfAnotherPackageIsALeave() {
        assertTrue(leaveAndReturn(UsageSignal.foreground(100_000, null), 30_000).closed.isEmpty())
        assertEquals(listOf(ClosedSession(a, 1_000, 100_000)), leaveAndReturn(UsageSignal.foreground(100_000, null), 30_001).closed)
    }

    @Test
    fun firstLeaveTimestampIsKeptWhenSeveralLeaveEventsFollow() {
        val step = run(
            UsageSignal.foreground(0, a), UsageSignal.background(10_000, a), UsageSignal.stopped(12_000, a),
            UsageSignal.foreground(15_000, null), UsageSignal.foreground(50_000, a), // 40 s after the FIRST leave: split
        )
        assertEquals(listOf(ClosedSession(a, 0, 10_000)), step.closed)
    }

    @Test
    fun screenOffEndsAnOpenSessionAtOnceWithNoTolerance() {
        val step = run(UsageSignal.foreground(0, a), UsageSignal.screenNonInteractive(5_000), UsageSignal.foreground(6_000, a))
        assertEquals(listOf(ClosedSession(a, 0, 5_000)), step.closed)
        assertEquals(6_000, step.state.sessions.getValue(a).startedAtMs) // a new Session, never a reopened one
    }

    @Test
    fun screenOffWhileInToleranceClosesAtTheLeaveTimestamp() {
        val step = run(UsageSignal.foreground(0, a), UsageSignal.background(5_000, a), UsageSignal.screenNonInteractive(8_000))
        assertEquals(listOf(ClosedSession(a, 0, 5_000)), step.closed)
        assertTrue(step.state.sessions.isEmpty())
    }

    @Test
    fun screenOnOpensNothingByItself() {
        val step = run(UsageSignal.screenInteractive(1_000))
        assertTrue(step.state.sessions.isEmpty())
        assertTrue(step.closed.isEmpty())
        val after = tracker.apply(step.state, listOf(UsageSignal.foreground(2_000, a)))
        assertEquals(2_000, after.state.sessions.getValue(a).startedAtMs)
    }

    @Test
    fun switchBetweenObservedAppsGivesEachItsOwnSessionAndTolerance() {
        val step = run(UsageSignal.foreground(0, a), UsageSignal.foreground(10_000, "pkg.b"), UsageSignal.foreground(20_000, a))
        assertTrue(step.closed.isEmpty())
        assertEquals(0, step.state.sessions.getValue(a).startedAtMs) // 10 s gap <= tolerance
        assertTrue(step.state.sessions.getValue("pkg.b").inTolerance)
    }

    @Test
    fun durationComesFromEventTimestampsNotPollTime() {
        val step = run(UsageSignal.foreground(0, a), UsageSignal.background(60_000, a))
        // Whatever the poll instant (within the tolerance), the frozen duration is leave - start.
        assertEquals(60_000, tracker.openSessions(step.state, 61_000).single().durationMs)
        assertEquals(60_000, tracker.openSessions(step.state, 89_999).single().durationMs)
        // Expired in tolerance: not listed; settle materializes the closed Session at the leave timestamp.
        assertTrue(tracker.openSessions(step.state, 90_001).isEmpty())
        assertEquals(listOf(ClosedSession(a, 0, 60_000)), tracker.settle(step.state, 90_001).closed)
    }

    @Test
    fun signalsOlderThanTheLastAppliedAreIgnored() {
        val s1 = run(UsageSignal.foreground(100, a))
        val s2 = tracker.apply(s1.state, listOf(UsageSignal.background(50, a)))
        assertEquals(s1.state, s2.state)
    }
}
