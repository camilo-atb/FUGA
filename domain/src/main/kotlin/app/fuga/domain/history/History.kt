package app.fuga.domain.history

import app.fuga.domain.model.UserResponse
import app.fuga.domain.rato.RatoDisplay
import app.fuga.domain.rato.RatoDuration
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

/** The chosen Intention of an Invitation record, as the History shows it (10.2, 10.14). The text is never logged. */
sealed interface HistoryIntention {
    /** The Invitation ended without a chosen Intention (not now, later, ignored, not delivered, closed). */
    data object None : HistoryIntention

    /** The referenced Intention exists (active or archived: archiving keeps the text). */
    class Present(val text: String) : HistoryIntention {
        override fun toString(): String = "HistoryIntention.Present"
        override fun equals(other: Any?): Boolean = other is Present && other.text == text
        override fun hashCode(): Int = text.hashCode()
    }

    /** The referenced Intention no longer exists (10.14): "Intention deleted". */
    data object Deleted : HistoryIntention
}

/** The Space of an Arrival. [Removed] is A6: the Space was deleted, the Arrival keeps its time (9.8). */
sealed interface HistorySpace {
    class Named(val name: String) : HistorySpace {
        override fun toString(): String = "HistorySpace.Named"
        override fun equals(other: Any?): Boolean = other is Named && other.name == name
        override fun hashCode(): Int = name.hashCode()
    }

    data object Removed : HistorySpace
}

/**
 * The app of an Invitation record. A package name is never shown: [Known] carries the label the Person's own
 * Observed_App row holds; [Unknown] is shown as "an observed app".
 */
sealed interface HistoryApp {
    class Known(val label: String) : HistoryApp {
        override fun toString(): String = "HistoryApp.Known"
        override fun equals(other: Any?): Boolean = other is Known && other.label == label
        override fun hashCode(): Int = label.hashCode()
    }

    data object Unknown : HistoryApp
}

/**
 * One row of the History (10.1, 10.16). [atMs] is the stored UTC epoch: the display zone is applied by the caller at
 * show time, so a zone change or DST never rewrites a record.
 */
sealed interface HistoryEntry {
    val id: Long
    val atMs: Long
    val demo: Boolean

    /** An Invitation that ended. [response] is never null: records still pending are not part of the History. */
    data class Invitation(
        override val id: Long,
        override val atMs: Long,
        override val demo: Boolean,
        val response: UserResponse,
        val app: HistoryApp,
        val intention: HistoryIntention,
    ) : HistoryEntry

    /**
     * An Arrival (proximity to a Space, never proof of an activity). [afterInvitation]: it is linked to an Invitation (10.16).
     * [rato] is the time of the closed Rato that started from this Arrival, or null (D32-N7: the Arrival row gains the time and
     * no second row exists).
     */
    data class Arrival(
        override val id: Long,
        override val atMs: Long,
        override val demo: Boolean,
        val space: HistorySpace,
        val afterInvitation: Boolean,
        val rato: HistoryRatoTime? = null,
    ) : HistoryEntry

    /**
     * A closed Rato that has no Arrival row: started by hand, or its Arrival was removed by the retention (D32-N7). [atMs] is
     * its start. The texts are the copies taken at the start (D32-N14), so the row never says "Intention deleted". The row
     * says time only, never an activity (R9.17). Redacted `toString`: both texts are the Person's words.
     */
    data class RatoEntry(
        override val id: Long,
        override val atMs: Long,
        override val demo: Boolean,
        val intentionText: String,
        val spaceName: String?,
        val time: HistoryRatoTime,
    ) : HistoryEntry {
        override fun toString(): String = "HistoryEntry.RatoEntry(id=$id, atMs=$atMs, demo=$demo, time=$time)"
    }
}

/** The time of a closed Rato as the History shows it: whole minutes, or "unfinished" for a Rato the 12-hour cap closed (D32-N9). */
sealed interface HistoryRatoTime {
    data class Closed(val display: RatoDisplay) : HistoryRatoTime

    /** Closed by the 12-hour cap: the 12 hours are never shown as time spent. */
    data object Unfinished : HistoryRatoTime

    companion object {
        /** [unclosed] wins over any stored duration. A null duration of a closed Rato counts as below one minute. */
        fun of(durationSeconds: Long?, unclosed: Boolean): HistoryRatoTime =
            if (unclosed) Unfinished else Closed(RatoDuration.display(durationSeconds ?: 0L))
    }
}

/**
 * Merges Invitation records and Arrivals in ONE list, newest first (10.3).
 *
 * Total order, so the result does not depend on the order of the input or on the database:
 * 1. [HistoryEntry.atMs] descending;
 * 2. equal times: an Arrival, then a Rato, then an Invitation (an Arrival linked to an Invitation cannot be older than it);
 * 3. equal kind: the higher id first (ids grow with creation).
 *
 * [limit] keeps only the newest entries (the screen cap); null keeps all. Nothing is lost or duplicated otherwise.
 */
object HistoryMerger {
    private fun kindRank(e: HistoryEntry): Int = when (e) {
        is HistoryEntry.Arrival -> 2
        is HistoryEntry.RatoEntry -> 1
        is HistoryEntry.Invitation -> 0
    }

    private val order: Comparator<HistoryEntry> = compareByDescending<HistoryEntry> { it.atMs }
        .thenByDescending { kindRank(it) }
        .thenByDescending { it.id }

    fun merge(
        invitations: List<HistoryEntry.Invitation>,
        arrivals: List<HistoryEntry.Arrival>,
        limit: Int? = null,
        ratos: List<HistoryEntry.RatoEntry> = emptyList(),
    ): List<HistoryEntry> {
        require(limit == null || limit >= 0) { "limit must not be negative" }
        val all = (invitations + arrivals + ratos).sortedWith(order)
        return if (limit == null) all else all.take(limit)
    }
}

/**
 * History retention (10.8, closed: 90 days). The cutoff is plain elapsed time (`days x 24 h` before now), so it does not
 * depend on the time zone or on DST. A record is expired only when it is STRICTLY older than the limit: a record exactly
 * [days] old is kept. [days] is injected.
 */
class RetentionPolicy(val days: Int) {
    init {
        require(days > 0) { "retention days must be positive" }
    }

    /** Records with a time strictly before this instant are expired. */
    fun cutoffMs(nowMs: Long): Long = nowMs - days * DAY_MS

    fun isExpired(atMs: Long, nowMs: Long): Boolean = atMs < cutoffMs(nowMs)

    private companion object {
        const val DAY_MS = 24L * 60L * 60L * 1000L
    }
}

/**
 * "Once per local day" gate (the zone is passed at each call, so a zone change moves the day boundary) for the retention check in the monitor cycle (10.8). In memory: a new process runs it again,
 * which is the intended "at least on app open". [markDone] is called only after a successful run, so a failed run is
 * retried at the next check (10.10).
 */
class DailyGate {
    private var doneOn: LocalDate? = null

    private fun dayOf(nowMs: Long, zone: ZoneId): LocalDate = Instant.ofEpochMilli(nowMs).atZone(zone).toLocalDate()

    @Synchronized
    fun isDue(nowMs: Long, zone: ZoneId): Boolean = doneOn != dayOf(nowMs, zone)

    @Synchronized
    fun markDone(nowMs: Long, zone: ZoneId) {
        doneOn = dayOf(nowMs, zone)
    }
}

/** The facts the local counts need from one Invitation record (10.11). No text, no names. */
data class RecordFact(
    /** Null while the record is pending (the Invitation has not ended). */
    val response: UserResponse?,
    val hasChosenIntention: Boolean,
    val published: Boolean,
)

/**
 * Local counts for the observable measures (10.11). Plain numbers computed on demand, never stored and never shown as a
 * score or goal. Skip results are not records, so they are not counted (10.17).
 */
data class HistoryCounts(
    /** Invitations decided by the engine: all Invitation records, pending ones included. */
    val decided: Int,
    /** Records whose response is not "not delivered" and that were published. */
    val published: Int,
    val byResponse: Map<UserResponse, Int>,
    val withChosenIntention: Int,
    /** Arrivals linked to an Invitation (the link rule requires the Space to hold the chosen Intention). */
    val arrivalsLinkedToInvitations: Int,
) {
    companion object {
        fun of(records: List<RecordFact>, linkedArrivals: Int): HistoryCounts = HistoryCounts(
            decided = records.size,
            published = records.count { it.published && it.response != UserResponse.NOT_DELIVERED },
            byResponse = UserResponse.entries.associateWith { r -> records.count { it.response == r } },
            withChosenIntention = records.count { it.hasChosenIntention },
            arrivalsLinkedToInvitations = linkedArrivals,
        )
    }
}
