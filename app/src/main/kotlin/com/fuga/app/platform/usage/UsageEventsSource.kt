package com.fuga.app.platform.usage

import android.app.usage.UsageEvents
import android.app.usage.UsageStatsManager
import android.content.Context
import app.fuga.domain.model.UsageSignal

/**
 * Port over `UsageStatsManager.queryEvents` (design "UsageEventsSource", task 7.1). It returns domain [UsageSignal]s in
 * the order the platform delivers them.
 *
 * Privacy (4.10, 13.5): the package and class of every non-observed app are replaced by `null` HERE, so the domain never
 * sees them. The source keeps no state, stores nothing and applies no deduplication (the loop does, with the cursor).
 *
 * `queryEvents(from, to)` includes `from` and excludes `to` (PoC-1).
 */
interface UsageEventsSource {
    /** May throw [SecurityException] when the Usage_Permission is gone; the loop catches it. */
    fun query(fromInclusiveMs: Long, toExclusiveMs: Long, observed: Set<String>): List<UsageSignal>
}

/**
 * Pure event mapping (PoC-1 event list, PROVISIONAL, single device). Event type numbers come from the platform constants.
 *
 * | Platform event | Observed app | Any other package |
 * |---|---|---|
 * | ACTIVITY_RESUMED | FOREGROUND(app, class) | FOREGROUND(null, null): the anonymous "another app" signal |
 * | ACTIVITY_PAUSED | BACKGROUND(app, class) | dropped |
 * | ACTIVITY_STOPPED | STOPPED(app, class) | dropped |
 * | SCREEN_INTERACTIVE / SCREEN_NON_INTERACTIVE | carry no app | same |
 *
 * Every other type (STANDBY_BUCKET_CHANGED, NOTIFICATION_*, FOREGROUND_SERVICE_*, USER_INTERACTION, KEYGUARD_*, ...)
 * is ignored. FUGA's own package is never observed, even if it were in [observed].
 */
object UsageEventMapper {
    fun map(
        atMs: Long,
        eventType: Int,
        packageName: String?,
        className: String?,
        observed: Set<String>,
        ownPackage: String,
    ): UsageSignal? {
        val app = packageName?.takeIf { it != ownPackage && it in observed }
        return when (eventType) {
            UsageEvents.Event.ACTIVITY_RESUMED -> UsageSignal.foreground(atMs, app, if (app != null) className else null)
            UsageEvents.Event.ACTIVITY_PAUSED -> app?.let { UsageSignal.background(atMs, it, className) }
            UsageEvents.Event.ACTIVITY_STOPPED -> app?.let { UsageSignal.stopped(atMs, it, className) }
            UsageEvents.Event.SCREEN_INTERACTIVE -> UsageSignal.screenInteractive(atMs)
            UsageEvents.Event.SCREEN_NON_INTERACTIVE -> UsageSignal.screenNonInteractive(atMs)
            else -> null
        }
    }
}

/** `UsageStatsManager` implementation. Events are mapped one by one and are never stored or logged. */
class AndroidUsageEventsSource(context: Context) : UsageEventsSource {
    private val appContext = context.applicationContext
    private val manager = appContext.getSystemService(UsageStatsManager::class.java)

    override fun query(fromInclusiveMs: Long, toExclusiveMs: Long, observed: Set<String>): List<UsageSignal> {
        if (toExclusiveMs <= fromInclusiveMs) return emptyList()
        val events = manager?.queryEvents(fromInclusiveMs, toExclusiveMs) ?: return emptyList()
        val own = appContext.packageName
        val event = UsageEvents.Event()
        val out = ArrayList<UsageSignal>()
        while (events.hasNextEvent()) {
            events.getNextEvent(event)
            UsageEventMapper.map(event.timeStamp, event.eventType, event.packageName, event.className, observed, own)
                ?.let(out::add)
        }
        return out
    }
}
