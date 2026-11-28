package com.fuga.app.data.repo

import androidx.room.withTransaction
import app.fuga.domain.limits.LimitEdits
import app.fuga.domain.limits.LimitsPolicy
import app.fuga.domain.limits.PauseChoice
import app.fuga.domain.model.LimitsState
import com.fuga.app.data.db.FugaDatabase
import kotlinx.coroutines.flow.Flow
import java.time.ZoneId

/**
 * The Person-chosen Pause (8.5, 8.6, 8.13). It reads and writes `paused_until_ms` of the NORMAL `limit_state` row only: the
 * Demo row is never named here. Counters and the other columns are kept as they are.
 */
interface PauseRepository {
    /** The stored end instant of the normal Pause (null: none). It may be in the past; the caller compares with the clock. */
    fun observePausedUntil(): Flow<Long?>

    /** Starts a Pause at [nowMs]: the later of the existing one and the new end (8.5). Returns the stored end, or null if the choice is out of range (nothing written). */
    suspend fun start(choice: PauseChoice, nowMs: Long, zone: ZoneId): Long?

    /** Cancels the Pause: clears only `paused_until_ms` (8.6). */
    suspend fun cancel()
}

class RoomPauseRepository(private val db: FugaDatabase, private val policy: LimitsPolicy = LimitsPolicy()) : PauseRepository {
    private val dao = db.limitState()

    override fun observePausedUntil(): Flow<Long?> = dao.observePausedUntil()

    override suspend fun start(choice: PauseChoice, nowMs: Long, zone: ZoneId): Long? = db.withTransaction {
        if (LimitEdits.pauseUntil(nowMs, zone, choice) == null) return@withTransaction null
        val before = dao.load()?.toDomain() ?: LimitsState()
        val after = policy.startPause(before, choice, nowMs, zone)
        dao.upsert(after.toEntity())
        after.pausedUntilMs
    }

    override suspend fun cancel() {
        db.withTransaction {
            val row = dao.load() ?: return@withTransaction
            dao.upsert(policy.cancelPause(row.toDomain()).toEntity())
        }
    }
}
