package app.fuga.domain.session

import app.fuga.domain.model.PollingConfig
import app.fuga.domain.model.SessionPolicy
import app.fuga.domain.model.ThresholdConfig
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertThrows
import org.junit.jupiter.api.Test

class TickSchedulerTest {
    @Test
    fun waitsTheRestOfTheIntervalOnTheMonotonicClock() {
        val s = TickScheduler(PollingConfig(intervalMs = 10_000))
        assertEquals(7_000, s.nextDelayMs(lastTickStartedElapsedMs = 100_000, nowElapsedMs = 103_000, observedAppInForeground = true))
        assertEquals(0, s.nextDelayMs(100_000, 110_000, true))
        assertEquals(0, s.nextDelayMs(100_000, 150_000, true)) // late tick: run at once
    }

    @Test
    fun slowIntervalAndMinimumWaitAreParameters() {
        val s = TickScheduler(PollingConfig(intervalMs = 1_000, slowIntervalMs = 30_000, minWaitMs = 500))
        assertEquals(30_000, s.nextDelayMs(0, 0, observedAppInForeground = false))
        assertEquals(500, s.nextDelayMs(0, 900, observedAppInForeground = true)) // never below the minimum
        assertEquals(1_000, TickScheduler(PollingConfig(1_000)).nextDelayMs(0, 0, false)) // no slow interval: same as normal
    }

    @Test
    fun aMonotonicClockThatGoesBackwardsWaitsOneInterval() {
        assertEquals(10_000, TickScheduler(PollingConfig(10_000)).nextDelayMs(5_000, 1_000, true))
    }

    @Test
    fun provisionalValuesAreOnlyDefaultsOfInjectedConfigs() {
        assertEquals(10_000, PollingConfig.provisionalNormal().intervalMs)
        assertEquals(1_000, PollingConfig.provisionalDemo().intervalMs)
        assertEquals(30_000, SessionPolicy().toleranceMs)
        assertEquals(30_000, SessionPolicy(30_000).toleranceMs)
        assertEquals(5, SessionPolicy(5).toleranceMs)
        assertThrows(IllegalArgumentException::class.java) { SessionPolicy(-1) }
        assertEquals(15, ThresholdConfig().defaultMinutes)
        assertEquals(15, ThresholdConfig().demoThresholdSeconds)
        assertEquals(20, ThresholdConfig(defaultMinutes = 20).defaultMinutes)
    }
}
