package app.fuga.domain.session

import app.fuga.domain.model.SessionPolicy
import app.fuga.domain.model.UsageSignal
import app.fuga.domain.support.propRandom
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import kotlin.random.Random

class CursorTest {
    private val tracker = SessionTracker(SessionPolicy(30_000))

    /** Stream in timestamp order with many ties and distinct keys (same ms, different type/package/class). */
    private fun tiedStream(r: Random): List<UsageSignal> {
        var t = 5_000L
        val out = ArrayList<UsageSignal>()
        repeat(r.nextInt(0, 40)) {
            if (r.nextInt(3) == 0) t += r.nextLong(1, 40_000)
            val app = listOf("pkg.a", "pkg.b").random(r)
            val cls = listOf("C1", "C2", null).random(r)
            out += when (r.nextInt(5)) {
                0, 1 -> UsageSignal.foreground(t, app, cls)
                2 -> UsageSignal.background(t, app, cls)
                3 -> UsageSignal.stopped(t, app, cls)
                else -> if (r.nextBoolean()) UsageSignal.foreground(t, null) else UsageSignal.screenNonInteractive(t)
            }
        }
        return out.distinctBy { listOf(it.atMs, it.kind, it.appId, it.className) } // unique keys (see the merge example test)
    }

    // Feature: fuga-mvp, Property 26: Deduplication at the cursor keeps legitimate events
    // **Validates: Requirements 4.2, 4.7**
    @Test
    fun property26_dedupKeepsLegitimateEvents() = propRandom { r ->
        val stream = tiedStream(r)
        // Three ticks; each sees a longer prefix of the stream (events can appear late, even at the cursor millisecond).
        val cuts = List(3) { r.nextInt(0, stream.size + 1) }.sorted()
        var cursor = CursorState(0)
        var state = tracker.initialState()
        val keptAll = ArrayList<UsageSignal>()
        for (cut in cuts) {
            val seen = stream.take(cut)
            val query = seen.filter { it.atMs >= cursor.cursorMs } // inclusive of the cursor timestamp, stream order
            val kept = Cursor.dedupAtCursor(cursor, query)
            // Removes exactly the repeats of keys already processed at the cursor timestamp, and nothing else.
            val removed = query.filterNot { e -> kept.any { it === e } }
            for (e in removed) {
                assertEquals(cursor.cursorMs, e.atMs)
                assertTrue(EventKey.of(e) in cursor.keysAtCursor)
            }
            for (e in query) if (e.atMs != cursor.cursorMs) assertTrue(kept.any { it === e }, "event after the cursor was dropped")
            keptAll += kept
            state = tracker.apply(state, kept).state
            val next = Cursor.advanceToLatest(cursor, kept)
            // Key set: only the keys at the cursor timestamp, and nothing from the previous timestamp after an advance.
            val expectedKeys = seen.filter { it.atMs == next.cursorMs }.map { EventKey.of(it) }.toSet()
            assertEquals(if (seen.isEmpty()) emptySet() else expectedKeys, next.keysAtCursor)
            if (next.cursorMs > cursor.cursorMs) assertTrue(next.keysAtCursor.none { it in cursor.keysAtCursor }, "key set not cleared on advance")
            cursor = next
        }
        // The deduplicated feed equals the stream seen so far, once.
        assertEquals(stream.take(cuts.last()), keptAll)
        assertEquals(tracker.apply(tracker.initialState(), stream.take(cuts.last())).state, state)
    }

    @Test
    fun repeatedIdenticalEventAtBoundaryIsRemoved() {
        val e = UsageSignal.foreground(1_000, "pkg.a", "C1")
        val c = Cursor.advanceToLatest(CursorState(0), listOf(e))
        assertEquals(1_000, c.cursorMs)
        assertEquals(emptyList<UsageSignal>(), Cursor.dedupAtCursor(c, listOf(e)))
    }

    @Test
    fun legitimateSameTimestampEventsWithDifferentTypePackageOrClassAreKept() {
        val seen = UsageSignal.foreground(1_000, "pkg.a", "C1")
        val c = Cursor.advanceToLatest(CursorState(0), listOf(seen))
        val other = listOf(
            UsageSignal.background(1_000, "pkg.a", "C1"), // type differs
            UsageSignal.foreground(1_000, "pkg.b", "C1"), // package differs
            UsageSignal.foreground(1_000, "pkg.a", "C2"), // class differs
        )
        assertEquals(other, Cursor.dedupAtCursor(c, listOf(seen) + other))
    }

    @Test
    fun eventsAfterTheCursorAreNeverFiltered() {
        val e = UsageSignal.foreground(1_000, "pkg.a", "C1")
        val c = Cursor.advanceToLatest(CursorState(0), listOf(e))
        val later = UsageSignal.foreground(1_001, "pkg.a", "C1") // same type/package/class, later timestamp
        assertEquals(listOf(later), Cursor.dedupAtCursor(c, listOf(e, later)))
    }

    @Test
    fun keySetIsClearedWhenTheCursorAdvances() {
        val e1 = UsageSignal.foreground(1_000, "pkg.a", "C1")
        val e2 = UsageSignal.background(2_000, "pkg.a", "C1")
        val c1 = Cursor.advanceToLatest(CursorState(0), listOf(e1))
        assertEquals(setOf(EventKey.of(e1)), c1.keysAtCursor)
        val c2 = Cursor.advanceToLatest(c1, listOf(e2))
        assertEquals(2_000, c2.cursorMs)
        assertEquals(setOf(EventKey.of(e2)), c2.keysAtCursor)
        // A tick with no new event keeps the cursor and its keys.
        assertEquals(c2, Cursor.advanceToLatest(c2, emptyList()))
    }

    @Test
    fun trulyIdenticalEventsAtTheBoundaryAreMerged_documentedResidualRisk() {
        val e = UsageSignal.foreground(1_000, "pkg.a", "C1")
        val c = Cursor.advanceToLatest(CursorState(0), listOf(e))
        assertEquals(emptyList<UsageSignal>(), Cursor.dedupAtCursor(c, listOf(e, e)))
    }

    @Test
    fun persistedKeysHoldNoPackageOrClassNames() {
        val key = EventKey.of(UsageSignal.foreground(1_000, "com.example.secretapp", "SecretActivity"))
        assertTrue(key.digest.matches(Regex("[0-9a-f]{64}")))
    }

    @Test
    fun cursorNeverMovesBackwards() {
        val ex = runCatching { Cursor.advance(CursorState(10), emptyList(), 9) }.exceptionOrNull()
        assertTrue(ex is IllegalArgumentException)
    }
}
