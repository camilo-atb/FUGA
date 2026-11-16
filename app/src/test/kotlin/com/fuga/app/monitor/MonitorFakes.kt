package com.fuga.app.monitor

import android.app.usage.UsageEvents
import app.fuga.domain.model.Clock
import app.fuga.domain.model.UsageSignal
import com.fuga.app.platform.usage.UsageEventMapper
import com.fuga.app.platform.usage.UsageEventsSource
import java.time.ZoneId

/** One raw platform event, as the fake platform stores it. Test data only. */
data class RawEvent(val atMs: Long, val type: Int, val pkg: String?, val cls: String?)

const val OWN = "own.fuga"

fun resumed(at: Long, pkg: String, cls: String = "Main") = RawEvent(at, UsageEvents.Event.ACTIVITY_RESUMED, pkg, cls)
fun paused(at: Long, pkg: String, cls: String = "Main") = RawEvent(at, UsageEvents.Event.ACTIVITY_PAUSED, pkg, cls)
fun stopped(at: Long, pkg: String, cls: String = "Main") = RawEvent(at, UsageEvents.Event.ACTIVITY_STOPPED, pkg, cls)
fun screenOn(at: Long) = RawEvent(at, UsageEvents.Event.SCREEN_INTERACTIVE, "android", null)
fun screenOff(at: Long) = RawEvent(at, UsageEvents.Event.SCREEN_NON_INTERACTIVE, "android", null)

/**
 * Fake platform with the real `queryEvents` contract: `from` inclusive, `to` exclusive, events in timestamp order, and the
 * same mapper as production. [events] may grow between ticks.
 */
class FakeUsageSource : UsageEventsSource {
    val events = ArrayList<RawEvent>()
    var queries = 0
    var failWith: Exception? = null
    var lastReturned: List<UsageSignal> = emptyList()

    override fun query(fromInclusiveMs: Long, toExclusiveMs: Long, observed: Set<String>): List<UsageSignal> {
        queries++
        failWith?.let { throw it }
        lastReturned = events.filter { it.atMs >= fromInclusiveMs && it.atMs < toExclusiveMs }
            .sortedBy { it.atMs }
            .mapNotNull { UsageEventMapper.map(it.atMs, it.type, it.pkg, it.cls, observed, OWN) }
        return lastReturned
    }
}

class FakeClock(var wall: Long = 0, var elapsed: Long = 0) : Clock {
    override fun nowWallMs() = wall
    override fun elapsedRealtimeMs() = elapsed
    override fun zone(): ZoneId = ZoneId.of("UTC")
}

/** In-memory atomic store: a failed save leaves the previous checkpoint, like the Room transaction. */
class MemoryCheckpointStore(var saved: MonitorCheckpoint? = null) : MonitorCheckpointStore {
    var saves = 0
    var failSaves = false
    var failLoad = false

    override suspend fun load(): MonitorCheckpoint? {
        if (failLoad) error("load")
        return saved
    }

    override suspend fun save(checkpoint: MonitorCheckpoint) {
        if (failSaves) error("save")
        saves++
        saved = checkpoint
    }
}
