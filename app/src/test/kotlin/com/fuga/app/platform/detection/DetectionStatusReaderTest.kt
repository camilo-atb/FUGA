package com.fuga.app.platform.detection

import app.fuga.domain.detection.DetectionPolicy
import app.fuga.domain.detection.DetectionStatus
import app.fuga.domain.home.PermissionsState
import app.fuga.domain.model.Clock
import com.fuga.app.monitor.CheckpointHeartbeatStore
import com.fuga.app.platform.permissions.PermissionChecker
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Test
import java.time.ZoneId

/**
 * The reader with fakes (7.8, 7.10). The truth table of the pure policy is Property 28 in `:domain`; here the reader must
 * feed it the real inputs: permission state, service flag, heartbeat age and the injected staleness limit.
 */
class DetectionStatusReaderTest {
    private class FakePermissions(initial: PermissionsState) : PermissionChecker {
        val flow = MutableStateFlow(initial)
        override val state: StateFlow<PermissionsState> = flow
        override fun refresh() = Unit
    }

    private class MutableClock(var wall: Long) : Clock {
        override fun nowWallMs() = wall
        override fun elapsedRealtimeMs() = 5L
        override fun zone(): ZoneId = ZoneId.of("UTC")
    }

    private val granted = PermissionsState(usageAccess = true, notifications = true, batteryExemption = false, backgroundRestricted = false)
    private val staleness = 30_000L

    private class Rig(
        val permissions: FakePermissions,
        val clock: MutableClock = MutableClock(1_000_000L),
        val heartbeat: CheckpointHeartbeatStore = CheckpointHeartbeatStore(),
        var running: Boolean = true,
        staleness: Long,
    ) {
        val reader = DetectionStatusReader(permissions, heartbeat, clock, DetectionPolicy(staleness)) { running }
    }

    private fun rig(p: PermissionsState = granted) = Rig(FakePermissions(p), staleness = staleness)

    @Test
    fun noHeartbeatIsNeverActiveEvenWithARunningService() {
        val r = rig()
        r.reader.refresh()
        assertNull(r.heartbeat.read())
        assertEquals(DetectionStatus.DETECTION_STOPPED, r.reader.status.value)
    }

    @Test
    fun aFreshHeartbeatAndARunningServiceIsActive() {
        val r = rig()
        r.heartbeat.write(r.clock.wall - 5_000)
        r.reader.refresh()
        assertEquals(DetectionStatus.ACTIVE, r.reader.status.value)
    }

    @Test
    fun theStalenessLimitIsInclusiveAndInjected() {
        val r = rig()
        r.heartbeat.write(r.clock.wall - staleness)
        r.reader.refresh()
        assertEquals(DetectionStatus.ACTIVE, r.reader.status.value)
        r.clock.wall += 1
        r.reader.refresh()
        assertEquals(DetectionStatus.DETECTION_STOPPED, r.reader.status.value)

        val strict = Rig(FakePermissions(granted), staleness = 5_000)
        strict.heartbeat.write(strict.clock.wall - 6_000)
        strict.reader.refresh()
        assertEquals(DetectionStatus.DETECTION_STOPPED, strict.reader.status.value)
    }

    @Test
    fun aFreshHeartbeatWithoutARunningServiceIsStopped() {
        val r = rig()
        r.running = false
        r.heartbeat.write(r.clock.wall)
        r.reader.refresh()
        assertEquals(DetectionStatus.DETECTION_STOPPED, r.reader.status.value)
    }

    @Test
    fun aHeartbeatFromAnotherProcessWithoutAServiceHereIsStopped() {
        // Primed from the stored checkpoint after a process start; the service flag is false in the new process.
        val r = rig()
        r.running = false
        r.heartbeat.prime(r.clock.wall - 1_000)
        r.reader.refresh()
        assertEquals(DetectionStatus.DETECTION_STOPPED, r.reader.status.value)
    }

    @Test
    fun permissionAndRestrictedTakePrecedenceAndFollowRefresh() {
        val r = rig(PermissionsState(false, true, true, true))
        r.heartbeat.write(r.clock.wall)
        r.reader.refresh()
        assertEquals(DetectionStatus.PERMISSION_MISSING, r.reader.status.value)
        r.permissions.flow.value = PermissionsState(true, true, true, true)
        r.reader.refresh()
        assertEquals(DetectionStatus.RESTRICTED, r.reader.status.value)
        r.permissions.flow.value = PermissionsState(true, true, true, false)
        r.reader.refresh()
        assertEquals(DetectionStatus.ACTIVE, r.reader.status.value)
    }

    @Test
    fun aClockChangeToThePastCountsTheAgeAsZero() {
        val r = rig()
        r.heartbeat.write(r.clock.wall + 3_600_000)
        r.reader.refresh()
        assertEquals(DetectionStatus.ACTIVE, r.reader.status.value)
    }

    @Test
    fun theHeartbeatViewKeepsTheNewestWriteAndPrimeNeverOverwritesIt() {
        val h = CheckpointHeartbeatStore()
        assertNull(h.read())
        h.prime(10)
        assertEquals(10L, h.read())
        h.write(20)
        h.prime(5)
        assertEquals(20L, h.read())
    }
}
