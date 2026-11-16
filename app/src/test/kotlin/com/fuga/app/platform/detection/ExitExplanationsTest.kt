package com.fuga.app.platform.detection

import android.app.ApplicationExitInfo
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Test

/** Exit reason to neutral explanation (7.12, 4.34). */
class ExitExplanationsTest {
    private fun explain(reason: Int, exitAt: Long = 2_000, heartbeat: Long? = 1_000) = ExitExplanations.explain(reason, exitAt, heartbeat)

    @Test
    fun mapsKnownReasonsToNeutralExplanations() {
        assertEquals(ExitExplanation.CLOSED_FROM_SETTINGS, explain(ApplicationExitInfo.REASON_USER_REQUESTED))
        assertEquals(ExitExplanation.CLOSED_FROM_SETTINGS, explain(ApplicationExitInfo.REASON_USER_STOPPED))
        assertEquals(ExitExplanation.SYSTEM_STOPPED, explain(ApplicationExitInfo.REASON_LOW_MEMORY))
        assertEquals(ExitExplanation.SYSTEM_STOPPED, explain(ApplicationExitInfo.REASON_SIGNALED))
        assertEquals(ExitExplanation.SYSTEM_STOPPED, explain(ApplicationExitInfo.REASON_PERMISSION_CHANGE))
        assertEquals(ExitExplanation.CLOSED_UNEXPECTEDLY, explain(ApplicationExitInfo.REASON_CRASH))
        assertEquals(ExitExplanation.CLOSED_UNEXPECTEDLY, explain(ApplicationExitInfo.REASON_ANR))
    }

    @Test
    fun claimsNothingForUnknownOrSelfExitReasons() {
        assertNull(explain(ApplicationExitInfo.REASON_UNKNOWN))
        assertNull(explain(ApplicationExitInfo.REASON_EXIT_SELF))
        assertNull(explain(12345))
    }

    @Test
    fun claimsNothingUnlessDetectionWasRunningWhenTheProcessEnded() {
        assertNull(explain(ApplicationExitInfo.REASON_LOW_MEMORY, heartbeat = null)) // detection never ran
        assertNull(explain(ApplicationExitInfo.REASON_LOW_MEMORY, exitAt = 500, heartbeat = 1_000)) // exit before the last heartbeat
        assertEquals(ExitExplanation.SYSTEM_STOPPED, explain(ApplicationExitInfo.REASON_LOW_MEMORY, exitAt = 1_000, heartbeat = 1_000))
    }
}
