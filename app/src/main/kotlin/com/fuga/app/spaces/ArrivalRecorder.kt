package com.fuga.app.spaces

import app.fuga.domain.model.Clock
import app.fuga.domain.nfc.ArrivalDebounce
import com.fuga.app.data.repo.ArrivalCommit
import com.fuga.app.data.repo.ArrivalRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.withContext

/** What happened to a Recognized read. */
sealed interface ArrivalResult {
    /** The Arrival was saved. */
    data object Recorded : ArrivalResult

    /** The same touch was already recorded a moment ago (same Space inside the debounce window). Nothing was written. */
    data object RepeatedTouch : ArrivalResult

    /** The Space was deleted between the read and the write. Nothing was written. */
    data object SpaceMissing : ArrivalResult

    /** The write failed; nothing was stored and the next touch is recorded. */
    data object NotSaved : ArrivalResult
}

/**
 * Records one Arrival for a Recognized read (9.4, 9.17): the time is the injected [clock] wall time, the demo flag is read
 * now, the link to an Invitation is decided by the repository (DD3). The debounce uses the monotonic time, so a wall clock
 * that goes backwards cannot make one touch count twice. Nothing here logs a Space, a name, a token or a hash.
 */
class ArrivalRecorder(
    private val arrivals: ArrivalRepository,
    private val clock: Clock,
    private val demo: () -> Boolean,
    private val debounce: ArrivalDebounce,
) {
    suspend fun record(spaceId: Long): ArrivalResult {
        if (!debounce.admit(spaceId, clock.elapsedRealtimeMs())) return ArrivalResult.RepeatedTouch
        return try {
            // Once a touch is admitted its write is not cancelled by a newer tag arriving: the arrival is not lost.
            val commit = withContext(NonCancellable) { arrivals.record(spaceId, clock.nowWallMs(), demo()) }
            when (commit) {
                is ArrivalCommit.Recorded -> ArrivalResult.Recorded
                ArrivalCommit.SpaceMissing -> {
                    debounce.release(spaceId)
                    ArrivalResult.SpaceMissing
                }
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            debounce.release(spaceId)
            ArrivalResult.NotSaved
        }
    }
}
