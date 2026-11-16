package com.fuga.app.platform.usage

import android.app.usage.UsageEvents
import app.fuga.domain.model.SignalKind
import app.fuga.domain.model.UsageSignal
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import kotlin.random.Random

/** Event mapping (7.1) and Property 15: no data of non-observed apps reaches the domain. */
class UsageEventMapperTest {
    // Platform values of event types that are not in the public SDK (PoC-1 type names): ignored by the mapper.
    private val NOTIFICATION_SEEN = 10
    private val NOTIFICATION_INTERRUPTION = 12
    private val observed = setOf("obs.one", "obs.two")
    private val own = "own.fuga"

    private fun map(type: Int, pkg: String?, cls: String? = "Cls") =
        UsageEventMapper.map(1_000, type, pkg, cls, observed, own)

    @Test
    fun observedAppEventsKeepIdAndClass() {
        assertEquals(UsageSignal.foreground(1_000, "obs.one", "Cls"), map(UsageEvents.Event.ACTIVITY_RESUMED, "obs.one"))
        assertEquals(UsageSignal.background(1_000, "obs.one", "Cls"), map(UsageEvents.Event.ACTIVITY_PAUSED, "obs.one"))
        assertEquals(UsageSignal.stopped(1_000, "obs.one", "Cls"), map(UsageEvents.Event.ACTIVITY_STOPPED, "obs.one"))
    }

    @Test
    fun foregroundOfAnotherAppIsTheAnonymousSignalAndItsLeaveEventsAreDropped() {
        val s = map(UsageEvents.Event.ACTIVITY_RESUMED, "other.app")!!
        assertEquals(SignalKind.FOREGROUND, s.kind)
        assertNull(s.appId)
        assertNull(s.className)
        assertNull(map(UsageEvents.Event.ACTIVITY_PAUSED, "other.app"))
        assertNull(map(UsageEvents.Event.ACTIVITY_STOPPED, "other.app"))
    }

    @Test
    fun fugasOwnPackageIsNeverObserved() {
        val withOwn = setOf("obs.one", own)
        val s = UsageEventMapper.map(5, UsageEvents.Event.ACTIVITY_RESUMED, own, "Main", withOwn, own)!!
        assertNull(s.appId)
        assertNull(s.className)
        assertNull(UsageEventMapper.map(5, UsageEvents.Event.ACTIVITY_PAUSED, own, "Main", withOwn, own))
    }

    @Test
    fun screenEventsMapAndCarryNoApp() {
        assertEquals(UsageSignal.screenInteractive(1_000), map(UsageEvents.Event.SCREEN_INTERACTIVE, "android", null))
        assertEquals(UsageSignal.screenNonInteractive(1_000), map(UsageEvents.Event.SCREEN_NON_INTERACTIVE, "obs.one"))
    }

    @Test
    fun ignoredEventTypesProduceNothing() {
        val ignored = listOf(
            UsageEvents.Event.STANDBY_BUCKET_CHANGED, NOTIFICATION_SEEN, NOTIFICATION_INTERRUPTION,
            UsageEvents.Event.FOREGROUND_SERVICE_START, UsageEvents.Event.FOREGROUND_SERVICE_STOP, UsageEvents.Event.USER_INTERACTION,
            UsageEvents.Event.KEYGUARD_SHOWN, UsageEvents.Event.KEYGUARD_HIDDEN, UsageEvents.Event.CONFIGURATION_CHANGE,
            UsageEvents.Event.SHORTCUT_INVOCATION, 0, 999,
        )
        for (type in ignored) assertNull(map(type, "obs.one"), "type $type")
    }

    // Feature: fuga-mvp, Property 15: No data of non-observed apps reaches the domain
    // **Validates: Requirements 4.10, 13.5**
    @Test
    fun property15_noNonObservedPackageOrClassReachesTheDomain() {
        val rnd = Random(15)
        val types = listOf(
            UsageEvents.Event.ACTIVITY_RESUMED, UsageEvents.Event.ACTIVITY_PAUSED, UsageEvents.Event.ACTIVITY_STOPPED,
            UsageEvents.Event.SCREEN_INTERACTIVE, UsageEvents.Event.SCREEN_NON_INTERACTIVE, NOTIFICATION_SEEN,
            UsageEvents.Event.USER_INTERACTION,
        )
        repeat(300) { iteration ->
            val observedSet = (1..rnd.nextInt(0, 4)).map { "obs.${rnd.nextInt(5)}" }.toSet()
            val secretPackages = (1..rnd.nextInt(1, 6)).map { "secret.pkg${rnd.nextInt(1000)}.x${iteration}" }
            val secretClasses = secretPackages.map { "$it.SecretActivity" }
            val signals = ArrayList<UsageSignal>()
            repeat(rnd.nextInt(1, 40)) {
                val observedEvent = observedSet.isNotEmpty() && rnd.nextBoolean()
                val pkg = if (observedEvent) observedSet.random(rnd) else secretPackages.random(rnd)
                val cls = if (observedEvent) "Obs.Main" else secretClasses.random(rnd)
                UsageEventMapper.map(rnd.nextLong(0, 1_000_000), types.random(rnd), pkg, cls, observedSet, own)?.let(signals::add)
            }
            for (s in signals) {
                assertTrue(s.appId == null || s.appId in observedSet, "iteration $iteration: ${s.kind}")
                assertTrue(s.className == null || s.className == "Obs.Main", "iteration $iteration: class leaked")
                // Leave events exist only for observed apps.
                if (s.kind == SignalKind.BACKGROUND || s.kind == SignalKind.STOPPED) assertTrue(s.appId in observedSet)
                // Nothing printable carries a secret either.
                assertTrue(secretPackages.none { it in s.toString() }, "iteration $iteration: toString leaked")
            }
        }
    }
}
