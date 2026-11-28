package app.fuga.domain.history

import app.fuga.domain.model.UserResponse
import app.fuga.domain.support.propRandom
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import java.time.LocalDate
import java.time.ZoneId
import java.time.ZonedDateTime

/** F11: day headings are display only. The grouping keeps the order and the entries, and follows the LOCAL day. */
class DayGroupingTest {
    private val utc = ZoneId.of("UTC")

    private fun ms(text: String, zone: ZoneId = utc): Long =
        ZonedDateTime.of(java.time.LocalDateTime.parse(text), zone).toInstant().toEpochMilli()

    private fun inv(id: Long, at: Long) =
        HistoryEntry.Invitation(id, at, false, UserResponse.ACCEPTED, HistoryApp.Unknown, HistoryIntention.None)

    private fun arr(id: Long, at: Long) = HistoryEntry.Arrival(id, at, false, HistorySpace.Removed, false)

    private val today = LocalDate.parse("2026-11-28")

    @Test
    fun emptyListHasNoGroups() {
        assertEquals(emptyList<DayGroup>(), groupByDay(emptyList(), utc, today))
    }

    @Test
    fun entriesOfTheSameDayShareOneGroupAndKeepTheirOrder() {
        val list = listOf(arr(2, ms("2026-11-28T18:00")), inv(1, ms("2026-11-28T09:00")), arr(1, ms("2026-11-28T00:00")))
        val groups = groupByDay(list, utc, today)
        assertEquals(1, groups.size)
        assertEquals(DayRelation.TODAY, groups[0].relation)
        assertEquals(list, groups[0].entries)
    }

    @Test
    fun todayYesterdayAndOlderDaysAreLabelledByRelation() {
        val list = listOf(
            arr(4, ms("2026-11-28T10:00")),
            arr(3, ms("2026-11-27T23:59")),
            arr(2, ms("2026-11-26T12:00")),
            inv(1, ms("2026-11-01T12:00")),
        )
        val groups = groupByDay(list, utc, today)
        assertEquals(listOf(DayRelation.TODAY, DayRelation.YESTERDAY, DayRelation.OTHER, DayRelation.OTHER), groups.map { it.relation })
        assertEquals(
            listOf(LocalDate.parse("2026-11-28"), LocalDate.parse("2026-11-27"), LocalDate.parse("2026-11-26"), LocalDate.parse("2026-11-01")),
            groups.map { it.day },
        )
    }

    @Test
    fun theMidnightBoundarySplitsTheDayExactly() {
        val list = listOf(arr(2, ms("2026-11-28T00:00")), arr(1, ms("2026-11-27T23:59:59.999")))
        val groups = groupByDay(list, utc, today)
        assertEquals(listOf(1, 1), groups.map { it.entries.size })
        assertEquals(listOf(DayRelation.TODAY, DayRelation.YESTERDAY), groups.map { it.relation })
    }

    @Test
    fun aZoneChangeMovesAnEntryToAnotherDay() {
        val instant = ms("2026-11-28T01:30") // 01:30 UTC
        val list = listOf(arr(1, instant))
        assertEquals(LocalDate.parse("2026-11-28"), groupByDay(list, utc, today).single().day)
        // Mexico City is UTC-6 in November: the same instant is the evening before.
        val mexico = ZoneId.of("America/Mexico_City")
        val moved = groupByDay(list, mexico, today).single()
        assertEquals(LocalDate.parse("2026-11-27"), moved.day)
        assertEquals(DayRelation.YESTERDAY, moved.relation)
        // Auckland is far ahead: the same instant is already the 28th afternoon, still the 28th.
        assertEquals(LocalDate.parse("2026-11-28"), groupByDay(list, ZoneId.of("Pacific/Auckland"), today).single().day)
    }

    @Test
    fun groupingNeverReordersOrLosesOrDuplicatesAnyEntry() = propRandom { r ->
        val zone = ZoneId.of(listOf("UTC", "America/Mexico_City", "Asia/Tokyo", "Pacific/Auckland")[r.nextInt(4)])
        val base = ms("2026-11-01T00:00")
        val entries = (1..r.nextInt(0, 40)).map { i ->
            val at = base + r.nextLong(0, 40L * 24 * 3_600_000)
            if (r.nextBoolean()) inv(i.toLong(), at) else arr(i.toLong(), at)
        }.sortedByDescending { it.atMs }
        val groups = groupByDay(entries, zone, today)
        assertEquals(entries, groups.flatMap { it.entries })
        assertTrue(groups.zipWithNext().all { (a, b) -> a.day.isAfter(b.day) })
        groups.forEach { g -> assertTrue(g.entries.isNotEmpty()) }
    }
}
