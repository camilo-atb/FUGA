package com.fuga.app.spaces

import app.fuga.domain.model.Clock
import app.fuga.domain.nfc.ArrivalDebounce
import app.fuga.domain.rato.Rato
import app.fuga.domain.rato.TapDecision
import com.fuga.app.data.repo.ArrivalCommit
import com.fuga.app.data.repo.ArrivalRepository
import com.fuga.app.rato.RatoTapPort
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.withContext

/** What happened to a Recognized read. */
sealed interface ArrivalResult {
    /** The Arrival was saved. */
    data object Recorded : ArrivalResult

    /**
     * The Arrival was saved and a Rato can be offered (D32-N2, 18.1): there is an active Intention and no active Rato. The
     * Arrival is already stored; the offer changes nothing about it. [demo] is the flag stored with the Arrival.
     */
    data class RecordedWithOffer(val arrivalId: Long, val spaceId: Long, val demo: Boolean) : ArrivalResult

    /** The tag of the Space where the active Rato started ended it (D32-N13). No Arrival was written. */
    data class RatoEnded(val rato: Rato) : ArrivalResult

    /** The same touch was already recorded a moment ago (same Space inside the debounce window). Nothing was written. */
    data object RepeatedTouch : ArrivalResult

    /** The repeat of a touch that ended a Rato: nothing starts, nothing ends, and no Arrival is claimed (18.17). */
    data object RepeatedAfterRatoEnd : ArrivalResult

    /** The Space was deleted between the read and the write. Nothing was written. */
    data object SpaceMissing : ArrivalResult

    /** The write failed; nothing was stored and the next touch is recorded. */
    data object NotSaved : ArrivalResult
}

/**
 * Records one Arrival for a Recognized read (9.4, 9.17): the time is the injected [clock] wall time, the demo flag is read
 * now, the link to an Invitation is decided by the repository (DD3). The debounce uses the monotonic time, so a wall clock
 * that goes backwards cannot make one touch count twice. Nothing here logs a Space, a name, a token or a hash.
 *
 * With a [rato] port (D32): after the debounce, the tap policy decides. The tag of the Space where the active Rato started
 * ends it and records no Arrival (D32-N13); any other case records the Arrival as before and says whether a Rato can be
 * offered. A failure of the Rato side never stops the Arrival (the existing flow stays intact, item 18.2).
 */
class ArrivalRecorder(
    private val arrivals: ArrivalRepository,
    private val clock: Clock,
    private val demo: () -> Boolean,
    private val debounce: ArrivalDebounce,
    private val rato: RatoTapPort? = null,
) {
    /** The Space whose last admitted touch ended a Rato: its repeat inside the window is not an Arrival. */
    private var lastEndedSpaceId: Long? = null

    suspend fun record(spaceId: Long): ArrivalResult {
        if (!debounce.admit(spaceId, clock.elapsedRealtimeMs())) {
            return if (lastEndedSpaceId == spaceId) ArrivalResult.RepeatedAfterRatoEnd else ArrivalResult.RepeatedTouch
        }
        return try {
            // Once a touch is admitted its write is not cancelled by a newer tag arriving: the arrival is not lost.
            withContext(NonCancellable) {
                val decision = decide(spaceId)
                if (decision is TapDecision.EndRato) {
                    val ended = endByTag()
                    if (ended != null) {
                        lastEndedSpaceId = spaceId
                        return@withContext ArrivalResult.RatoEnded(ended)
                    }
                    // Nothing was ended (it closed by itself or could not be read): the touch is an Arrival as today.
                }
                val offer = (decision as? TapDecision.RecordArrival)?.offerRato == true
                val isDemo = demo()
                when (val commit = arrivals.record(spaceId, clock.nowWallMs(), isDemo)) {
                    is ArrivalCommit.Recorded -> {
                        lastEndedSpaceId = null
                        if (offer) ArrivalResult.RecordedWithOffer(commit.id, spaceId, isDemo) else ArrivalResult.Recorded
                    }
                    ArrivalCommit.SpaceMissing -> {
                        debounce.release(spaceId)
                        ArrivalResult.SpaceMissing
                    }
                }
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            debounce.release(spaceId)
            ArrivalResult.NotSaved
        }
    }

    private suspend fun decide(spaceId: Long): TapDecision {
        val port = rato ?: return TapDecision.RecordArrival(offerRato = false)
        return try {
            port.decide(spaceId)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            TapDecision.RecordArrival(offerRato = false)
        }
    }

    private suspend fun endByTag(): Rato? = try {
        rato?.endByTag()
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        null
    }
}
