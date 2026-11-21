package com.fuga.app.history

import app.fuga.domain.history.DailyGate
import app.fuga.domain.history.HistoryApp
import app.fuga.domain.history.HistoryEntry
import app.fuga.domain.history.HistoryIntention
import app.fuga.domain.history.HistorySpace
import app.fuga.domain.model.Clock
import app.fuga.domain.model.UserResponse
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import java.time.Instant
import java.time.ZoneId
import java.time.ZonedDateTime
import java.util.Locale

/** JVM tests of the History state holder (tasks 10.2, 10.3) and of the retention triggers (10.4, 10.8, 10.10). */
@OptIn(ExperimentalCoroutinesApi::class)
class HistoryControllerTest {
    private fun inv(id: Long, at: Long) =
        HistoryEntry.Invitation(id, at, false, UserResponse.ACCEPTED, HistoryApp.Unknown, HistoryIntention.None)

    private fun arr(id: Long, at: Long) = HistoryEntry.Arrival(id, at, false, HistorySpace.Removed, false)

    private fun TestScope.controller(repo: FakeHistoryRepository) = HistoryController(repo, backgroundScope as CoroutineScope)

    private val HistoryController.ready get() = (state.value.load as HistoryLoad.Ready).entries

    @Test
    fun startsReadyWithTheEntriesAndFollowsTheStore() = runTest(UnconfinedTestDispatcher()) {
        val repo = FakeHistoryRepository(listOf(inv(1, 10)))
        val c = controller(repo)
        assertEquals(1, c.ready.size)
        repo.entries.value = listOf(arr(1, 20), inv(1, 10))
        assertEquals(2, c.ready.size)
    }

    @Test
    fun aReadFailureIsAnErrorStateAndRetryRecovers() = runTest(UnconfinedTestDispatcher()) {
        val repo = FakeHistoryRepository().also { it.failRead = true }
        val c = controller(repo)
        assertEquals(HistoryLoad.Failed, c.state.value.load)
        repo.failRead = false
        c.load()
        assertEquals(HistoryLoad.Ready(emptyList()), c.state.value.load)
    }

    @Test
    fun cancelKeepsEverythingAndNothingIsCalled() = runTest(UnconfinedTestDispatcher()) {
        val repo = FakeHistoryRepository(listOf(inv(1, 10)))
        val c = controller(repo)
        c.requestDelete()
        assertTrue(c.state.value.confirmingDelete)
        c.cancelDelete()
        assertTrue(!c.state.value.confirmingDelete)
        assertEquals(0, repo.deleteCalls)
        assertEquals(1, c.ready.size)
        assertNull(c.state.value.notice)
    }

    @Test
    fun confirmingDeletesOnceAndAnnouncesIt() = runTest(UnconfinedTestDispatcher()) {
        val repo = FakeHistoryRepository(listOf(inv(1, 10), arr(1, 20)))
        val c = controller(repo)
        c.confirmDelete() // without a request nothing happens
        assertEquals(0, repo.deleteCalls)
        c.requestDelete()
        c.confirmDelete()
        c.confirmDelete() // a second confirm after the dialog closed does nothing
        assertEquals(1, repo.deleteCalls)
        assertEquals(emptyList<HistoryEntry>(), c.ready)
        assertEquals(HistoryNotice.DELETED, c.state.value.notice)
        assertTrue(!c.state.value.busy)
    }

    @Test
    fun aFailedDeletionInformsAndKeepsEverything() = runTest(UnconfinedTestDispatcher()) {
        val repo = FakeHistoryRepository(listOf(inv(1, 10))).also { it.failDelete = true }
        val c = controller(repo)
        c.requestDelete()
        c.confirmDelete()
        assertEquals(HistoryNotice.DELETE_FAILED, c.state.value.notice)
        assertEquals(1, c.ready.size)
        assertTrue(!c.state.value.busy)
        // Asking again clears the old message and works once storage does.
        repo.failDelete = false
        c.requestDelete()
        assertNull(c.state.value.notice)
        c.confirmDelete()
        assertEquals(HistoryNotice.DELETED, c.state.value.notice)
    }

    // ---- retention triggers

    private class TestClock(var wall: Long, var zone: ZoneId = ZoneId.of("UTC")) : Clock {
        override fun nowWallMs() = wall
        override fun elapsedRealtimeMs() = 0L
        override fun zone(): ZoneId = zone
    }

    private fun at(y: Int, m: Int, d: Int, h: Int, zone: ZoneId) = ZonedDateTime.of(y, m, d, h, 0, 0, 0, zone).toInstant().toEpochMilli()

    @Test
    fun appOpenAlwaysRunsAndTheMonitorCycleRunsOncePerLocalDay() = runTest(UnconfinedTestDispatcher()) {
        val repo = FakeHistoryRepository()
        val utc = ZoneId.of("UTC")
        val clock = TestClock(at(2026, 6, 1, 9, utc))
        val retention = HistoryRetention(repo, clock, DailyGate())

        retention.onAppOpen()
        assertEquals(listOf(clock.wall), repo.purgeAt)

        // Same day: the cycle does not run again.
        clock.wall = at(2026, 6, 1, 15, utc)
        retention.onMonitorCycle()
        assertEquals(1, repo.purgeAt.size)

        // App open runs again whatever the day (cheap and idempotent).
        retention.onAppOpen()
        assertEquals(2, repo.purgeAt.size)

        // The first cycle of the next local day runs once.
        clock.wall = at(2026, 6, 2, 0, utc)
        retention.onMonitorCycle()
        retention.onMonitorCycle()
        assertEquals(3, repo.purgeAt.size)
        assertEquals(clock.wall, repo.purgeAt.last())
    }

    @Test
    fun aFailedRunMarksNothingSoTheNextCycleRetries() = runTest(UnconfinedTestDispatcher()) {
        val repo = FakeHistoryRepository().also { it.failPurge = true }
        val clock = TestClock(at(2026, 6, 1, 9, ZoneId.of("UTC")))
        val retention = HistoryRetention(repo, clock, DailyGate())
        retention.onMonitorCycle()
        retention.onMonitorCycle()
        assertEquals(2, repo.purgeAt.size) // both tried: the failure did not close the day
        repo.failPurge = false
        retention.onMonitorCycle()
        assertEquals(3, repo.purgeAt.size)
        retention.onMonitorCycle()
        assertEquals(3, repo.purgeAt.size) // now done for the day
    }

    @Test
    fun aZoneChangeMovesTheLocalDayBoundary() = runTest(UnconfinedTestDispatcher()) {
        val repo = FakeHistoryRepository()
        val utc = ZoneId.of("UTC")
        val clock = TestClock(at(2026, 6, 1, 12, utc))
        val retention = HistoryRetention(repo, clock, DailyGate())
        retention.onMonitorCycle()
        retention.onMonitorCycle()
        assertEquals(1, repo.purgeAt.size)
        clock.zone = ZoneId.of("Pacific/Auckland") // the same instant is already 2 June there
        retention.onMonitorCycle()
        assertEquals(2, repo.purgeAt.size)
    }

    // ---- display time

    @Test
    fun timeIsFormattedFromTheStoredInstantInTheInjectedZoneAndLocale() {
        val instant = Instant.parse("2026-03-29T00:30:00Z").toEpochMilli() // the night of the European spring change
        var zone = ZoneId.of("Europe/Madrid")
        val formatter = HistoryTimeFormatter({ zone }, { Locale.US })
        val madrid = formatter.format(instant)
        zone = ZoneId.of("UTC")
        val utc = formatter.format(instant)
        zone = ZoneId.of("Pacific/Auckland")
        val auckland = formatter.format(instant)
        assertTrue(madrid.contains("1:30"), madrid)
        assertTrue(utc.contains("12:30"), utc)
        assertTrue(auckland.contains("Mar 29, 2026") && auckland.contains("1:30"), auckland)
        // The same stored instant gives the same text again: nothing is rewritten.
        assertEquals(utc, HistoryTimeFormatter({ ZoneId.of("UTC") }, { Locale.US }).format(instant))
        // After the change (Madrid is UTC+2 from 01:00 UTC) the offset moves with the zone rules.
        zone = ZoneId.of("Europe/Madrid")
        assertTrue(formatter.format(Instant.parse("2026-03-29T01:30:00Z").toEpochMilli()).contains("3:30"))
    }
}
