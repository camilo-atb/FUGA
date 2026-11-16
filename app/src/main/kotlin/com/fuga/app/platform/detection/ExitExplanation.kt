package com.fuga.app.platform.detection

import android.app.ActivityManager
import android.app.ApplicationExitInfo
import android.content.Context
import android.os.Build

/** Neutral reason why detection stopped (4.34). It never blames the Person or the device and carries no package name. */
enum class ExitExplanation { SYSTEM_STOPPED, CLOSED_FROM_SETTINGS, CLOSED_UNEXPECTEDLY }

/**
 * Maps `ApplicationExitInfo` data to an [ExitExplanation]. Pure, so it is testable on the JVM.
 *
 * The explanation is offered only if detection was really running when the process ended: [lastHeartbeatMs] must exist and
 * the exit must not be older than that heartbeat. Otherwise nothing is claimed (an unknown or unrelated reason shows no text).
 */
object ExitExplanations {
    fun explain(reason: Int, exitTimestampMs: Long, lastHeartbeatMs: Long?): ExitExplanation? {
        if (lastHeartbeatMs == null || exitTimestampMs < lastHeartbeatMs) return null
        return when (reason) {
            ApplicationExitInfo.REASON_USER_REQUESTED, ApplicationExitInfo.REASON_USER_STOPPED -> ExitExplanation.CLOSED_FROM_SETTINGS
            ApplicationExitInfo.REASON_CRASH, ApplicationExitInfo.REASON_CRASH_NATIVE, ApplicationExitInfo.REASON_ANR ->
                ExitExplanation.CLOSED_UNEXPECTEDLY
            ApplicationExitInfo.REASON_LOW_MEMORY,
            ApplicationExitInfo.REASON_SIGNALED,
            ApplicationExitInfo.REASON_EXCESSIVE_RESOURCE_USAGE,
            ApplicationExitInfo.REASON_DEPENDENCY_DIED,
            ApplicationExitInfo.REASON_PERMISSION_CHANGE,
            ApplicationExitInfo.REASON_OTHER,
            -> ExitExplanation.SYSTEM_STOPPED
            else -> null // REASON_EXIT_SELF, REASON_UNKNOWN and anything newer: nothing is claimed
        }
    }
}

/** Reads the most recent process exit reason (API 30 and later). Below API 30 it returns null. */
interface ExitReasonReader {
    fun lastExplanation(lastHeartbeatMs: Long?): ExitExplanation?
}

class AndroidExitReasonReader(context: Context) : ExitReasonReader {
    private val appContext = context.applicationContext

    override fun lastExplanation(lastHeartbeatMs: Long?): ExitExplanation? {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.R) return null
        return try {
            val manager = appContext.getSystemService(ActivityManager::class.java) ?: return null
            // The newest entry first; only the reason code and timestamp are used (the description is never read).
            val info = manager.getHistoricalProcessExitReasons(appContext.packageName, 0, 1).firstOrNull() ?: return null
            ExitExplanations.explain(info.reason, info.timestamp, lastHeartbeatMs)
        } catch (_: Exception) {
            null
        }
    }
}
