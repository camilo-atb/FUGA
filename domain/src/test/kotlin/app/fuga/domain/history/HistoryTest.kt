package app.fuga.domain.history

import app.fuga.domain.model.UserResponse
import app.fuga.domain.support.propRandom
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertThrows
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import java.time.ZoneId
import java.time.ZonedDateTime
import kotlin.random.Random

/**
 * The pure History rules: merge and order (10.3, Property 23 style, fixed seeds through kotest), tie-break, the cap,
 * retention (10.8), the daily gate and the local counts (10.11). Property 23 itself (task 10.7) is optional and not
 * claimed here; this is the unit-level coverage of task 10.6.
 */
class HistoryTest {
    private fun inv(id: Long, at: Long, response: UserResponse = UserResponse.ACCEPTED, demo: Boolean = false) =
        HistoryEntry.Invitation(id, at, demo, response, HistoryApp.Unknown, HistoryIntention.None)

    private fun arr(id: Long, at: Long, linked: Boolean = false) =
        HistoryEntry.Arrival(id, at, false, HistorySpace.Removed, linked)

    private fun random(r: Random, count: Int, maxTime: Long): Pair<List<HistoryEntry.Invitation>, List<HistoryEntry.Arrival>> {
        // Few distinct times on purpose: many equal timestamps exercise the tie-break.
        val invs = (1..r.nextInt(0, count)).map { inv(it.toLong(), r.nextLong(0, maxTime), UserResponse.entries[r.nextInt(6)]) }
        val arrs = (1..r.nextInt(0, count)).map { arr(it.toLong(), r.nextLong(0, maxTime), r.nextBoolean()) }
        return invs to arrs
    }

    private fun key(e: HistoryEntry) = (if (e is HistoryEntry.Arrival) "A" else "I") + e.id

    @Test
    fun mergeIsNewestFirstLosesNothingDuplicatesNothingAndIgnoresInputOrder() = propRandom { r ->
        val (invs, arrs) = random(r, 40, if (r.nextBoolean()) 6 else 1_000_000)
        val merged = HistoryMerger.merge(invs, arrs)
        assertEquals(invs.size + arrs.size, merged.size)
        assertEquals((invs + arrs).map(::key).sorted(), merged.map(::key).sorted())
        assertEquals(merged.size, merged.map(::key).toSet().size)
        assertTrue(merged.zipWithNext().all { (a, b) -> a.atMs >= b.atMs })
        // The same entries in another input order give the same list (a total order, not a stable sort of the input).
        assertEquals(merged, HistoryMerger.merge(invs.shuffled(r), arrs.shuffled(r)))
    }

    @Test
    fun equalTimesPutAnArrivalBeforeAnInvitationThenTheHigherIdFirst() {
        val merged = HistoryMerger.merge(listOf(inv(1, 100), inv(2, 100)), listOf(arr(1, 100), arr(2, 100)))
        assertEquals(listOf("A2", "A1", "I2", "I1"), merged.map(::key))
        assertEquals(listOf("A1", "I1"), HistoryMerger.merge(listOf(inv(1, 100)), listOf(arr(1, 100))).map(::key))
    }

    @Test
    fun anArrivalAfterItsInvitationShowsAboveIt() {
        val merged = HistoryMerger.merge(listOf(inv(1, 1_000)), listOf(arr(1, 2_000, linked = true)))
        assertEquals(listOf("A1", "I1"), merged.map(::key))
    }

    @Test
    fun theCapKeepsTheNewestEntriesOnly() {
        val merged = HistoryMerger.merge(listOf(inv(1, 10), inv(2, 30)), listOf(arr(1, 20), arr(2, 40)), limit = 3)
        assertEquals(listOf("A2", "I2", "A1"), merged.map(::key))
        assertEquals(emptyList<HistoryEntry>(), HistoryMerger.merge(emptyList(), emptyList()))
        assertEquals(emptyList<HistoryEntry>(), HistoryMerger.merge(listOf(inv(1, 1)), emptyList(), limit = 0))
        assertThrows(IllegalArgumentException::class.java) { HistoryMerger.merge(emptyList(), emptyList(), limit = -1) }
    }

    @Test
    fun theDeletedAndRemovedMarkersAreDistinctFromAnyText() {
        assertFalse(HistoryIntention.Deleted == HistoryIntention.Present("Intention deleted"))
        assertFalse(HistorySpace.Removed == HistorySpace.Named("Space removed"))
        // Texts and names never reach toString (logs).
        assertEquals("HistoryIntention.Present", HistoryIntention.Present("secret").toString())
        assertEquals("HistorySpace.Named", HistorySpace.Named("secret").toString())
        assertEquals("HistoryApp.Known", HistoryApp.Known("secret").toString())
    }

    // ---- retention

    private val day = 24L * 60 * 60 * 1000

    @Test
    fun aRecordExactlyNinetyDaysOldIsKeptAndOneMillisecondOlderIsExpired() {
        val policy = RetentionPolicy(90)
        val now = 200L * day
        assertEquals(now - 90 * day, policy.cutoffMs(now))
        assertFalse(policy.isExpired(now - 90 * day, now))
        assertTrue(policy.isExpired(now - 90 * day - 1, now))
        assertFalse(policy.isExpired(now, now))
        assertFalse(policy.isExpired(now + 1, now)) // a time in the future (the wall clock went back) is never expired
        assertThrows(IllegalArgumentException::class.java) { RetentionPolicy(0) }
    }

    @Test
    fun theCutoffDoesNotDependOnTheTimeZoneOrADstChange() {
        // Across the 2026 European and US spring changes: the cutoff is elapsed time, identical for every zone.
        val now = ZonedDateTime.of(2026, 4, 1, 12, 0, 0, 0, ZoneId.of("Europe/Madrid")).toInstant().toEpochMilli()
        val policy = RetentionPolicy(90)
        val expected = now - 90 * day
        for (zone in listOf("Europe/Madrid", "America/New_York", "Pacific/Auckland", "Asia/Kolkata")) {
            val sameInstant = ZonedDateTime.ofInstant(java.time.Instant.ofEpochMilli(now), ZoneId.of(zone)).toInstant().toEpochMilli()
            assertEquals(expected, policy.cutoffMs(sameInstant))
        }
    }

    @Test
    fun retentionIsMonotonicInTimeProperty() = propRandom { r ->
        val policy = RetentionPolicy(r.nextInt(1, 400))
        val now = r.nextLong(0, 10_000_000_000_000L)
        val a = r.nextLong(0, 10_000_000_000_000L)
        val b = a + r.nextLong(0, 1_000_000_000L)
        // If the newer record is expired, the older one is too.
        if (policy.isExpired(b, now)) assertTrue(policy.isExpired(a, now))
    }

    // ---- the daily gate

    @Test
    fun theGateRunsOncePerLocalDayAndReopensAtLocalMidnightOfItsZone() {
        val zone = ZoneId.of("Europe/Madrid")
        val gate = DailyGate()
        val noon = ZonedDateTime.of(2026, 6, 1, 12, 0, 0, 0, zone).toInstant().toEpochMilli()
        assertTrue(gate.isDue(noon, zone))
        gate.markDone(noon, zone)
        assertFalse(gate.isDue(noon + 1000, zone))
        val lateEvening = ZonedDateTime.of(2026, 6, 1, 23, 59, 59, 0, zone).toInstant().toEpochMilli()
        assertFalse(gate.isDue(lateEvening, zone))
        assertTrue(gate.isDue(lateEvening + 1000, zone)) // 00:00:00 on 2 June, local
    }

    @Test
    fun theLocalDayFollowsTheInjectedZoneNotUtc() {
        val instant = ZonedDateTime.of(2026, 6, 1, 23, 30, 0, 0, ZoneId.of("UTC")).toInstant().toEpochMilli()
        val auckland = ZoneId.of("Pacific/Auckland") // already 2 June there
        val utc = ZoneId.of("UTC")
        val a = DailyGate()
        val u = DailyGate()
        a.markDone(instant, auckland)
        u.markDone(instant, utc)
        val oneHourLater = instant + 60 * 60 * 1000
        assertFalse(a.isDue(oneHourLater, auckland))
        assertTrue(u.isDue(oneHourLater, utc)) // 00:30 on 2 June in UTC
    }

    @Test
    fun aZoneChangeMovesTheDayBoundary() {
        val gate = DailyGate()
        val instant = ZonedDateTime.of(2026, 6, 1, 12, 0, 0, 0, ZoneId.of("UTC")).toInstant().toEpochMilli()
        gate.markDone(instant, ZoneId.of("UTC"))
        assertFalse(gate.isDue(instant, ZoneId.of("UTC")))
        // The same instant is already the next day in Auckland (UTC+12): a Person who travelled gets one more run.
        assertTrue(gate.isDue(instant, ZoneId.of("Pacific/Auckland")))
    }

    @Test
    fun aGateThatWasNeverMarkedIsDue() {
        assertTrue(DailyGate().isDue(0, ZoneId.of("UTC")))
    }

    // ---- counts

    @Test
    fun countsAreSimpleNumbersFromTheRecords() {
        val facts = listOf(
            RecordFact(UserResponse.ACCEPTED, hasChosenIntention = true, published = true),
            RecordFact(UserResponse.NOT_NOW, hasChosenIntention = false, published = true),
            RecordFact(UserResponse.NOT_DELIVERED, hasChosenIntention = false, published = false),
            RecordFact(null, hasChosenIntention = false, published = true),
            RecordFact(UserResponse.LATER, hasChosenIntention = false, published = true),
        )
        val counts = HistoryCounts.of(facts, linkedArrivals = 1)
        assertEquals(5, counts.decided)
        assertEquals(4, counts.published)
        assertEquals(1, counts.byResponse.getValue(UserResponse.ACCEPTED))
        assertEquals(1, counts.byResponse.getValue(UserResponse.NOT_NOW))
        assertEquals(0, counts.byResponse.getValue(UserResponse.IGNORED))
        assertEquals(1, counts.withChosenIntention)
        assertEquals(1, counts.arrivalsLinkedToInvitations)
        assertEquals(0, HistoryCounts.of(emptyList(), 0).decided)
    }

    @Test
    fun countsByResponseNeverExceedTheDecidedTotalProperty() = propRandom { r ->
        val facts = (0 until r.nextInt(0, 60)).map {
            RecordFact(if (r.nextInt(7) == 0) null else UserResponse.entries[r.nextInt(6)], r.nextBoolean(), r.nextBoolean())
        }
        val c = HistoryCounts.of(facts, 0)
        assertEquals(facts.size, c.decided)
        assertTrue(c.byResponse.values.sum() <= c.decided)
        assertTrue(c.published <= c.decided)
        assertEquals(facts.count { it.response == null } + c.byResponse.values.sum(), c.decided)
    }
}
