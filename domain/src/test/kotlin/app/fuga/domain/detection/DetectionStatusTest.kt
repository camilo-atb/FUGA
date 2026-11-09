package app.fuga.domain.detection

import app.fuga.domain.support.prop
import app.fuga.domain.support.propRandom
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNotEquals
import org.junit.jupiter.api.Assertions.assertThrows
import org.junit.jupiter.api.Test
import io.kotest.property.arbitrary.arbitrary
import kotlin.random.Random

class DetectionStatusTest {
    private val policy = DetectionPolicy(stalenessMs = 30_000)
    private val now = 1_000_000L

    private fun inputs(
        usage: Boolean = true, restricted: Boolean = false, running: Boolean = true,
        heartbeat: Long? = now, at: Long = now,
    ) = DetectionInputs(usage, restricted, running, heartbeat, at)

    private fun eval(i: DetectionInputs, p: DetectionPolicy = policy) = DetectionStatusPolicy.evaluate(i, p)

    // --- Examples: precedence ---

    @Test
    fun missingUsagePermissionWinsOverEverything() {
        assertEquals(DetectionStatus.PERMISSION_MISSING, eval(inputs(usage = false, restricted = true)))
        assertEquals(DetectionStatus.PERMISSION_MISSING, eval(inputs(usage = false, running = false, heartbeat = null)))
    }

    @Test
    fun restrictedWinsOverFreshHeartbeat() {
        assertEquals(DetectionStatus.RESTRICTED, eval(inputs(restricted = true)))
    }

    @Test
    fun freshHeartbeatWithRunningServiceIsActive() {
        assertEquals(DetectionStatus.ACTIVE, eval(inputs()))
    }

    @Test
    fun neverWrittenHeartbeatIsStoppedEvenIfServiceFlagIsTrue() {
        assertEquals(DetectionStatus.DETECTION_STOPPED, eval(inputs(heartbeat = null)))
    }

    @Test
    fun noServiceIsStoppedEvenWithFreshHeartbeat() {
        assertEquals(DetectionStatus.DETECTION_STOPPED, eval(inputs(running = false)))
    }

    // --- Examples: staleness boundary ---

    @Test
    fun ageEqualToStalenessIsActiveAndOneMoreIsStopped() {
        assertEquals(DetectionStatus.ACTIVE, eval(inputs(heartbeat = now - 30_000)))
        assertEquals(DetectionStatus.DETECTION_STOPPED, eval(inputs(heartbeat = now - 30_001)))
    }

    @Test
    fun negativeAgeAfterClockChangeCountsAsZero() {
        assertEquals(DetectionStatus.ACTIVE, eval(inputs(heartbeat = now + 5_000_000)))
    }

    @Test
    fun policyRejectsNonPositiveStaleness() {
        assertThrows(IllegalArgumentException::class.java) { DetectionPolicy(0) }
    }

    // --- Property 28 ---

    private fun Random.randomInputs(staleness: Long): DetectionInputs {
        val nowMs = nextLong(0, 2_000_000_000_000L)
        val heartbeat = when (nextInt(6)) {
            0 -> null
            1 -> nowMs - staleness // boundary
            2 -> nowMs - staleness - 1
            3 -> nowMs + nextLong(1, 100_000) // clock moved back
            else -> nowMs - nextLong(0, staleness * 3)
        }
        return DetectionInputs(nextBoolean(), nextBoolean(), nextBoolean(), heartbeat, nowMs)
    }

    // Feature: fuga-mvp, Property 28: Detection status derives from heartbeat age and permissions
    // **Validates: Requirements 3.8, 4.27, 4.33, 4.35**
    @Test
    fun property28_statusDerivesFromHeartbeatAgeAndPermissions() = propRandom { r ->
        val staleness = listOf(1L, 30_000L, r.nextLong(1, 600_000)).random(r)
        val p = DetectionPolicy(staleness)
        val i = r.randomInputs(staleness)
        val expected = when {
            !i.usagePermissionGranted -> DetectionStatus.PERMISSION_MISSING
            i.backgroundRestricted -> DetectionStatus.RESTRICTED
            i.serviceRunning && i.lastHeartbeatMs != null && maxOf(0L, i.nowMs - i.lastHeartbeatMs!!) <= staleness -> DetectionStatus.ACTIVE
            else -> DetectionStatus.DETECTION_STOPPED
        }
        assertEquals(expected, eval(i, p), "inputs=$i staleness=$staleness")
    }

    // Property 28, boundary part: exactly stalenessMs is ACTIVE, stalenessMs + 1 is DETECTION_STOPPED.
    @Test
    fun property28_boundaryAtStaleness() = propRandom { r ->
        val staleness = r.nextLong(1, 600_000)
        val p = DetectionPolicy(staleness)
        val nowMs = r.nextLong(1_000_000, 2_000_000_000_000L)
        assertEquals(DetectionStatus.ACTIVE, eval(inputs(heartbeat = nowMs - staleness, at = nowMs), p))
        assertEquals(DetectionStatus.DETECTION_STOPPED, eval(inputs(heartbeat = nowMs - staleness - 1, at = nowMs), p))
    }

    // Property 28, monotonic part: increasing nowMs never turns DETECTION_STOPPED into ACTIVE.
    @Test
    fun property28_laterNowNeverTurnsStoppedIntoActive() = prop(arbitrary { it.random }) { r ->
        val staleness = r.nextLong(1, 600_000)
        val p = DetectionPolicy(staleness)
        val i = r.randomInputs(staleness)
        val later = i.copy(nowMs = i.nowMs + r.nextLong(0, 1_000_000))
        if (eval(i, p) == DetectionStatus.DETECTION_STOPPED) {
            assertNotEquals(DetectionStatus.ACTIVE, eval(later, p), "inputs=$i later=${later.nowMs}")
        }
    }
}
