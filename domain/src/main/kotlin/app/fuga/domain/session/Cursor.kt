package app.fuga.domain.session

import app.fuga.domain.model.Hex
import app.fuga.domain.model.UsageSignal
import java.security.MessageDigest

/**
 * Deduplication key `(timeStamp, eventType, packageName, className)` (D2-N2), stored as a SHA-256 digest of the
 * tuple. The digest has the same equality semantics as the tuple, and the persisted [CursorState] therefore holds
 * no package or class name (no raw usage events are persisted, 13.5).
 */
@JvmInline
value class EventKey(val digest: String) {
    companion object {
        fun of(s: UsageSignal): EventKey {
            val md = MessageDigest.getInstance("SHA-256")
            // Length-prefixed fields: no ambiguity between ("ab","c") and ("a","bc"); null differs from "".
            fun put(text: String?) {
                if (text == null) {
                    md.update(byteArrayOf(0))
                } else {
                    val b = text.toByteArray(Charsets.UTF_8)
                    md.update(byteArrayOf(1))
                    md.update(b.size.toString().toByteArray(Charsets.UTF_8))
                    md.update(byteArrayOf(':'.code.toByte()))
                    md.update(b)
                }
            }
            put(s.atMs.toString())
            put(s.kind.name)
            put(s.appId)
            put(s.className)
            return EventKey(Hex.encode(md.digest()))
        }
    }
}

/**
 * Persisted cursor (D2-N3: saved on every tick, even if nothing changed).
 *
 * @property cursorMs timestamp from which the next query starts (inclusive).
 * @property keysAtCursor keys of the events already processed whose timestamp equals [cursorMs]. Never holds a key of
 *   another timestamp.
 */
data class CursorState(val cursorMs: Long, val keysAtCursor: Set<EventKey> = emptySet())

/** Persistence port for the cursor. Implemented in `:app`; the domain only declares it. */
interface CursorStore {
    /** Returns the stored cursor, or null on first run. */
    fun load(): CursorState?

    /** Called on every tick. */
    fun save(state: CursorState)
}

object Cursor {
    /**
     * Removes exactly the repeats introduced by the inclusive query boundary: an event is dropped only if its
     * timestamp equals the cursor and its key is already in the key set. Every other event is kept, including
     * events at the cursor timestamp whose type, package or class differ. Order is preserved.
     *
     * Residual risk (documented): two truly identical events (same key) in the same millisecond are merged.
     */
    fun dedupAtCursor(cursor: CursorState, events: List<UsageSignal>): List<UsageSignal> {
        if (cursor.keysAtCursor.isEmpty()) return events
        return events.filter { !(it.atMs == cursor.cursorMs && EventKey.of(it) in cursor.keysAtCursor) }
    }

    /**
     * Moves the cursor to [newCursorMs] (never backwards) after the [kept] (deduplicated) batch was applied.
     * When the cursor advances, the key set is cleared and rebuilt only from [kept] events at the new timestamp
     * (they come back in the next inclusive query). When it stays, the new keys at that timestamp are added.
     */
    fun advance(cursor: CursorState, kept: List<UsageSignal>, newCursorMs: Long): CursorState {
        require(newCursorMs >= cursor.cursorMs) { "the cursor never moves backwards" }
        val atNew = kept.asSequence().filter { it.atMs == newCursorMs }.map { EventKey.of(it) }.toSet()
        val keys = if (newCursorMs == cursor.cursorMs) cursor.keysAtCursor + atNew else atNew
        return CursorState(newCursorMs, keys)
    }

    /** [advance] to the newest timestamp seen (or stay if [kept] is empty). */
    fun advanceToLatest(cursor: CursorState, kept: List<UsageSignal>): CursorState =
        advance(cursor, kept, maxOf(cursor.cursorMs, kept.maxOfOrNull { it.atMs } ?: cursor.cursorMs))
}
