package com.fuga.app.rato

import androidx.test.ext.junit.runners.AndroidJUnit4
import app.fuga.domain.rato.RatoDuration
import app.fuga.domain.rato.RatoDisplay
import app.fuga.domain.rato.RatoEndedBy
import app.fuga.domain.rato.RatoStartedBy
import com.fuga.app.intentions.FakeIntentionRepository
import com.fuga.app.spaces.FakeClock
import com.fuga.app.spaces.FakeSpaceRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.cancel
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runCurrent
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Start and end of the Rato with an injected clock and a store double (tasks 20.7 and 20.8; requirements 18.3 to 18.9, 18.16,
 * 18.18; D32-N5, N9, N12, N14, N15). The Room behavior is covered by `RoomRatoRepositoryTest`.
 */
@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(AndroidJUnit4::class)
class RatoControllerTest {
    private val scope = CoroutineScope(Dispatchers.Unconfined)
    private val intentions = FakeIntentionRepository(listOf("Read", "Walk")) // ids 1 and 2
    private val spaces = FakeSpaceRepository(intentions)
    private val store = FakeRatoStore()
    private val clock = FakeClock(elapsed = 1_000, wall = 1_800_000_000_000L)
    private var demo = false
    private val controller = RatoController(store, intentions, spaces, clock, { demo }, scope, noticeMs = 60_000)
    private val minute = 60_000L
    private val hour = 60 * minute

    @After
    fun tearDown() = scope.cancel()

    private fun registerDesk(intentionId: Long? = null) = runBlocking {
        spaces.register("Desk", ByteArray(32) { 3 }, intentionId)
        spaces.items.first().id
    }

    // ---- manual start (no Space)

    @Test
    fun aManualStartWithTheNewestIntentionKeepsACopyOfItsTextAndNoSpace() = runBlocking {
        val result = controller.startManual()
        val rato = (result as RatoStartResult.Started).rato
        assertEquals(2L, rato.intentionId) // the newest active one (D32-N12)
        assertEquals("Walk", rato.intentionTextSnapshot)
        assertNull(rato.spaceId)
        assertNull(rato.spaceNameSnapshot)
        assertNull(rato.arrivalId)
        assertEquals(RatoStartedBy.MANUAL, rato.startedBy)
        assertEquals(clock.wall, rato.startedAtMs)
        assertEquals(rato, controller.active.value)
        assertEquals(RatoNotice.Started, controller.notice.value)
    }

    @Test
    fun aManualStartWithAChosenIntentionUsesThatOne() = runBlocking {
        val rato = (controller.startManual(intentionId = 1L) as RatoStartResult.Started).rato
        assertEquals("Read", rato.intentionTextSnapshot)
    }

    @Test
    fun withoutAnActiveIntentionThereIsNoRatoAndNothingIsStored() = runBlocking {
        runBlocking { intentions.archive(1L); intentions.archive(2L) }
        assertEquals(RatoStartResult.NoIntention, controller.startManual())
        assertEquals(RatoStartResult.NoIntention, controller.startManual(intentionId = 1L)) // archived: not chosen
        assertTrue(store.all.isEmpty())
        assertNull(controller.active.value)
    }

    @Test
    fun anUnknownIntentionIdStartsNothing() = runBlocking {
        assertEquals(RatoStartResult.NoIntention, controller.startManual(intentionId = 99L))
        assertTrue(store.all.isEmpty())
    }

    @Test
    fun aSecondStartIsRefusedAndTheFirstRatoIsKept() = runBlocking {
        controller.startManual(1L)
        assertEquals(RatoStartResult.AlreadyActive, controller.startManual(2L))
        assertEquals(1, store.all.size)
        assertEquals(1L, controller.active.value!!.intentionId)
    }

    @Test
    fun theDemoFlagOfAManualStartIsTheModeInEffect() = runBlocking {
        demo = true
        assertTrue((controller.startManual() as RatoStartResult.Started).rato.demo)
    }

    // ---- start from an Arrival

    @Test
    fun aStartFromAnArrivalUsesTheLinkedIntentionTheSpaceNameTheArrivalIdAndTheArrivalDemoFlag() = runBlocking {
        val spaceId = registerDesk(intentionId = 1L)
        demo = false
        val rato = (controller.startFromArrival(arrivalId = 7L, spaceId = spaceId, arrivalDemo = true) as RatoStartResult.Started).rato
        assertEquals(RatoStartedBy.NFC, rato.startedBy)
        assertEquals(1L, rato.intentionId)
        assertEquals("Read", rato.intentionTextSnapshot)
        assertEquals("Desk", rato.spaceNameSnapshot)
        assertEquals(spaceId, rato.spaceId)
        assertEquals(7L, rato.arrivalId)
        assertTrue("the flag comes from the Arrival, not from the mode now", rato.demo)
    }

    @Test
    fun aSpaceWithoutALinkedIntentionFallsBackToTheNewestActiveOne() = runBlocking {
        val spaceId = registerDesk(intentionId = null)
        val rato = (controller.startFromArrival(1L, spaceId, false) as RatoStartResult.Started).rato
        assertEquals("Walk", rato.intentionTextSnapshot)
    }

    @Test
    fun theSnapshotsStayWhenTheIntentionIsEditedOrDeletedAndTheSpaceIsRenamed() = runBlocking {
        val spaceId = registerDesk(intentionId = 1L)
        controller.startFromArrival(1L, spaceId, false)
        intentions.delete(1L)
        spaces.rename(spaceId, "Other")
        val stored = store.all.single()
        assertEquals("Read", stored.intentionTextSnapshot)
        assertEquals("Desk", stored.spaceNameSnapshot)
    }

    @Test
    fun aFailedStartIsReportedAsFailedAndTheNoticeSaysSoWithoutStoringAnything() = runBlocking {
        store.failStart = true
        assertEquals(RatoStartResult.Failed, controller.startManual())
        assertEquals(RatoNotice.StartFailed, controller.notice.value)
        assertTrue(store.all.isEmpty())
        assertNull(controller.active.value)
    }

    // ---- end by button

    @Test
    fun endingByButtonStoresTheWholeMinutesAndShowsTheEndNoticeOnce() = runBlocking {
        controller.startManual()
        clock.wall += 42 * minute + 30_000
        val ended = controller.endManual()!!
        assertEquals(RatoEndedBy.MANUAL, ended.endedBy)
        assertEquals(42 * 60L + 30, ended.durationSeconds)
        assertEquals(RatoDisplay.Minutes(42), RatoDuration.display(ended.durationSeconds!!))
        assertFalse(ended.unclosed)
        assertNull(controller.active.value)
        assertEquals(RatoNotice.Ended(ended), controller.notice.value)
    }

    @Test
    fun endingTwiceDoesNothingTheSecondTime() = runBlocking {
        controller.startManual()
        clock.wall += minute
        assertNotNull(controller.endManual())
        assertNull(controller.endManual())
        assertEquals(1, store.all.size)
    }

    @Test
    fun aRatoUnderOneMinuteIsSavedAndShownAsLessThanOneMinute() = runBlocking {
        controller.startManual()
        clock.wall += 59_000
        val ended = controller.endManual()!!
        assertEquals(59L, ended.durationSeconds)
        assertEquals(RatoDisplay.LessThanOneMinute, RatoDuration.display(ended.durationSeconds!!))
        assertEquals(1, store.all.size) // no discard, no undo (D32-N5)
    }

    @Test
    fun sixtySecondsIsOneMinute() = runBlocking {
        controller.startManual()
        clock.wall += 60_000
        assertEquals(RatoDisplay.Minutes(1), RatoDuration.display(controller.endManual()!!.durationSeconds!!))
    }

    @Test
    fun aClockThatWentBackwardsGivesZeroNotANegativeTime() = runBlocking {
        controller.startManual()
        clock.wall -= 5 * minute
        assertEquals(0L, controller.endManual()!!.durationSeconds)
    }

    @Test
    fun aRatoForgottenForTwelveHoursClosesAsUnfinishedAndNeverShowsTwelveHoursSpent() = runBlocking {
        controller.startManual()
        clock.wall += 12 * hour
        val ended = controller.endManual()!!
        assertTrue(ended.unclosed)
        assertEquals(RatoEndedBy.AUTO_CAP, ended.endedBy)
        assertEquals(RatoNotice.Ended(ended), controller.notice.value)
        assertNull(controller.active.value)
    }

    @Test
    fun twelveHoursMinusOneMillisecondIsStillAnOrdinaryEnd() = runBlocking {
        controller.startManual()
        clock.wall += 12 * hour - 1
        val ended = controller.endManual()!!
        assertFalse(ended.unclosed)
        assertEquals(RatoEndedBy.MANUAL, ended.endedBy)
        assertEquals(12 * 3600L - 1, ended.durationSeconds) // floor of the seconds
    }

    @Test
    fun refreshClosesAForgottenRatoAndAFreshControllerSeesTheSameActiveRato() = runBlocking {
        controller.startManual()
        val again = RatoController(store, intentions, spaces, clock, { demo }, scope)
        again.refresh()
        assertEquals(controller.active.value, again.active.value) // process death: Room is the source of truth
        clock.wall += 13 * hour
        again.refresh()
        assertNull(again.active.value)
        assertTrue(store.all.single().unclosed)
    }

    @Test
    fun anUnreadableStoreKeepsWhatWasShownOnRefresh() = runBlocking {
        controller.startManual()
        store.failReads = true
        controller.refresh()
        assertNotNull(controller.active.value)
    }

    @Test
    fun aNewRatoCanStartAfterAForgottenOneWasClosed() = runBlocking {
        controller.startManual()
        clock.wall += 20 * hour
        assertTrue(controller.startManual() is RatoStartResult.Started)
        assertEquals(2, store.all.size)
    }

    // ---- the message disappears by itself (about 3 s) and never carries a button

    @Test
    fun theEndNoticeLivesAboutThreeSecondsInVirtualTime() {
        val test = TestScope()
        val timed = RatoController(store, intentions, spaces, clock, { demo }, test) // default: the 3 s of the Arrival card
        test.runCurrent()
        runBlocking { timed.startManual() }
        clock.wall += minute
        runBlocking { timed.endManual() }
        test.runCurrent()
        assertTrue(timed.notice.value is RatoNotice.Ended)
        test.advanceTimeBy(2_999)
        test.runCurrent()
        assertTrue(timed.notice.value is RatoNotice.Ended)
        test.advanceTimeBy(1)
        test.runCurrent()
        assertNull(timed.notice.value)
        test.cancel()
    }

    @Test
    fun aNewerNoticeReplacesTheOlderAndTheOlderTimerDoesNotClearIt() {
        val test = TestScope()
        val timed = RatoController(store, intentions, spaces, clock, { demo }, test)
        runBlocking { timed.startManual() } // Started notice at t = 0
        test.advanceTimeBy(2_000)
        clock.wall += minute
        runBlocking { timed.endManual() } // Ended notice at t = 2 s
        test.advanceTimeBy(1_500) // t = 3.5 s: the first timer is over, the second is not
        test.runCurrent()
        assertTrue(timed.notice.value is RatoNotice.Ended)
        test.advanceTimeBy(1_500)
        test.runCurrent()
        assertNull(timed.notice.value)
        test.cancel()
    }
}
