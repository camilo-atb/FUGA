package com.fuga.app.monitor

import androidx.room.withTransaction
import app.fuga.domain.detection.HeartbeatStore
import app.fuga.domain.session.CursorState
import com.fuga.app.data.db.FugaDatabase
import com.fuga.app.data.db.MonitorCheckpointEntity

/**
 * Room implementation of [MonitorCheckpointStore]: cursor, tracker state and heartbeat go into the single
 * `monitor_checkpoint` row inside ONE transaction. The API accepts only domain types, so nothing of a non-observed app can
 * be written (13.5).
 *
 * @param beforeCommit runs inside the transaction after the write; a test seam to prove the rollback. Production passes nothing.
 */
class RoomMonitorCheckpointStore(
    private val db: FugaDatabase,
    private val beforeCommit: () -> Unit = {},
) : MonitorCheckpointStore {
    private val dao = db.monitorCheckpoint()

    override suspend fun load(): MonitorCheckpoint? {
        val row = dao.load() ?: return null
        // A row that cannot be decoded is treated as "no checkpoint": detection starts again from now.
        return try {
            MonitorCheckpoint(
                cursor = CursorState(row.cursorMs, CheckpointCodec.decodeKeys(row.keysAtCursor)),
                tracker = CheckpointCodec.decodeTracker(row.trackerState),
                heartbeatMs = row.heartbeatMs,
            )
        } catch (_: IllegalArgumentException) {
            null
        }
    }

    override suspend fun save(checkpoint: MonitorCheckpoint) {
        val row = MonitorCheckpointEntity(
            cursorMs = checkpoint.cursor.cursorMs,
            keysAtCursor = CheckpointCodec.encodeKeys(checkpoint.cursor.keysAtCursor),
            trackerState = CheckpointCodec.encodeTracker(checkpoint.tracker),
            heartbeatMs = checkpoint.heartbeatMs,
        )
        db.withTransaction {
            dao.upsert(row)
            beforeCommit()
        }
    }

    /** The persisted heartbeat, used once at start-up to prime [CheckpointHeartbeatStore]. */
    suspend fun readHeartbeat(): Long? = dao.heartbeat()
}

/**
 * The [HeartbeatStore] view of the checkpoint row (task 7.10). The loop writes the heartbeat INSIDE the checkpoint
 * transaction; this object is told only after that commit succeeded ([write]), so a tick whose save failed leaves no
 * heartbeat. [read] is synchronous and in memory, so the UI can poll it cheaply; [prime] loads the persisted value once
 * after a process start. One timestamp: no usage data, no package names.
 */
class CheckpointHeartbeatStore : HeartbeatStore {
    @Volatile
    private var last: Long? = null

    override fun write(atMs: Long) {
        last = atMs
    }

    override fun read(): Long? = last

    /** Sets the persisted value unless a newer one was already written in this process. */
    fun prime(persistedMs: Long?) {
        if (last == null) last = persistedMs
    }
}
