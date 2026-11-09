package com.fuga.app.platform.detection

import app.fuga.domain.detection.DetectionPolicy
import app.fuga.domain.detection.DetectionStatus
import app.fuga.domain.home.PermissionsState
import app.fuga.domain.model.Clock
import com.fuga.app.platform.permissions.PermissionChecker
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNotEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Test
import java.time.ZoneId

/** The reader of Increment C has no service and no heartbeat, so ACTIVE must be impossible. */
class DetectionStatusReaderTest {
    private class FakePermissions(initial: PermissionsState) : PermissionChecker {
        val flow = MutableStateFlow(initial)
        override val state: StateFlow<PermissionsState> = flow
        override fun refresh() = Unit
    }

    private val clock = object : Clock {
        override fun nowWallMs() = 1_000_000L
        override fun elapsedRealtimeMs() = 5L
        override fun zone(): ZoneId = ZoneId.of("UTC")
    }

    private fun reader(p: FakePermissions) =
        DetectionStatusReader(p, NeverWrittenHeartbeatStore(), clock, DetectionPolicy(30_000))

    @Test
    fun neverActiveForAnyPermissionCombination() {
        for (bits in 0 until 8) {
            val p = FakePermissions(PermissionsState(bits and 1 != 0, bits and 2 != 0, bits and 4 != 0, backgroundRestricted = bits and 4 != 0))
            val r = reader(p)
            assertNotEquals(DetectionStatus.ACTIVE, r.status.value, "bits=$bits")
            r.refresh()
            assertNotEquals(DetectionStatus.ACTIVE, r.status.value, "bits=$bits")
        }
    }

    @Test
    fun reportsTheThreeHonestStatesAndRefreshFollowsPermissions() {
        val p = FakePermissions(PermissionsState(false, true, true, false))
        val r = reader(p)
        assertEquals(DetectionStatus.PERMISSION_MISSING, r.status.value)
        p.flow.value = PermissionsState(true, true, true, false)
        r.refresh()
        assertEquals(DetectionStatus.DETECTION_STOPPED, r.status.value)
        p.flow.value = PermissionsState(true, true, true, true)
        r.refresh()
        assertEquals(DetectionStatus.RESTRICTED, r.status.value)
    }

    @Test
    fun theHeartbeatStoreOfThisBuildIsNeverWritten() {
        val store = NeverWrittenHeartbeatStore()
        store.write(123L)
        assertNull(store.read())
    }
}
