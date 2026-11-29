package com.fuga.app.data.repo

import androidx.room.withTransaction
import app.fuga.domain.rato.Rato
import app.fuga.domain.rato.RatoAutoClose
import app.fuga.domain.rato.RatoDraft
import app.fuga.domain.rato.RatoEndedBy
import app.fuga.domain.rato.RatoStartOutcome
import app.fuga.domain.rato.RatoStartedBy
import app.fuga.domain.rato.RatoStore
import com.fuga.app.data.db.FugaDatabase
import com.fuga.app.data.db.RatoEntity
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

/**
 * Rato store (D32, requirement 18, tasks 20.3 and 20.4). The start instant in Room is the single source of truth for an
 * active Rato (18.7): nothing is kept in memory, so closing the app or losing the process changes nothing.
 *
 * The domain use cases (`StartRato`, `EndRato`, `ObserveActiveRato`) own the injected Clock and pass instants in. Every
 * function here is one Room transaction. Closing always goes through [RatoAutoClose.closing], so the duration (negative gives 0),
 * the 12-hour `AUTO_CAP` and the `unclosed` flag are computed in one place. The Intention text and the Space name copied at the
 * start are never logged.
 */
class RatoRepository(private val db: FugaDatabase) : RatoStore {
    private val dao = db.ratos()

    override suspend fun startIfNoneActive(draft: RatoDraft): RatoStartOutcome = db.withTransaction {
        val entity = RatoEntity(
            startedAtMs = draft.startedAtMs,
            endedAtMs = null,
            durationSeconds = null,
            startedBy = draft.startedBy.name,
            endedBy = null,
            unclosed = false,
            intentionId = draft.intentionId,
            spaceId = draft.spaceId,
            arrivalId = draft.arrivalId,
            intentionTextSnapshot = draft.intentionTextSnapshot,
            spaceNameSnapshot = draft.spaceNameSnapshot,
            demo = draft.demo,
        )
        val id = dao.startIfNoneActive(entity)
        if (id < 0) {
            RatoStartOutcome.AlreadyActive(dao.active()!!.toDomain())
        } else {
            RatoStartOutcome.Started(dao.byId(id)!!.toDomain())
        }
    }

    /**
     * Closes the active Rato. Defensive rule: if a corrupt state ever had several active rows, all are closed at [nowMs] and the
     * newest is returned.
     */
    override suspend fun endActive(endedBy: RatoEndedBy, nowMs: Long): Rato? = db.withTransaction {
        val active = dao.allActive()
        active.forEach { closeRow(it, endedBy, nowMs) }
        active.firstOrNull()?.let { dao.byId(it.id)!!.toDomain() }
    }

    override suspend fun closeExpired(nowMs: Long): List<Rato> = db.withTransaction {
        dao.allActive()
            .filter { RatoAutoClose.isExpired(it.startedAtMs, nowMs) }
            .map { closeRow(it, RatoEndedBy.AUTO_CAP, nowMs); dao.byId(it.id)!!.toDomain() }
    }

    override suspend fun active(): Rato? = dao.active()?.toDomain()

    /** The active Rato as a Flow over the same rows (Home and the active-Rato screen read it). */
    fun observeActive(): Flow<Rato?> = dao.observeActive().map { it?.toDomain() }

    suspend fun count(): Int = dao.count()

    private suspend fun closeRow(row: RatoEntity, endedBy: RatoEndedBy, nowMs: Long) {
        val c = RatoAutoClose.closing(row.startedAtMs, endedBy, nowMs)
        dao.close(row.id, c.endedAtMs, c.durationSeconds, endedBy.name, c.unclosed)
    }
}

private fun RatoEntity.toDomain() = Rato(
    id = id,
    startedAtMs = startedAtMs,
    endedAtMs = endedAtMs,
    durationSeconds = durationSeconds,
    startedBy = RatoStartedBy.valueOf(startedBy),
    endedBy = endedBy?.let { RatoEndedBy.valueOf(it) },
    unclosed = unclosed,
    intentionId = intentionId,
    spaceId = spaceId,
    arrivalId = arrivalId,
    intentionTextSnapshot = intentionTextSnapshot,
    spaceNameSnapshot = spaceNameSnapshot,
    demo = demo,
)
