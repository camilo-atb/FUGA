package com.fuga.app.rato

import app.fuga.domain.model.Clock
import app.fuga.domain.model.DomainDefaults
import app.fuga.domain.model.IntentionRef
import app.fuga.domain.rato.EndRato
import app.fuga.domain.rato.EndRatoResult
import app.fuga.domain.rato.ObserveActiveRato
import app.fuga.domain.rato.Rato
import app.fuga.domain.rato.RatoEndedBy
import app.fuga.domain.rato.RatoIntentionChoice
import app.fuga.domain.rato.RatoStartedBy
import app.fuga.domain.rato.RatoStore
import app.fuga.domain.rato.RatoTapPolicy
import app.fuga.domain.rato.StartRato
import app.fuga.domain.rato.StartRatoRequest
import app.fuga.domain.rato.StartRatoResult
import app.fuga.domain.rato.TapDecision
import com.fuga.app.data.repo.IntentionRepository
import com.fuga.app.data.repo.SpaceRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

/** What the tag read means for the Rato, asked by the Arrival recorder after the debounce (D32, tasks 20.6). */
interface RatoTapPort {
    /** Applies the 12-hour close, then the tap policy (D32-N6, N13). A failure is the caller's to absorb. */
    suspend fun decide(spaceId: Long): TapDecision

    /** Ends the active Rato with `ended_by = NFC` and records NO Arrival (D32-N13). Null when there was nothing to end. */
    suspend fun endByTag(): Rato?
}

sealed interface RatoStartResult {
    data class Started(val rato: Rato) : RatoStartResult
    data object AlreadyActive : RatoStartResult

    /** No active Intention: no Rato is offered or started (D16). */
    data object NoIntention : RatoStartResult
    data object Failed : RatoStartResult
}

/** The short, non-blocking message of a start or an end (about 3 s, polite live region, no button). Never praise. */
sealed interface RatoNotice {
    data object Started : RatoNotice

    /** [rato] is closed. An `unclosed` one is shown as "Unfinished stay": the 12 hours are never shown as time spent. */
    data class Ended(val rato: Rato) : RatoNotice
    data object StartFailed : RatoNotice
}

/**
 * Starts and ends the Rato (D32, requirement 18, tasks 20.6 to 20.8). Room is the single source of truth: [active] is only a
 * copy refreshed after every write and on [refresh], never the owner of the state, so closing the app or losing the process
 * changes nothing (18.7). The Intention text and Space name are copied at the start (D32-N14) and never logged.
 */
class RatoController(
    private val store: RatoStore,
    private val intentions: IntentionRepository,
    private val spaces: SpaceRepository,
    private val clock: Clock,
    private val demo: () -> Boolean,
    private val scope: CoroutineScope,
    /** How long the start or end message stays. Injected; the default is the Arrival card time (about 3 s). */
    private val noticeMs: Long = DomainDefaults.ARRIVAL_MESSAGE_MS,
) : RatoTapPort {
    private val activeState = MutableStateFlow<Rato?>(null)
    private val noticeState = MutableStateFlow<RatoNotice?>(null)
    private var noticeJob: Job? = null

    /** The active Rato as last read, or null. Call [refresh] when the screen opens. */
    val active: StateFlow<Rato?> = activeState

    val notice: StateFlow<RatoNotice?> = noticeState

    /** Applies the 12-hour close and reads the active Rato. A read error keeps what was shown. */
    suspend fun refresh() {
        try {
            activeState.value = ObserveActiveRato(store, clock).current()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            // Unreadable: nothing is claimed and nothing changes.
        }
    }

    fun refreshAsync() {
        scope.launch { refresh() }
    }

    fun dismissNotice() {
        noticeJob?.cancel()
        noticeState.value = null
    }

    // ------------------------------------------------------------------ the tag

    override suspend fun decide(spaceId: Long): TapDecision {
        store.closeExpired(clock.nowWallMs())
        val activeRato = store.active()?.toActive()
        val offer = RatoTapPolicy.offerPossible(activeRato, activeIntentions())
        return RatoTapPolicy.decide(activeRato, spaceId, offer)
    }

    override suspend fun endByTag(): Rato? = end(RatoEndedBy.NFC)

    // ------------------------------------------------------------------ start

    /** Starts from an Arrival that was just recorded. The Intention is the Space's linked one, else the newest active (D32-N12). */
    suspend fun startFromArrival(arrivalId: Long, spaceId: Long, arrivalDemo: Boolean): RatoStartResult = guarded {
        val refs = activeIntentions()
        val space = spaces.observeAll().first().firstOrNull { it.id == spaceId }
        val intention = RatoIntentionChoice.choose(space?.intentionId, refs) ?: return@guarded RatoStartResult.NoIntention
        begin(
            StartRatoRequest(
                startedBy = RatoStartedBy.NFC,
                intentionId = intention.id,
                intentionText = intention.text,
                spaceId = space?.id,
                spaceName = space?.name,
                arrivalId = arrivalId,
                demo = arrivalDemo,
            ),
        )
    }

    /** Starts by hand from Home: no Space. [intentionId] null takes the newest active Intention. The Demo flag is the mode in effect. */
    suspend fun startManual(intentionId: Long? = null): RatoStartResult = guarded {
        val refs = activeIntentions()
        val chosen = if (intentionId != null) refs.firstOrNull { it.id == intentionId } else RatoIntentionChoice.choose(null, refs)
        val intention = chosen ?: return@guarded RatoStartResult.NoIntention
        begin(
            StartRatoRequest(
                startedBy = RatoStartedBy.MANUAL,
                intentionId = intention.id,
                intentionText = intention.text,
                demo = demo(),
            ),
        )
    }

    private suspend fun begin(request: StartRatoRequest): RatoStartResult = when (val result = StartRato(store, clock)(request)) {
        is StartRatoResult.Started -> {
            activeState.value = result.rato
            show(RatoNotice.Started)
            RatoStartResult.Started(result.rato)
        }
        is StartRatoResult.AlreadyActive -> {
            activeState.value = result.active
            RatoStartResult.AlreadyActive
        }
    }

    private suspend fun guarded(block: suspend () -> RatoStartResult): RatoStartResult = try {
        block()
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        show(RatoNotice.StartFailed)
        RatoStartResult.Failed
    }

    // ------------------------------------------------------------------ end

    /** Ends with the button. Works with NFC off. Null when no Rato was active (a repeated press). */
    suspend fun endManual(): Rato? = end(RatoEndedBy.MANUAL)

    private suspend fun end(by: RatoEndedBy): Rato? {
        val ended: Rato? = try {
            // A Rato forgotten for 12 h or more is closed by the cap first: it is shown as "unfinished", never as 12 h spent.
            val expired = store.closeExpired(clock.nowWallMs()).firstOrNull()
            expired ?: (EndRato(store, clock)(by) as? EndRatoResult.Ended)?.rato
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            refresh()
            return null
        }
        if (ended == null) {
            refresh()
            return null
        }
        activeState.value = null
        show(RatoNotice.Ended(ended))
        return ended
    }

    private fun show(notice: RatoNotice) {
        noticeJob?.cancel()
        noticeState.value = notice
        noticeJob = scope.launch {
            delay(noticeMs)
            if (noticeState.value == notice) noticeState.value = null
        }
    }

    private suspend fun activeIntentions(): List<IntentionRef> =
        intentions.observeAll().first().filter { it.isActive }.map { it.toRef() }
}
