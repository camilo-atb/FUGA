package app.fuga.domain.history

import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

/** How a day relates to "today", which decides its heading: "Today", "Yesterday" or the full date. */
enum class DayRelation { TODAY, YESTERDAY, OTHER }

/** The entries of one LOCAL day, in the order they were given (newest first). */
class DayGroup(val day: LocalDate, val relation: DayRelation, val entries: List<HistoryEntry>) {
    override fun equals(other: Any?): Boolean =
        other is DayGroup && other.day == day && other.relation == relation && other.entries == entries

    override fun hashCode(): Int = 31 * (31 * day.hashCode() + relation.hashCode()) + entries.hashCode()
}

/**
 * Groups an already ordered list (newest first) by the LOCAL day of each entry's stored UTC time, in [zone] (F11, steering 8.4).
 * Display only: the order and the entries are exactly those given, nothing is merged or counted. [today] is the local date of
 * "now" in the same zone, injected so the function stays pure. A zone change moves an entry to the day it has in the new zone.
 */
fun groupByDay(entries: List<HistoryEntry>, zone: ZoneId, today: LocalDate): List<DayGroup> {
    val groups = ArrayList<DayGroup>()
    var currentDay: LocalDate? = null
    var bucket = ArrayList<HistoryEntry>()
    fun flush() {
        val day = currentDay ?: return
        val relation = when (day) {
            today -> DayRelation.TODAY
            today.minusDays(1) -> DayRelation.YESTERDAY
            else -> DayRelation.OTHER
        }
        groups += DayGroup(day, relation, bucket)
    }
    for (entry in entries) {
        val day = Instant.ofEpochMilli(entry.atMs).atZone(zone).toLocalDate()
        if (day != currentDay) {
            flush()
            currentDay = day
            bucket = ArrayList()
        }
        bucket += entry
    }
    flush()
    return groups
}
