package app.fuga.domain.detection

/**
 * Operating heartbeat of the Monitor_Service (4.26): one timestamp, no usage data, no package names.
 * The implementation lives in `:app`. `read()` returns null when it was never written.
 */
interface HeartbeatStore {
    /** Called by the monitor loop, at most once per tick. */
    fun write(atMs: Long)

    /** Last written timestamp, or null if never written. */
    fun read(): Long?
}

/** Staleness limit of the heartbeat. Injected, never a literal inside `:domain` (4.27, PENDING: implementation). */
data class DetectionPolicy(val stalenessMs: Long) {
    init {
        require(stalenessMs > 0) { "stalenessMs must be positive" }
    }
}

/** The four states the home screen can show, one at a time (4.35). */
enum class DetectionStatus { ACTIVE, DETECTION_STOPPED, RESTRICTED, PERMISSION_MISSING }

/** Inputs gathered by the platform reader. [lastHeartbeatMs] is null if the heartbeat was never written. */
data class DetectionInputs(
    val usagePermissionGranted: Boolean,
    val backgroundRestricted: Boolean,
    val serviceRunning: Boolean,
    val lastHeartbeatMs: Long?,
    val nowMs: Long,
)

/**
 * Pure derivation of the detection state (design "DetectionStatus", Property 28). Precedence:
 * (1) PERMISSION_MISSING, (2) RESTRICTED, (3) ACTIVE only with a running service and a fresh heartbeat,
 * (4) DETECTION_STOPPED. A negative age after a clock change counts as 0 (CL8). The result of a start call
 * is not an input, by design.
 */
object DetectionStatusPolicy {
    fun evaluate(inputs: DetectionInputs, policy: DetectionPolicy): DetectionStatus {
        if (!inputs.usagePermissionGranted) return DetectionStatus.PERMISSION_MISSING
        if (inputs.backgroundRestricted) return DetectionStatus.RESTRICTED
        val heartbeat = inputs.lastHeartbeatMs
        if (inputs.serviceRunning && heartbeat != null) {
            val age = maxOf(0L, inputs.nowMs - heartbeat)
            if (age <= policy.stalenessMs) return DetectionStatus.ACTIVE
        }
        return DetectionStatus.DETECTION_STOPPED
    }
}
