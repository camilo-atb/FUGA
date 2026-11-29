package app.fuga.domain.rato

import app.fuga.domain.model.IntentionRef
import app.fuga.domain.nfc.ArrivalDebounce
import app.fuga.domain.support.propRandom
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.runBlocking
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class RatoDomainTest {
    private val t0 = 1_800_000_000_000L
    private val hour = 3_600_000L

    private fun fixture(): Triple<FakeClock, InMemoryRatoStore, Triple<StartRato, EndRato, ObserveActiveRato>> {
        val clock = FakeClock(wallMs = t0)
        val store = InMemoryRatoStore()
        return Triple(clock, store, Triple(StartRato(store, clock), EndRato(store, clock), ObserveActiveRato(store, clock)))
    }

    private fun manual(demo: Boolean = false) = StartRatoRequest(RatoStartedBy.MANUAL, intentionId = 7, intentionText = "Read", demo = demo)

    // ---- Duration (18.8, 18.9, 18.16)

    @Test
    fun durationIsEndMinusStartInWholeSecondsAndNeverNegative() {
        assertEquals(0L, RatoDuration.seconds(t0, t0))
        assertEquals(59L, RatoDuration.seconds(t0, t0 + 59_999))
        assertEquals(60L, RatoDuration.seconds(t0, t0 + 60_000))
        assertEquals(0L, RatoDuration.seconds(t0, t0 - 5_000), "a clock change gives 0")
        assertEquals(0L, RatoDuration.seconds(t0, t0 - 1))
    }

    @Test
    fun displayIsWholeMinutesWithLessThanOneMinuteBelow60Seconds() {
        assertEquals(RatoDisplay.LessThanOneMinute, RatoDuration.display(0))
        assertEquals(RatoDisplay.LessThanOneMinute, RatoDuration.display(59))
        assertEquals(RatoDisplay.Minutes(1), RatoDuration.display(60))
        assertEquals(RatoDisplay.Minutes(1), RatoDuration.display(119))
        assertEquals(RatoDisplay.Minutes(42), RatoDuration.display(42 * 60L + 59))
        assertEquals(RatoDisplay.Minutes(59), RatoDuration.display(3_599))
        assertEquals(RatoDisplay.HoursMinutes(1, 0), RatoDuration.display(3_600))
        assertEquals(RatoDisplay.HoursMinutes(1, 5), RatoDuration.display(3_900))
        assertEquals(RatoDisplay.HoursMinutes(12, 0), RatoDuration.display(RatoAutoClose.CAP_SECONDS))
        assertEquals(RatoDisplay.LessThanOneMinute, RatoDuration.display(-30))
    }

    // Feature: fuga-mvp, Property 29a: Rato duration is never negative and its display never carries seconds
    // **Validates: Requirements 18.8, 18.9**
    @Test
    fun property_durationNeverNegativeAndDisplayFloorsToMinutes() = propRandom { r ->
        val start = r.nextLong(0, 2_000_000_000_000L)
        val end = start + r.nextLong(-10 * hour, 30 * hour)
        val s = RatoDuration.seconds(start, end)
        assertTrue(s >= 0)
        val minutes = s / 60
        when (val d = RatoDuration.display(s)) {
            RatoDisplay.LessThanOneMinute -> assertEquals(0L, minutes)
            is RatoDisplay.Minutes -> assertTrue(d.minutes in 1..59 && d.minutes.toLong() == minutes)
            is RatoDisplay.HoursMinutes -> assertTrue(d.minutes in 0..59 && d.hours * 60 + d.minutes == minutes && d.hours >= 1)
        }
    }

    // ---- Start, end, one active Rato (18.3, 18.9)

    @Test
    fun aRatoUnderSixtySecondsIsSavedWithItsDuration() = runBlocking {
        val (clock, store, uc) = fixture()
        val (start, end, _) = uc
        assertTrue(start(manual()) is StartRatoResult.Started)
        clock.wallMs = t0 + 59_000
        val ended = (end(RatoEndedBy.MANUAL) as EndRatoResult.Ended).rato
        assertEquals(59L, ended.durationSeconds)
        assertEquals(RatoDisplay.LessThanOneMinute, RatoDuration.display(ended.durationSeconds!!))
        assertEquals(1, store.all.size)
    }

    @Test
    fun aRatoOfExactlySixtySecondsIsOneMinute() = runBlocking {
        val (clock, _, uc) = fixture()
        val (start, end, _) = uc
        start(manual())
        clock.wallMs = t0 + 60_000
        val ended = (end(RatoEndedBy.NFC) as EndRatoResult.Ended).rato
        assertEquals(60L, ended.durationSeconds)
        assertEquals(RatoEndedBy.NFC, ended.endedBy)
        assertFalse(ended.unclosed)
        assertEquals(RatoDisplay.Minutes(1), RatoDuration.display(ended.durationSeconds!!))
    }

    @Test
    fun aClockThatWentBackwardsEndsWithZeroDuration() = runBlocking {
        val (clock, _, uc) = fixture()
        val (start, end, _) = uc
        start(manual())
        clock.wallMs = t0 - 10_000
        assertEquals(0L, (end(RatoEndedBy.MANUAL) as EndRatoResult.Ended).rato.durationSeconds)
    }

    @Test
    fun aSecondStartChangesNothingAndReportsTheActiveRato() = runBlocking {
        val (clock, store, uc) = fixture()
        val (start, end, observe) = uc
        val first = (start(manual()) as StartRatoResult.Started).rato
        clock.wallMs += 1_000
        val again = start(manual())
        assertTrue(again is StartRatoResult.AlreadyActive && again.active.id == first.id)
        assertEquals(1, store.all.size)
        assertEquals(first.id, observe.current()?.id)
        assertEquals(EndRatoResult.NoActive, run { end(RatoEndedBy.MANUAL); end(RatoEndedBy.MANUAL) })
    }

    @Test
    fun startingCopiesNamesAndInheritsTheDemoFlag() = runBlocking {
        val (_, store, uc) = fixture()
        val r = (uc.first(
            StartRatoRequest(RatoStartedBy.NFC, 3, "Read", spaceId = 9, spaceName = "Desk", arrivalId = 44, demo = true),
        ) as StartRatoResult.Started).rato
        assertEquals("Read", r.intentionTextSnapshot)
        assertEquals("Desk", r.spaceNameSnapshot)
        assertEquals(44L, r.arrivalId)
        assertTrue(r.demo)
        assertEquals(r, store.all.single())
    }

    @Test
    fun twoConcurrentStartsLeaveExactlyOneActiveRato() {
        repeat(20) {
            val (_, store, uc) = fixture()
            val results = runBlocking {
                (1..8).map { async(Dispatchers.Default) { uc.first(manual()) } }.awaitAll()
            }
            assertEquals(1, results.count { it is StartRatoResult.Started })
            assertEquals(7, results.count { it is StartRatoResult.AlreadyActive })
            assertEquals(1, store.all.count { it.isActive })
        }
    }

    // Feature: fuga-mvp, Property 29b: at most one active Rato after any sequence of operations
    // **Validates: Requirements 18.3**
    @Test
    fun property_neverMoreThanOneActiveRato() = propRandom { r ->
        val (clock, store, uc) = fixture()
        val (start, end, observe) = uc
        runBlocking {
            repeat(r.nextInt(1, 40)) {
                clock.wallMs += r.nextLong(-1_000, 5 * hour)
                when (r.nextInt(3)) {
                    0 -> start(manual(demo = r.nextBoolean()))
                    1 -> end(if (r.nextBoolean()) RatoEndedBy.MANUAL else RatoEndedBy.NFC)
                    else -> observe.current()
                }
                assertTrue(store.all.count { it.isActive } <= 1)
            }
        }
        assertTrue(store.all.all { (it.durationSeconds ?: 0) >= 0 })
    }

    // ---- 12-hour automatic close (D32-N9)

    @Test
    fun exactlyTwelveHoursCloses_twelveHoursMinusOneMillisecondDoesNot() {
        assertTrue(RatoAutoClose.isExpired(t0, t0 + 12 * hour))
        assertFalse(RatoAutoClose.isExpired(t0, t0 + 12 * hour - 1))
        assertFalse(RatoAutoClose.isExpired(t0, t0 - 1), "a clock that went backwards never expires")
    }

    @Test
    fun anExpiredRatoClosesAsAutoCapAtStartPlusTwelveHours() = runBlocking {
        val (clock, store, uc) = fixture()
        val (start, _, observe) = uc
        start(manual())
        clock.wallMs = t0 + 12 * hour - 1
        assertTrue(observe.current()!!.isActive)
        clock.wallMs = t0 + 20 * hour
        assertNull(observe.current())
        val closed = store.all.single()
        assertEquals(RatoEndedBy.AUTO_CAP, closed.endedBy)
        assertTrue(closed.unclosed)
        assertEquals(t0 + 12 * hour, closed.endedAtMs)
        assertEquals(43_200L, closed.durationSeconds)
    }

    @Test
    fun aForgottenRatoDoesNotBlockANewStartAndEndingAfterTwelveHoursReportsNoActive() = runBlocking {
        val (clock, store, uc) = fixture()
        val (start, end, _) = uc
        start(manual())
        clock.wallMs = t0 + 13 * hour
        assertEquals(EndRatoResult.NoActive, end(RatoEndedBy.MANUAL))
        assertTrue(store.all.single().unclosed)
        assertTrue(start(manual()) is StartRatoResult.Started)
        assertEquals(1, store.all.count { it.isActive })
        assertEquals(2, store.all.size)
    }

    @Test
    fun aRatoClosedByHandIsNeverUnclosed() = runBlocking {
        val (clock, _, uc) = fixture()
        uc.first(manual())
        clock.wallMs = t0 + 12 * hour - 1
        val ended = (uc.second(RatoEndedBy.MANUAL) as EndRatoResult.Ended).rato
        assertFalse(ended.unclosed)
        assertEquals(12 * 3600L - 1, ended.durationSeconds)
    }

    // ---- Tap policy (18.1, 18.10, 18.11, 18.17)

    private val someIntention = listOf(IntentionRef(1, "Read", true))

    @Test
    fun tapPolicyTable() {
        val manualRato = ActiveRato(1, null, t0)
        val atSpace5 = ActiveRato(2, 5, t0)
        assertEquals(TapDecision.RecordArrival(true), RatoTapPolicy.decide(null, 5, true))
        assertEquals(TapDecision.RecordArrival(false), RatoTapPolicy.decide(null, 5, false))
        assertEquals(TapDecision.EndRato, RatoTapPolicy.decide(atSpace5, 5, false))
        assertEquals(TapDecision.RecordArrival(false), RatoTapPolicy.decide(atSpace5, 6, true), "another Space")
        assertEquals(TapDecision.RecordArrival(false), RatoTapPolicy.decide(manualRato, 5, true), "a manual Rato with a tag")
    }

    @Test
    fun theOfferNeedsAnActiveIntentionAndNoActiveRato() {
        assertTrue(RatoTapPolicy.offerPossible(null, someIntention))
        assertFalse(RatoTapPolicy.offerPossible(null, emptyList()))
        assertFalse(RatoTapPolicy.offerPossible(null, listOf(IntentionRef(1, "Read", false))))
        assertFalse(RatoTapPolicy.offerPossible(ActiveRato(1, 5, t0), someIntention))
    }

    // Feature: fuga-mvp, Property 29c: the tap policy ends a Rato only for the Space where it started
    // **Validates: Requirements 18.10, 18.17**
    @Test
    fun property_tapPolicyEndsOnlyAtTheSameSpace() = propRandom { r ->
        val spaceId: Long? = if (r.nextInt(4) == 0) null else r.nextLong(1, 6)
        val active = if (r.nextInt(3) == 0) null else ActiveRato(1, spaceId, t0)
        val tapped = r.nextLong(1, 6)
        val offer = r.nextBoolean()
        val d = RatoTapPolicy.decide(active, tapped, offer)
        when {
            active == null -> assertEquals(TapDecision.RecordArrival(offer), d)
            spaceId != null && spaceId == tapped -> assertEquals(TapDecision.EndRato, d)
            else -> assertEquals(TapDecision.RecordArrival(false), d)
        }
    }

    @Test
    fun aRepeatedDeliveryWithinFiveSecondsNeitherStartsNorEndsARato() {
        val debounce = ArrivalDebounce()
        assertTrue(debounce.admit(5, 10_000))
        // The Rato was just started from that touch: the repeat is dropped before the policy sees it.
        assertFalse(debounce.admit(5, 14_999))
        assertTrue(debounce.admit(5, 15_000))
        // A different Space never suppresses this one.
        assertTrue(debounce.admit(6, 10_001))
    }

    // ---- Intention choice (D32-N12)

    @Test
    fun theSpaceIntentionWinsThenTheMostRecentActiveThenNone() {
        val a = IntentionRef(1, "A", true)
        val b = IntentionRef(4, "B", true)
        val c = IntentionRef(9, "C", false)
        assertEquals(a, RatoIntentionChoice.choose(1, listOf(a, b, c)))
        assertEquals(b, RatoIntentionChoice.choose(null, listOf(a, b, c)))
        assertEquals(b, RatoIntentionChoice.choose(9, listOf(a, b, c)), "an inactive linked Intention is not used")
        assertEquals(b, RatoIntentionChoice.choose(77, listOf(a, b)))
        assertNull(RatoIntentionChoice.choose(null, listOf(c)))
        assertNull(RatoIntentionChoice.choose(1, emptyList()))
    }

    // Feature: fuga-mvp, Property 29d: the chosen Intention is always active; none only when no active Intention exists
    // **Validates: Requirements 18.4**
    @Test
    fun property_choiceIsActiveOrNone() = propRandom { r ->
        val ids = (1L..8L).shuffled(r).take(r.nextInt(0, 6))
        val list = ids.map { IntentionRef(it, "t$it", r.nextBoolean()) }
        val linked = if (r.nextBoolean()) r.nextLong(1, 9) else null
        val chosen = RatoIntentionChoice.choose(linked, list)
        if (list.none { it.active }) assertNull(chosen) else assertTrue(chosen != null && chosen.active)
        if (chosen != null && linked != null && list.any { it.id == linked && it.active }) assertEquals(linked, chosen.id)
    }

    @Test
    fun theRatoModelRejectsInconsistentStates() {
        val base = Rato(1, t0, null, null, RatoStartedBy.MANUAL, null, false, null, null, null, "x", null, false)
        assertTrue(base.isActive)
        assertEquals(ActiveRato(1, null, t0), base.toActive())
        assertTrue(runCatching { base.copy(endedAtMs = t0) }.isFailure)
        assertTrue(runCatching { base.copy(unclosed = true) }.isFailure)
        assertFalse(base.toString().contains("x"), "the snapshots are never part of toString")
    }
}
