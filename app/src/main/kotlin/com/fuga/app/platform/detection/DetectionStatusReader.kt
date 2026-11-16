package com.fuga.app.platform.detection

import app.fuga.domain.detection.DetectionInputs
import app.fuga.domain.detection.DetectionPolicy
import app.fuga.domain.detection.DetectionStatus
import app.fuga.domain.detection.DetectionStatusPolicy
import app.fuga.domain.detection.HeartbeatStore
import app.fuga.domain.model.Clock
import com.fuga.app.platform.permissions.PermissionChecker
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

/**
 * Assembles the inputs of [DetectionStatusPolicy] (design "DetectionStatusReader"). [serviceRunning] is the in-process
 * flag set by the Monitor_Service; the heartbeat comes from the checkpoint written by the loop. "Active" needs both a
 * running service and a fresh heartbeat, and never depends on the result of `startForeground()` (4.27). The staleness
 * limit lives in [policy] (injected, PROVISIONAL).
 */
class DetectionStatusReader(
    private val permissions: PermissionChecker,
    private val heartbeat: HeartbeatStore,
    private val clock: Clock,
    private val policy: DetectionPolicy,
    private val serviceRunning: () -> Boolean,
) {
    private val flow = MutableStateFlow(evaluate())
    val status: StateFlow<DetectionStatus> = flow

    /** Re-evaluate. Call after [PermissionChecker.refresh] and on a timer while the Home screen is visible. */
    fun refresh() {
        flow.value = evaluate()
    }

    private fun evaluate(): DetectionStatus {
        val p = permissions.state.value
        return DetectionStatusPolicy.evaluate(
            DetectionInputs(
                usagePermissionGranted = p.usageAccess,
                backgroundRestricted = p.backgroundRestricted,
                serviceRunning = serviceRunning(),
                lastHeartbeatMs = heartbeat.read(),
                nowMs = clock.nowWallMs(),
            ),
            policy,
        )
    }
}
