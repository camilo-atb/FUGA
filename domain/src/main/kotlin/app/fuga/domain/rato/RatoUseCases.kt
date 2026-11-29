package app.fuga.domain.rato

import app.fuga.domain.model.Clock

sealed interface RatoStartOutcome {
    data class Started(val rato: Rato) : RatoStartOutcome

    /** Another Rato is active: nothing was written (18.3). */
    data class AlreadyActive(val active: Rato) : RatoStartOutcome
}

/**
 * Persistence port of the Rato. Every function is one atomic operation (a Room transaction in `:app`). The store applies
 * [RatoAutoClose.closing] when it closes a row, so the duration and the `unclosed` flag are computed in one place.
 */
interface RatoStore {
    /** Writes [draft] only when no Rato is active, in the same transaction as the check (one active Rato, 18.3). */
    suspend fun startIfNoneActive(draft: RatoDraft): RatoStartOutcome

    /** Closes the active Rato with [endedBy] at [nowMs]. Null when none is active. */
    suspend fun endActive(endedBy: RatoEndedBy, nowMs: Long): Rato?

    /** Closes with [RatoEndedBy.AUTO_CAP] every active Rato that has been active for 12 h or more at [nowMs]. */
    suspend fun closeExpired(nowMs: Long): List<Rato>

    suspend fun active(): Rato?
}

sealed interface StartRatoResult {
    data class Started(val rato: Rato) : StartRatoResult
    data class AlreadyActive(val active: Rato) : StartRatoResult
}

/** The request of [StartRato]. The caller already applied [RatoIntentionChoice] and copied the names (D32-N12, D32-N14). */
data class StartRatoRequest(
    val startedBy: RatoStartedBy,
    val intentionId: Long?,
    val intentionText: String,
    val spaceId: Long? = null,
    val spaceName: String? = null,
    val arrivalId: Long? = null,
    /** The Demo flag of the Arrival that started it; for a manual start, the Demo_Mode in effect (D32-N15). */
    val demo: Boolean = false,
) {
    override fun toString(): String = "StartRatoRequest(startedBy=$startedBy, demo=$demo)"
}

/** Starts a Rato. Closes expired Ratos first, so a forgotten Rato never blocks a new one for ever (D32-N9). */
class StartRato(private val store: RatoStore, private val clock: Clock) {
    suspend operator fun invoke(request: StartRatoRequest): StartRatoResult {
        val now = clock.nowWallMs()
        store.closeExpired(now)
        val draft = RatoDraft(
            startedAtMs = now,
            startedBy = request.startedBy,
            intentionId = request.intentionId,
            intentionTextSnapshot = request.intentionText,
            spaceId = request.spaceId,
            spaceNameSnapshot = request.spaceName,
            arrivalId = request.arrivalId,
            demo = request.demo,
        )
        return when (val outcome = store.startIfNoneActive(draft)) {
            is RatoStartOutcome.Started -> StartRatoResult.Started(outcome.rato)
            is RatoStartOutcome.AlreadyActive -> StartRatoResult.AlreadyActive(outcome.active)
        }
    }
}

sealed interface EndRatoResult {
    data class Ended(val rato: Rato) : EndRatoResult
    data object NoActive : EndRatoResult
}

/** Ends the active Rato by hand or by tag. An automatic close is not requested here: it is evaluated by the store. */
class EndRato(private val store: RatoStore, private val clock: Clock) {
    suspend operator fun invoke(endedBy: RatoEndedBy): EndRatoResult {
        require(endedBy != RatoEndedBy.AUTO_CAP) { "AUTO_CAP is applied by closeExpired, not requested" }
        val now = clock.nowWallMs()
        store.closeExpired(now)
        val ended = store.endActive(endedBy, now) ?: return EndRatoResult.NoActive
        return EndRatoResult.Ended(ended)
    }
}

/** Reads the active Rato after applying the 12-hour close. The app turns it into a Flow over the same source of truth. */
class ObserveActiveRato(private val store: RatoStore, private val clock: Clock) {
    suspend fun current(): Rato? {
        store.closeExpired(clock.nowWallMs())
        return store.active()
    }
}
