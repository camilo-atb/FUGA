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
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch

/** What the service needs from the app (manual DI): the run flag and a fresh loop per run. Implemented by `AppContainer`. */
interface MonitorHost {
    val monitorRunState: MonitorRunState
    fun newMonitorLoop(): MonitorLoop

    /** Demo_Mode (11.2): the service notification shows it while it is on. Off by default for hosts that have no mode. */
    val demoMode: StateFlow<Boolean> get() = NO_DEMO

    /**
     * Runs when the service starts (7.17): closes as "ignored" the published Invitations whose notification is gone
     * (a force-stop gives no callback). Does nothing for hosts that have no Invitations. Failures never stop the service.
     */
    suspend fun reconcilePending() = Unit
}

private val NO_DEMO: StateFlow<Boolean> = MutableStateFlow(false)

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
            startForeground(NOTIFICATION_ID, buildNotification(host.demoMode.value), ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE)
        } catch (_: Exception) {
            // Refused (for example a start from the background): nothing is retried; the state stays "Detection stopped".
            shutDown()
            return START_NOT_STICKY
        }
        host.monitorRunState.setRunning(true)
        if (job?.isActive != true) {
            val newScope = CoroutineScope(SupervisorJob() + Dispatchers.Default).also { scope = it }
            val loop = host.newMonitorLoop()
            // The indicator follows the mode without restarting the service (11.1, 11.2): same id, same channel, new text.
            newScope.launch {
                host.demoMode.collect { demo ->
                    getSystemService(NotificationManager::class.java)?.notify(NOTIFICATION_ID, buildNotification(demo))
                }
            }
            newScope.launch {
                try {
                    host.reconcilePending()
                } catch (e: CancellationException) {
                    throw e
                } catch (_: Exception) {
                    // A failed reconciliation changes nothing; it runs again at the next start or when FUGA opens.
                }
            }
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

    private fun buildNotification(demo: Boolean): Notification {
        val open = PendingIntent.getActivity(
            this,
            0,
            Intent(this, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )
        return Notification.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle(getString(R.string.monitor_notification_title))
            .setContentText(getString(if (demo) R.string.monitor_notification_text_demo else R.string.monitor_notification_text))
            .setContentIntent(open)
            .setOngoing(true)
            .setShowWhen(false)
            .build()
    }

    companion object {
        /** The detection channel. The Invitations channel has its own id ("invitations"). */
        const val CHANNEL_ID = "detection"
        const val NOTIFICATION_ID = 1
    }
}
