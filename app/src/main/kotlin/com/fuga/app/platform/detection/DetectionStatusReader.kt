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
 * Heartbeat store of Increment C. No Monitor_Service exists yet, so nothing ever writes it: [read] is
 * always null, which is the truth. The real store arrives with the service (task 7.10, HOLD). [write] is a
 * no-op so no false heartbeat can ever exist.
 */
class NeverWrittenHeartbeatStore : HeartbeatStore {
    override fun write(atMs: Long) = Unit
    override fun read(): Long? = null
}

/**
 * Assembles the inputs of [DetectionStatusPolicy] (design "DetectionStatusReader"). [serviceRunning] is
 * `false` in this build because there is no service to ask; it is a parameter, not a decision of the reader.
 * With these inputs the result can only be PERMISSION_MISSING, RESTRICTED or DETECTION_STOPPED, never ACTIVE.
 */
class DetectionStatusReader(
    private val permissions: PermissionChecker,
    private val heartbeat: HeartbeatStore,
    private val clock: Clock,
    private val policy: DetectionPolicy,
    private val serviceRunning: () -> Boolean = { false },
) {
    private val flow = MutableStateFlow(evaluate())
    val status: StateFlow<DetectionStatus> = flow

    /** Re-evaluate. Call after [PermissionChecker.refresh]. */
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
