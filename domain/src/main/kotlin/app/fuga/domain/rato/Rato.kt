package app.fuga.domain.rato

import app.fuga.domain.model.IntentionRef

/** How a Rato started (D32, requirement 18). A Rato is NOT a usage Session of an Observed_App. */
enum class RatoStartedBy { NFC, MANUAL }

/** How a Rato ended. [AUTO_CAP] is the 12-hour automatic close (D32-N9). */
enum class RatoEndedBy { NFC, MANUAL, AUTO_CAP }

/**
 * Time the Person chose to spend at a Space or with an Intention. It records time only: it never proves an activity.
 * [endedAtMs] null means active. The two snapshots are copies taken at the start (D32-N14); they are never logged,
 * so [toString] is redacted.
 */
data class Rato(
    val id: Long,
    val startedAtMs: Long,
    val endedAtMs: Long?,
    val durationSeconds: Long?,
    val startedBy: RatoStartedBy,
    val endedBy: RatoEndedBy?,
    val unclosed: Boolean,
    val intentionId: Long?,
    val spaceId: Long?,
    val arrivalId: Long?,
    val intentionTextSnapshot: String,
    val spaceNameSnapshot: String?,
    val demo: Boolean,
) {
    init {
        require((endedAtMs == null) == (endedBy == null)) { "endedAtMs and endedBy are both set or both null" }
        require((endedAtMs == null) == (durationSeconds == null)) { "durationSeconds is set exactly when the Rato ended" }
        require(!unclosed || endedBy == RatoEndedBy.AUTO_CAP) { "only an automatic close can be unclosed" }
    }

    val isActive: Boolean get() = endedAtMs == null

    fun toActive(): ActiveRato = ActiveRato(id, spaceId, startedAtMs)

    override fun toString(): String =
        "Rato(id=$id, startedAtMs=$startedAtMs, endedAtMs=$endedAtMs, startedBy=$startedBy, endedBy=$endedBy, unclosed=$unclosed, demo=$demo)"
}

/** The facts the tap policy needs about the active Rato. */
data class ActiveRato(val id: Long, val spaceId: Long?, val startedAtMs: Long)

/** Everything needed to create a Rato; the store assigns the id. [startedAtMs] comes from the injected Clock. */
data class RatoDraft(
    val startedAtMs: Long,
    val startedBy: RatoStartedBy,
    val intentionId: Long?,
    val intentionTextSnapshot: String,
    val spaceId: Long?,
    val spaceNameSnapshot: String?,
    val arrivalId: Long?,
    val demo: Boolean,
) {
    override fun toString(): String = "RatoDraft(startedAtMs=$startedAtMs, startedBy=$startedBy, demo=$demo)"
}

/** Whole-minute display of a duration (D32-N5, 18.8). A value, not a string: the app maps it to resources. */
sealed interface RatoDisplay {
    /** Below 60 s, saved and shown as "Less than 1 min". */
    data object LessThanOneMinute : RatoDisplay

    /** 1 to 59 minutes. */
    data class Minutes(val minutes: Int) : RatoDisplay

    /** One hour or more; [minutes] is 0 to 59. Never seconds. */
    data class HoursMinutes(val hours: Long, val minutes: Int) : RatoDisplay
}

object RatoDuration {
    /** `max(0, (end - start) / 1000)`: a negative span (clock change) counts as 0 (18.9). Whole seconds, rounded down. */
    fun seconds(startMs: Long, endMs: Long): Long = maxOf(0L, (endMs - startMs) / 1000L)

    /** Floors to whole minutes; below one minute is [RatoDisplay.LessThanOneMinute]. Negative input counts as 0. */
    fun display(seconds: Long): RatoDisplay {
        val total = maxOf(0L, seconds) / 60L
        return when {
            total < 1L -> RatoDisplay.LessThanOneMinute
            total < 60L -> RatoDisplay.Minutes(total.toInt())
            else -> RatoDisplay.HoursMinutes(total / 60L, (total % 60L).toInt())
        }
    }
}

/** How a Rato closes: the stored end, duration and `unclosed` flag. */
data class RatoClosing(val endedAtMs: Long, val durationSeconds: Long, val unclosed: Boolean)

/** The 12-hour automatic close (D32-N9). Pure: no service, no alarm; the app evaluates it when it reads or writes. */
object RatoAutoClose {
    const val CAP_SECONDS: Long = 12L * 60L * 60L
    const val CAP_MS: Long = CAP_SECONDS * 1000L

    /** True when the Rato has been active for 12 h or more. A clock that went backwards never expires it. */
    fun isExpired(startedAtMs: Long, nowMs: Long): Boolean = nowMs - startedAtMs >= CAP_MS

    /** The closing of a Rato that started at [startedAtMs] and ends with [endedBy] at [nowMs]. */
    fun closing(startedAtMs: Long, endedBy: RatoEndedBy, nowMs: Long): RatoClosing =
        if (endedBy == RatoEndedBy.AUTO_CAP) {
            RatoClosing(endedAtMs = startedAtMs + CAP_MS, durationSeconds = CAP_SECONDS, unclosed = true)
        } else {
            RatoClosing(endedAtMs = nowMs, durationSeconds = RatoDuration.seconds(startedAtMs, nowMs), unclosed = false)
        }
}

/** Which Intention a Rato uses (D32-N12). Ids are never reused, so the highest active id is the most recently created. */
object RatoIntentionChoice {
    fun choose(spaceLinkedIntentionId: Long?, intentions: List<IntentionRef>): IntentionRef? {
        val active = intentions.filter { it.active }
        val linked = spaceLinkedIntentionId?.let { id -> active.firstOrNull { it.id == id } }
        return linked ?: active.maxByOrNull { it.id }
    }
}

/** What a registered tag read means for the Rato (design: "Tap policy"). `Ignored` is decided before, by ArrivalDebounce. */
sealed interface TapDecision {
    /** Record the Arrival as today (9.4). [offerRato] shows the two actions on the Arrival card (18.1). */
    data class RecordArrival(val offerRato: Boolean) : TapDecision

    /** End the active Rato with `ended_by = NFC` and record NO Arrival (D32-N13). */
    data object EndRato : TapDecision
}

object RatoTapPolicy {
    /** True when no Rato is active and at least one active Intention exists (D16, 18.1). */
    fun offerPossible(active: ActiveRato?, intentions: List<IntentionRef>): Boolean =
        active == null && intentions.any { it.active }

    /**
     * No active Rato: record the Arrival. The active Rato started at the tapped Space: end it. Another Space or a manual Rato:
     * record the Arrival and keep the Rato, with no offer (D32-N6).
     */
    fun decide(active: ActiveRato?, tappedSpaceId: Long, ratoOfferPossible: Boolean): TapDecision = when {
        active == null -> TapDecision.RecordArrival(offerRato = ratoOfferPossible)
        active.spaceId != null && active.spaceId == tappedSpaceId -> TapDecision.EndRato
        else -> TapDecision.RecordArrival(offerRato = false)
    }
}
