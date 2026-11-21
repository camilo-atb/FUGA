package com.fuga.app.monitor

import android.content.Context
import android.content.Intent
import com.fuga.app.platform.permissions.PermissionChecker
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

/**
 * In-process flag set by [MonitorService] (design "DetectionStatus": `serviceRunning`). It is false in a new process.
 * It is only one input of the detection state; "active" also needs a fresh heartbeat, and it is never derived from the
 * result of `startForeground()`.
 */
class MonitorRunState {
    private val flow = MutableStateFlow(false)
    val running: StateFlow<Boolean> = flow

    @Volatile
    var startRequestedInThisProcess: Boolean = false
        private set

    fun isRunning(): Boolean = flow.value
    fun setRunning(value: Boolean) {
        flow.value = value
    }

    fun markStartRequested() {
        startRequestedInThisProcess = true
    }

    private val freshStart = java.util.concurrent.atomic.AtomicBoolean(false)

    /** B2-H1: the Person started detection from a visible screen, so the next loop begins at "now" with no old checkpoint. */
    fun requestFreshStart() {
        freshStart.set(true)
    }

    /** Returns true once per Person start and clears it. A system restart of the service (null intent) finds false. */
    fun consumeFreshStart(): Boolean = freshStart.getAndSet(false)
}

/** Starts and stops the foreground service. [start] returns false when the system refuses. */
interface ServiceStarter {
    fun start(): Boolean
    fun stop()
}

/**
 * Android starter. Any refusal is caught and reported as `false`, never retried: from the visible app a start is allowed,
 * and a refusal (for example `ForegroundServiceStartNotAllowedException`, a subclass of `IllegalStateException`, or a
 * `SecurityException`) only leaves "Detection stopped" (4.12, 4.29). The exception is not caught by its own class so the
 * code also loads on API 29 and 30, where that class does not exist.
 */
class AndroidServiceStarter(
    context: Context,
    private val startForegroundService: (Intent) -> Unit = { intent -> context.applicationContext.startForegroundService(intent) },
) : ServiceStarter {
    private val appContext = context.applicationContext
    private val intent get() = Intent(appContext, MonitorService::class.java)

    override fun start(): Boolean =
        try {
            startForegroundService(intent)
            true
        } catch (_: Exception) {
            false
        }

    override fun stop() {
        try {
            appContext.stopService(intent)
        } catch (_: Exception) {
            // Nothing to stop or the system refused: the heartbeat tells the truth.
        }
    }
}

/** Result of a Start request from a visible screen. */
enum class StartOutcome { REQUESTED, PERMISSION_MISSING, NO_APPS, REFUSED }

/**
 * Start and stop of detection from a visible FUGA screen only (4.28, 7.4). It checks the preconditions of 1.5 and 4.1
 * first, so the service never starts without the Usage_Permission or without an Observed_App. [REQUESTED] means only that
 * the request was accepted by the system: the state becomes "Active" when a fresh heartbeat exists, never from this result.
 */
class DetectionController(
    private val permissions: PermissionChecker,
    private val observedAppCount: () -> Int?,
    private val starter: ServiceStarter,
    private val runState: MonitorRunState,
) {
    private val last = MutableStateFlow<StartOutcome?>(null)

    /** The last refused or incomplete start, to explain what is missing. Cleared by a successful request or [clearOutcome]. */
    val outcome: StateFlow<StartOutcome?> = last

    fun start(): StartOutcome {
        permissions.refresh()
        // B2-H1: a Person start of a service that is not running begins at "now". When the service already runs, its loop
        // keeps going and nothing is reset.
        val wasRunning = runState.isRunning()
        if (!wasRunning) runState.requestFreshStart()
        val result = when {
            !permissions.state.value.usageAccess -> StartOutcome.PERMISSION_MISSING
            (observedAppCount() ?: 0) <= 0 -> StartOutcome.NO_APPS
            !starter.start() -> StartOutcome.REFUSED
            else -> StartOutcome.REQUESTED
        }
        if (result == StartOutcome.REQUESTED) runState.markStartRequested() else if (!wasRunning) runState.consumeFreshStart()
        last.value = result.takeIf { it != StartOutcome.REQUESTED }
        return result
    }

    fun stop() {
        starter.stop()
        runState.setRunning(false)
        last.value = null
    }

    fun clearOutcome() {
        last.value = null
    }
}
