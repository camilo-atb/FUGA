package app.fuga.domain.session

import app.fuga.domain.model.PollingConfig

/**
 * Pure tick scheduling on the MONOTONIC clock (D2-N5). It never sleeps and never reads a clock: the loop passes
 * `Clock.elapsedRealtimeMs()` values and does its own waiting. Wall-clock values never enter here.
 *
 * Values in [config] are injected (PROVISIONAL, D2 open; slow interval and minimum wait [PENDING: PoC-3, PoC-4]).
 */
class TickScheduler(val config: PollingConfig) {

    /**
     * Delay to wait before the next tick.
     *
     * @param lastTickStartedElapsedMs monotonic time at which the previous tick started.
     * @param nowElapsedMs monotonic time now.
     * @param observedAppInForeground true -> `intervalMs`; false -> `slowIntervalMs` (or `intervalMs` if none).
     *
     * Aims at a fixed cadence (previous start + interval), never less than `minWaitMs`, never negative. If the
     * monotonic time appears to go backwards, it waits one full interval.
     */
    fun nextDelayMs(lastTickStartedElapsedMs: Long, nowElapsedMs: Long, observedAppInForeground: Boolean): Long {
        val interval = if (observedAppInForeground) config.intervalMs else (config.slowIntervalMs ?: config.intervalMs)
        if (nowElapsedMs < lastTickStartedElapsedMs) return maxOf(interval, config.minWaitMs)
        val remaining = lastTickStartedElapsedMs + interval - nowElapsedMs
        return maxOf(remaining, config.minWaitMs, 0L)
    }
}
