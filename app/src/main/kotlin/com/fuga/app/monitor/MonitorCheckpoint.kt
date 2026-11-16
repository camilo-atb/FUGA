package com.fuga.app.monitor

import app.fuga.domain.session.CursorState
import app.fuga.domain.session.EventKey
import app.fuga.domain.session.OpenSession
import app.fuga.domain.session.TrackerState

/**
 * What the loop saves on every tick (D2-N3, design "MonitorCheckpoint"): the cursor, the tracker state and the heartbeat
 * timestamp. Only domain types, so nothing of a non-observed app can be written: [TrackerState] holds Observed_App ids only
 * and [CursorState] holds SHA-256 digests (13.5).
 */
data class MonitorCheckpoint(
    val cursor: CursorState,
    val tracker: TrackerState,
    /** Wall-clock time of the tick that wrote it. Null if never written. */
    val heartbeatMs: Long?,
)

/** Atomic persistence of the checkpoint (task 7.3: "Session and checkpoint saved in one transaction"). */
interface MonitorCheckpointStore {
    suspend fun load(): MonitorCheckpoint?

    /** All three parts are stored together or not at all. */
    suspend fun save(checkpoint: MonitorCheckpoint)
}

/**
 * Text encodings of the checkpoint columns. Plain text, no JSON dependency, no package outside the tracker state.
 *
 * - keys: SHA-256 digests (hex) joined by `,`, sorted so equal sets give equal text.
 * - tracker: first line `L<TAB><lastEventMs or empty>`, then one line per open Session
 *   `S<TAB>appId<TAB>startedAtMs<TAB>lastActiveMs<TAB>0|1`. Observed_App ids never contain a tab or a line break.
 */
object CheckpointCodec {
    fun encodeKeys(keys: Set<EventKey>): String = keys.map { it.digest }.sorted().joinToString(",")

    fun decodeKeys(text: String): Set<EventKey> =
        if (text.isEmpty()) emptySet() else text.split(',').map { EventKey(it) }.toSet()

    fun encodeTracker(state: TrackerState): String {
        val sb = StringBuilder("L\t").append(state.lastEventMs?.toString() ?: "")
        for (appId in state.sessions.keys.sorted()) {
            val s = state.sessions.getValue(appId)
            require(appId.none { it == '\t' || it == '\n' || it == '\r' }) { "invalid app id" }
            sb.append('\n').append("S\t").append(appId).append('\t').append(s.startedAtMs).append('\t')
                .append(s.lastActiveMs).append('\t').append(if (s.inTolerance) '1' else '0')
        }
        return sb.toString()
    }

    fun decodeTracker(text: String): TrackerState {
        val lines = text.split('\n')
        val head = lines.first().split('\t')
        require(head.size == 2 && head[0] == "L") { "bad tracker state" }
        val last = head[1].takeIf { it.isNotEmpty() }?.toLong()
        val sessions = LinkedHashMap<String, OpenSession>()
        for (line in lines.drop(1)) {
            val p = line.split('\t')
            require(p.size == 5 && p[0] == "S") { "bad tracker state" }
            sessions[p[1]] = OpenSession(p[1], p[2].toLong(), p[3].toLong(), p[4] == "1")
        }
        return TrackerState(sessions, last)
    }
}
