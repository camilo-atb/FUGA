package com.fuga.app.platform.permissions

import android.app.ActivityManager
import android.app.AppOpsManager
import android.content.Context
import android.content.pm.PackageManager
import android.os.PowerManager
import android.os.Process
import androidx.core.app.NotificationManagerCompat
import app.fuga.domain.home.PermissionsState
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

/**
 * State of the permissions, read from the system and never remembered (design "PermissionChecker").
 * [refresh] is called when the app comes back to the foreground (ON_RESUME of the activity) and after a
 * runtime permission dialog returns, so the UI shows "granted" or "not granted" within a second (2.3).
 */
interface PermissionChecker {
    val state: StateFlow<PermissionsState>
    fun refresh()
}

class AndroidPermissionChecker(context: Context) : PermissionChecker {
    private val appContext = context.applicationContext
    private val flow = MutableStateFlow(read())
    override val state: StateFlow<PermissionsState> = flow

    override fun refresh() {
        flow.value = read()
    }

    private fun read(): PermissionsState = PermissionsState(
        usageAccess = usageAccessGranted(),
        notifications = NotificationManagerCompat.from(appContext).areNotificationsEnabled(),
        batteryExemption = batteryExemptionGranted(),
        backgroundRestricted = backgroundRestricted(),
    )

    /**
     * Usage_Permission is an app-op, not a runtime permission (H1): `checkSelfPermission` would be wrong.
     * MODE_DEFAULT means "follow the manifest permission", which is checked with the platform check.
     */
    @Suppress("DEPRECATION") // unsafeCheckOpNoThrow is the documented call from API 29; minSdk is 29.
    private fun usageAccessGranted(): Boolean {
        val appOps = appContext.getSystemService(AppOpsManager::class.java) ?: return false
        val mode = appOps.unsafeCheckOpNoThrow(AppOpsManager.OPSTR_GET_USAGE_STATS, Process.myUid(), appContext.packageName)
        return if (mode == AppOpsManager.MODE_DEFAULT) {
            appContext.checkCallingOrSelfPermission(android.Manifest.permission.PACKAGE_USAGE_STATS) ==
                PackageManager.PERMISSION_GRANTED
        } else {
            mode == AppOpsManager.MODE_ALLOWED
        }
    }

    /** Needs no permission to read. Optional for FUGA (2.11). */
    private fun batteryExemptionGranted(): Boolean =
        appContext.getSystemService(PowerManager::class.java)?.isIgnoringBatteryOptimizations(appContext.packageName) ?: false

    /**
     * The explicit "Restricted" background setting, separate from battery optimization (3.8).
     * Documented API (28+, below minSdk 29 so no version check); not yet exercised on the device with the setting applied (PoC-4 note).
     */
    private fun backgroundRestricted(): Boolean =
        appContext.getSystemService(ActivityManager::class.java)?.isBackgroundRestricted ?: false
}
