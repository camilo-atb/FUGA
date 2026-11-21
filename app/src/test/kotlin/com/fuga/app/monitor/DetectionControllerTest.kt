package com.fuga.app.monitor

import android.content.Intent
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import app.fuga.domain.home.PermissionsState
import com.fuga.app.platform.permissions.PermissionChecker
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Shadows.shadowOf

/** Start/stop gating (1.5, 4.1, 4.28, 4.29, 7.4). */
@RunWith(AndroidJUnit4::class)
class DetectionControllerTest {
    private class FakePermissions(usage: Boolean) : PermissionChecker {
        val flow = MutableStateFlow(PermissionsState(usage, true, true, false))
        override val state: StateFlow<PermissionsState> = flow
        override fun refresh() = Unit
    }

    private class FakeStarter(var accepts: Boolean = true) : ServiceStarter {
        var starts = 0
        var stops = 0
        override fun start(): Boolean {
            starts++
            return accepts
        }

        override fun stop() {
            stops++
        }
    }

    private fun controller(usage: Boolean, apps: Int?, starter: FakeStarter, run: MonitorRunState = MonitorRunState()) =
        DetectionController(FakePermissions(usage), { apps }, starter, run)

    @Test
    fun aPersonStartOfAStoppedServiceRequestsAFreshStartOnceAndASystemRestartDoesNot() {
        val run = MonitorRunState()
        val c = controller(usage = true, apps = 1, starter = FakeStarter(), run = run)
        assertFalse(run.consumeFreshStart()) // nothing requested yet: a restart by Android resumes the checkpoint
        assertEquals(StartOutcome.REQUESTED, c.start())
        assertTrue(run.consumeFreshStart()) // the new loop begins at "now"
        assertFalse(run.consumeFreshStart()) // consumed once
    }

    @Test
    fun startingWhileTheServiceRunsOrWhenRefusedRequestsNoFreshStart() {
        val running = MonitorRunState().also { it.setRunning(true) }
        controller(usage = true, apps = 1, starter = FakeStarter(), run = running).start()
        assertFalse(running.consumeFreshStart())
        val noPermission = MonitorRunState()
        controller(usage = false, apps = 1, starter = FakeStarter(), run = noPermission).start()
        assertFalse(noPermission.consumeFreshStart())
        val noApps = MonitorRunState()
        controller(usage = true, apps = 0, starter = FakeStarter(), run = noApps).start()
        assertFalse(noApps.consumeFreshStart())
        val refused = MonitorRunState()
        controller(usage = true, apps = 1, starter = FakeStarter(accepts = false), run = refused).start()
        assertFalse(refused.consumeFreshStart())
    }

    @Test
    fun noPermissionNeverStartsTheService() {
        val starter = FakeStarter()
        val c = controller(usage = false, apps = 2, starter = starter)
        assertEquals(StartOutcome.PERMISSION_MISSING, c.start())
        assertEquals(0, starter.starts)
        assertEquals(StartOutcome.PERMISSION_MISSING, c.outcome.value)
    }

    @Test
    fun noObservedAppNeverStartsTheService() {
        for (count in listOf(0, null)) {
            val starter = FakeStarter()
            val c = controller(usage = true, apps = count, starter = starter)
            assertEquals(StartOutcome.NO_APPS, c.start())
            assertEquals(0, starter.starts)
            assertEquals(StartOutcome.NO_APPS, c.outcome.value)
        }
    }

    @Test
    fun aRefusedStartIsReportedAndKeepsTheOfferToTryAgain() {
        val starter = FakeStarter(accepts = false)
        val run = MonitorRunState()
        val c = controller(usage = true, apps = 1, starter = starter, run = run)
        assertEquals(StartOutcome.REFUSED, c.start())
        assertEquals(StartOutcome.REFUSED, c.outcome.value)
        assertFalse(run.isRunning())
        assertFalse(run.startRequestedInThisProcess)
        starter.accepts = true // the offer stays: a second try from the visible app works
        assertEquals(StartOutcome.REQUESTED, c.start())
        assertNull(c.outcome.value)
        assertTrue(run.startRequestedInThisProcess)
    }

    @Test
    fun aRequestedStartDoesNotMarkTheServiceAsRunning() {
        // "Active" comes from the heartbeat, never from the result of the start call.
        val run = MonitorRunState()
        val c = controller(usage = true, apps = 1, starter = FakeStarter(), run = run)
        assertEquals(StartOutcome.REQUESTED, c.start())
        assertFalse(run.isRunning())
    }

    @Test
    fun stopStopsTheServiceAndClearsTheFlagAndTheMessage() {
        val starter = FakeStarter()
        val run = MonitorRunState().also { it.setRunning(true) }
        val c = controller(usage = true, apps = 0, starter = starter, run = run)
        c.start()
        c.stop()
        assertEquals(1, starter.stops)
        assertFalse(run.isRunning())
        assertNull(c.outcome.value)
    }

    // --- the Android starter ---

    @Test
    fun theAndroidStarterStartsTheMonitorServiceAsAForegroundService() {
        val app = ApplicationProvider.getApplicationContext<android.app.Application>()
        assertTrue(AndroidServiceStarter(app).start())
        val started: Intent = shadowOf(app).nextStartedService
        assertEquals(MonitorService::class.java.name, started.component!!.className)
    }

    @Test
    fun theAndroidStarterCatchesAnyRefusal() {
        val app = ApplicationProvider.getApplicationContext<android.app.Application>()
        // ForegroundServiceStartNotAllowedException is an IllegalStateException; SecurityException is the other known refusal.
        assertFalse(AndroidServiceStarter(app) { throw IllegalStateException("not allowed") }.start())
        assertFalse(AndroidServiceStarter(app) { throw SecurityException("no type") }.start())
    }
}
