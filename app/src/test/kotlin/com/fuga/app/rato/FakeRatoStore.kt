package com.fuga.app.rato

import app.fuga.domain.rato.Rato
import app.fuga.domain.rato.RatoAutoClose
import app.fuga.domain.rato.RatoDraft
import app.fuga.domain.rato.RatoEndedBy
import app.fuga.domain.rato.RatoStartOutcome
import app.fuga.domain.rato.RatoStore
import java.io.IOException

/**
 * Test-only [RatoStore] with the same atomic semantics as the Room transaction (one active Rato at most) and switches to
 * simulate storage errors. The real Room store is covered by `RoomRatoRepositoryTest`.
 */
class FakeRatoStore : RatoStore {
    val all = mutableListOf<Rato>()
    private var nextId = 1L
    var failStart = false
    var failReads = false
    var failEnd = false

    override suspend fun startIfNoneActive(draft: RatoDraft): RatoStartOutcome {
        if (failStart) throw IOException("simulated write failure")
        all.firstOrNull { it.isActive }?.let { return RatoStartOutcome.AlreadyActive(it) }
        val rato = Rato(
            id = nextId++, startedAtMs = draft.startedAtMs, endedAtMs = null, durationSeconds = null,
            startedBy = draft.startedBy, endedBy = null, unclosed = false, intentionId = draft.intentionId,
            spaceId = draft.spaceId, arrivalId = draft.arrivalId, intentionTextSnapshot = draft.intentionTextSnapshot,
            spaceNameSnapshot = draft.spaceNameSnapshot, demo = draft.demo,
        )
        all += rato
        return RatoStartOutcome.Started(rato)
    }

    override suspend fun endActive(endedBy: RatoEndedBy, nowMs: Long): Rato? {
        if (failEnd) throw IOException("simulated write failure")
        return all.firstOrNull { it.isActive }?.let { close(it, endedBy, nowMs) }
    }

    override suspend fun closeExpired(nowMs: Long): List<Rato> {
        if (failReads) throw IOException("simulated read failure")
        return all.filter { it.isActive && RatoAutoClose.isExpired(it.startedAtMs, nowMs) }.map { close(it, RatoEndedBy.AUTO_CAP, nowMs) }
    }

    override suspend fun active(): Rato? {
        if (failReads) throw IOException("simulated read failure")
        return all.firstOrNull { it.isActive }
    }

    private fun close(row: Rato, endedBy: RatoEndedBy, nowMs: Long): Rato {
        val c = RatoAutoClose.closing(row.startedAtMs, endedBy, nowMs)
        val closed = row.copy(endedAtMs = c.endedAtMs, durationSeconds = c.durationSeconds, endedBy = endedBy, unclosed = c.unclosed)
        all[all.indexOf(row)] = closed
        return closed
    }
}
