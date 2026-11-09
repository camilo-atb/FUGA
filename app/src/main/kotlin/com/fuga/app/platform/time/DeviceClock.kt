package com.fuga.app.platform.time

import android.os.SystemClock
import app.fuga.domain.model.Clock
import java.time.ZoneId

/**
 * Android implementation of the domain [Clock]. Wall time for Session boundaries and local dates,
 * monotonic time only for tick scheduling, and the zone in effect at the moment of the call.
 */
class DeviceClock : Clock {
    override fun nowWallMs(): Long = System.currentTimeMillis()
    override fun elapsedRealtimeMs(): Long = SystemClock.elapsedRealtime()
    override fun zone(): ZoneId = ZoneId.systemDefault()
}
