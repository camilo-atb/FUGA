package app.fuga.domain.rato

import app.fuga.domain.model.Clock
import java.time.ZoneId
import java.time.ZoneOffset

/** A [Clock] the test moves by hand. Wall and monotonic time are separate so a clock change can be simulated. */
class FakeClock(var wallMs: Long = 1_000_000_000_000L, var elapsedMs: Long = 0L) : Clock {
    override fun nowWallMs(): Long = wallMs
    override fun elapsedRealtimeMs(): Long = elapsedMs
    override fun zone(): ZoneId = ZoneOffset.UTC
}

/** In-memory [RatoStore] with the same atomic semantics as the Room transaction: one active Rato at most. */
class InMemoryRatoStore : RatoStore {
    private val lock = Any()
    private val rows = ArrayList<Rato>()
    private var nextId = 1L

    val all: List<Rato> get() = synchronized(lock) { rows.toList() }

    override suspend fun startIfNoneActive(draft: RatoDraft): RatoStartOutcome = synchronized(lock) {
        rows.firstOrNull { it.isActive }?.let { return@synchronized RatoStartOutcome.AlreadyActive(it) }
        val rato = Rato(
            id = nextId++, startedAtMs = draft.startedAtMs, endedAtMs = null, durationSeconds = null,
            startedBy = draft.startedBy, endedBy = null, unclosed = false, intentionId = draft.intentionId,
            spaceId = draft.spaceId, arrivalId = draft.arrivalId, intentionTextSnapshot = draft.intentionTextSnapshot,
            spaceNameSnapshot = draft.spaceNameSnapshot, demo = draft.demo,
        )
        rows += rato
        RatoStartOutcome.Started(rato)
    }

    override suspend fun endActive(endedBy: RatoEndedBy, nowMs: Long): Rato? = synchronized(lock) {
        rows.firstOrNull { it.isActive }?.let { close(it, endedBy, nowMs) }
    }

    override suspend fun closeExpired(nowMs: Long): List<Rato> = synchronized(lock) {
        rows.filter { it.isActive && RatoAutoClose.isExpired(it.startedAtMs, nowMs) }.map { close(it, RatoEndedBy.AUTO_CAP, nowMs) }
    }

    override suspend fun active(): Rato? = synchronized(lock) { rows.firstOrNull { it.isActive } }

    private fun close(row: Rato, endedBy: RatoEndedBy, nowMs: Long): Rato {
        val c = RatoAutoClose.closing(row.startedAtMs, endedBy, nowMs)
        val closed = row.copy(endedAtMs = c.endedAtMs, durationSeconds = c.durationSeconds, endedBy = endedBy, unclosed = c.unclosed)
        rows[rows.indexOf(row)] = closed
        return closed
    }
}
