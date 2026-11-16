package com.fuga.app.platform.usage

import android.app.usage.UsageEvents
import android.app.usage.UsageStatsManager
import android.content.Context
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import app.fuga.domain.model.SignalKind
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Shadows.shadowOf
import org.robolectric.shadows.ShadowUsageStatsManager.EventBuilder

/** The `UsageStatsManager` adapter on Robolectric: the platform contract (from inclusive, to exclusive) and the filtering. */
@RunWith(AndroidJUnit4::class)
class AndroidUsageEventsSourceTest {
    private val context: Context = ApplicationProvider.getApplicationContext()
    private val manager = context.getSystemService(UsageStatsManager::class.java)

    private fun add(at: Long, type: Int, pkg: String, cls: String?) {
        shadowOf(manager).addEvent(EventBuilder.buildEvent().setTimeStamp(at).setEventType(type).setPackage(pkg).setClass(cls).build())
    }

    @Test
    fun mapsFiltersAndKeepsNonObservedAppsOutOfTheResult() {
        add(1_000, UsageEvents.Event.ACTIVITY_RESUMED, "obs.one", "ObsMain")
        add(1_500, UsageEvents.Event.ACTIVITY_RESUMED, "secret.app", "secret.app.Main")
        add(1_600, UsageEvents.Event.ACTIVITY_PAUSED, "secret.app", "secret.app.Main")
        add(1_700, 10, "obs.one", null) // NOTIFICATION_SEEN (not in the public SDK): ignored
        add(2_000, UsageEvents.Event.SCREEN_NON_INTERACTIVE, "android", null)
        add(3_000, UsageEvents.Event.ACTIVITY_RESUMED, context.packageName, "Main")

        val signals = AndroidUsageEventsSource(context).query(1_000, 3_001, setOf("obs.one", context.packageName))

        assertEquals(
            listOf(SignalKind.FOREGROUND, SignalKind.FOREGROUND, SignalKind.SCREEN_NON_INTERACTIVE, SignalKind.FOREGROUND),
            signals.map { it.kind },
        )
        assertEquals(listOf("obs.one", null, null, null), signals.map { it.appId })
        assertEquals(listOf("ObsMain", null, null, null), signals.map { it.className })
        assertTrue(signals.none { "secret" in it.toString() })
    }

    @Test
    fun anEmptyOrReversedWindowReturnsNothing() {
        add(1_000, UsageEvents.Event.ACTIVITY_RESUMED, "obs.one", "ObsMain")
        val source = AndroidUsageEventsSource(context)
        assertTrue(source.query(2_000, 2_000, setOf("obs.one")).isEmpty())
        assertTrue(source.query(3_000, 2_000, setOf("obs.one")).isEmpty())
        assertEquals("ObsMain", source.query(1_000, 1_001, setOf("obs.one")).single().className)
    }
}
