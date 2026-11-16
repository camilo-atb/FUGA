package com.fuga.app.monitor

import android.app.Application
import android.app.Notification
import android.app.NotificationManager
import android.app.Service
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import app.fuga.domain.model.PollingConfig
import app.fuga.domain.session.SessionTracker
import app.fuga.domain.session.TickScheduler
import com.fuga.app.R
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config

/** Test application: supplies a [MonitorHost] over fakes, so the service shell runs without the full AppContainer. */
class TestMonitorApplication : Application(), MonitorHostProvider {
    @Volatile var permission = true
    @Volatile var observed: Set<String> = emptySet()
    val heartbeat = CheckpointHeartbeatStore()
    val demo = MutableStateFlow(false)

    override val monitorHost: MonitorHost = object : MonitorHost {
        override val monitorRunState = MonitorRunState()
        override val demoMode: StateFlow<Boolean> = demo
        override fun newMonitorLoop() = MonitorLoop(
            FakeUsageSource(), FakeClock(wall = 1_000), MemoryCheckpointStore(), heartbeat,
            observedApps = { observed },
            usagePermission = { permission },
            tracker = SessionTracker(),
            scheduler = TickScheduler(PollingConfig.provisionalNormal()),
        )
    }
}

/** The Monitor_Service shell on Robolectric: notification, channel, return value, gating and defensive stop (7.2, 4.1, 4.11, 4.30). */
@RunWith(AndroidJUnit4::class)
@Config(application = TestMonitorApplication::class)
class MonitorServiceTest {
    private val app = ApplicationProvider.getApplicationContext<TestMonitorApplication>()
    private val runState get() = app.monitorHost.monitorRunState

    private fun waitUntil(timeoutMs: Long = 5_000, condition: () -> Boolean): Boolean {
        val end = System.currentTimeMillis() + timeoutMs
        while (System.currentTimeMillis() < end) {
            if (condition()) return true
            Thread.sleep(25)
        }
        return condition()
    }

    @Test
    fun startsInTheForegroundWithANeutralMinimumImportanceNotificationAndIsSticky() {
        app.observed = setOf("obs.one")
        val service = Robolectric.setupService(MonitorService::class.java)
        assertEquals(Service.START_STICKY, service.onStartCommand(null, 0, 1))

        val notification = shadowOf(service).lastForegroundNotification
        assertNotNull(notification)
        assertEquals(MonitorService.NOTIFICATION_ID, shadowOf(service).lastForegroundNotificationId)
        val title = notification.extras.getString(Notification.EXTRA_TITLE).orEmpty()
        val text = notification.extras.getString(Notification.EXTRA_TEXT).orEmpty()
        assertEquals(app.getString(R.string.monitor_notification_title), title)
        assertEquals(app.getString(R.string.monitor_notification_text), text)
        assertFalse((title + text).contains(app.packageName)) // no package name in the notification

        val channel = app.getSystemService(NotificationManager::class.java).getNotificationChannel(MonitorService.CHANNEL_ID)
        assertEquals(NotificationManager.IMPORTANCE_MIN, channel.importance)
        assertEquals(app.getString(R.string.monitor_channel_name), channel.name.toString())

        // The loop runs and writes the first heartbeat; only then can detection read "Active".
        assertTrue(runState.isRunning())
        assertTrue("first heartbeat", waitUntil { app.heartbeat.read() != null })
        assertFalse(shadowOf(service).isStoppedBySelf)
        service.onDestroy()
        assertFalse(runState.isRunning())
    }

    @Test
    fun demoModeShowsTheIndicatorInTheServiceNotificationAndFollowsTheModeWithoutARestart() {
        app.observed = setOf("obs.one")
        app.demo.value = true
        val service = Robolectric.setupService(MonitorService::class.java)
        service.onStartCommand(null, 0, 1)
        val started = shadowOf(service).lastForegroundNotification.extras.getString(Notification.EXTRA_TEXT).orEmpty()
        assertEquals(app.getString(R.string.monitor_notification_text_demo), started)

        val manager = shadowOf(app.getSystemService(NotificationManager::class.java))
        fun posted() = manager.getNotification(MonitorService.NOTIFICATION_ID)?.extras?.getString(Notification.EXTRA_TEXT)
        assertTrue("demo text posted", waitUntil { posted() == app.getString(R.string.monitor_notification_text_demo) })
        app.demo.value = false
        assertTrue("normal text restored", waitUntil { posted() == app.getString(R.string.monitor_notification_text) })
        assertFalse(shadowOf(service).isStoppedBySelf)
        service.onDestroy()
        app.demo.value = false
    }

    @Test
    fun withoutAnObservedAppTheServiceStopsItselfAndWritesNoHeartbeat() {
        app.observed = emptySet()
        val service = Robolectric.setupService(MonitorService::class.java)
        service.onStartCommand(null, 0, 1)
        assertTrue("must stop itself", waitUntil { shadowOf(service).isStoppedBySelf })
        assertFalse(runState.isRunning())
        assertEquals(null, app.heartbeat.read())
        service.onDestroy()
    }

    @Test
    fun withoutUsageAccessTheServiceStopsItselfAndWritesNoHeartbeat() {
        app.observed = setOf("obs.one")
        app.permission = false
        val service = Robolectric.setupService(MonitorService::class.java)
        service.onStartCommand(null, 0, 1)
        assertTrue("must stop itself", waitUntil { shadowOf(service).isStoppedBySelf })
        assertFalse(runState.isRunning())
        assertEquals(null, app.heartbeat.read())
        service.onDestroy()
    }

    @Test
    fun onTimeoutStopsTheServiceWithoutARetryAndClearsTheFlag() {
        app.observed = setOf("obs.one")
        val service = Robolectric.setupService(MonitorService::class.java)
        service.onStartCommand(null, 0, 1)
        service.onTimeout(1, 0)
        assertTrue(shadowOf(service).isStoppedBySelf)
        assertFalse(runState.isRunning())
        service.onDestroy()
    }
}
