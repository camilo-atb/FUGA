package com.fuga.app.monitor

import android.annotation.SuppressLint
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.IBinder
import com.fuga.app.MainActivity
import com.fuga.app.R
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch

/** What the service needs from the app (manual DI): the run flag and a fresh loop per run. Implemented by `AppContainer`. */
interface MonitorHost {
    val monitorRunState: MonitorRunState
    fun newMonitorLoop(): MonitorLoop
}

/** The `Application` hands the service its [MonitorHost]. A test application can supply a fake one. */
interface MonitorHostProvider {
    val monitorHost: MonitorHost
}

/**
 * Monitor_Service (task 7.2, 4.1, 4.28 to 4.31; D10 open, `specialUse` PROVISIONAL from PoC-4).
 *
 * - Foreground service of type `specialUse`, not exported. Its notification is on the minimum-importance "Detection"
 *   channel (separate from the future Invitations channel) with neutral text and no package name.
 * - Started only from a visible FUGA screen ([DetectionController]). It is never started from the background here.
 * - Returns `START_STICKY` and promises no recovery time. A null intent (system restart) re-checks the preconditions
 *   (Usage_Permission, at least one Observed_App) before doing anything; the loop stops the service when either is gone (4.11).
 * - Never trusts `startForeground()` as a success signal: the heartbeat written by the loop is what makes detection "Active".
 *   A refusal there only stops the service.
 * - Defensive `onTimeout` (API 35 and later): stops itself, leaves no retry.
 */
class MonitorService : Service() {
    private var scope: CoroutineScope? = null
    private var job: Job? = null

    private val host get() = (application as MonitorHostProvider).monitorHost

    override fun onBind(intent: Intent?): IBinder? = null

    // The type constant is API 34 but is inlined; before API 34 the platform reads the same value from the manifest attribute.
    @SuppressLint("InlinedApi")
    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        ensureChannel()
        try {
            startForeground(NOTIFICATION_ID, buildNotification(), ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE)
        } catch (_: Exception) {
            // Refused (for example a start from the background): nothing is retried; the state stays "Detection stopped".
            shutDown()
            return START_NOT_STICKY
        }
        host.monitorRunState.setRunning(true)
        if (job?.isActive != true) {
            val newScope = CoroutineScope(SupervisorJob() + Dispatchers.Default).also { scope = it }
            val loop = host.newMonitorLoop()
            job = newScope.launch {
                // run() returns only when the permission or the last Observed_App is gone, or the scope is cancelled.
                loop.run()
                shutDown()
            }
        }
        return START_STICKY
    }

    override fun onTimeout(startId: Int, fgsType: Int) {
        shutDown()
    }

    override fun onTaskRemoved(rootIntent: Intent?) {
        // Nothing sensitive: swiping FUGA away from the recents list does not stop the service by itself.
        super.onTaskRemoved(rootIntent)
    }

    override fun onDestroy() {
        scope?.cancel()
        scope = null
        job = null
        host.monitorRunState.setRunning(false)
        super.onDestroy()
    }

    /** Removes the notification and stops the service. Safe to call more than once. */
    private fun shutDown() {
        host.monitorRunState.setRunning(false)
        stopForeground(STOP_FOREGROUND_REMOVE)
        stopSelf()
    }

    private fun ensureChannel() {
        val manager = getSystemService(NotificationManager::class.java) ?: return
        val channel = NotificationChannel(CHANNEL_ID, getString(R.string.monitor_channel_name), NotificationManager.IMPORTANCE_MIN)
        channel.description = getString(R.string.monitor_channel_description)
        manager.createNotificationChannel(channel)
    }

    private fun buildNotification(): Notification {
        val open = PendingIntent.getActivity(
            this,
            0,
            Intent(this, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )
        return Notification.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle(getString(R.string.monitor_notification_title))
            .setContentText(getString(R.string.monitor_notification_text))
            .setContentIntent(open)
            .setOngoing(true)
            .setShowWhen(false)
            .build()
    }

    companion object {
        /** The detection channel. The Invitations channel (B2) will have its own id. */
        const val CHANNEL_ID = "detection"
        const val NOTIFICATION_ID = 1
    }
}
