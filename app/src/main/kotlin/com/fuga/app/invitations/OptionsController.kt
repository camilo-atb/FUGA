package com.fuga.app.invitations

import app.fuga.domain.engine.InvitationOptions
import app.fuga.domain.model.IntentionRef
import app.fuga.domain.model.UserResponse
import com.fuga.app.data.repo.IntentionRepository
import com.fuga.app.data.repo.InvitationRepository
import com.fuga.app.data.repo.ResponseCommit
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** What the options screen shows (7.5 to 7.7, 7.15). toString is redacted: states hold Intention text. */
sealed interface OptionsUiState {
    /** No Invitation is open. */
    data object Idle : OptionsUiState

    data object Loading : OptionsUiState

    /** Up to 3 [options] (the offered one first); [others] is the full active list once "Other options" was used, else null. */
    data class Choose(val options: List<IntentionRef>, val others: List<IntentionRef>?) : OptionsUiState {
        override fun toString(): String = "Choose(options=${options.size}, others=${others?.size})"
    }

    /** The Intention was chosen (7.7). */
    data class Accepted(val text: String) : OptionsUiState {
        override fun toString(): String = "Accepted"
    }

    /** "Later" or "Not now" was stored. */
    data class Dismissed(val response: UserResponse) : OptionsUiState

    /** The record already had a response, or does not exist (neutral "This Invitation is closed."). */
    data object Closed : OptionsUiState

    /** No active Intention remained (7.15): stored as closed_no_intention, not a Rejection. */
    data object NoIntention : OptionsUiState

    /** A read or write failed. Nothing was changed; the Person can try again. */
    data object Failed : OptionsUiState
}

/**
 * State holder of the options screen (design "OptionsScreen", 7.5 to 7.7, 7.15, 14.6). A plain class like the other
 * controllers; the container owns one. It never starts anything after a choice: no Space, no Arrival, no app launch.
 *
 * Opening removes the notification (7.5). Leaving the screen with no response keeps the record pending; the
 * reconciliation later closes it as "ignored" (design). While a record is open here it is [openRecordIds], which the
 * container passes to the reconciliation so a screen in use is never closed under the Person's hands.
 */
class OptionsController(
    private val invitations: InvitationRepository,
    private val intentions: IntentionRepository,
    private val responder: InvitationResponder,
    private val notifications: InvitationNotificationControl,
    private val scope: CoroutineScope,
    /** D19: at most 3 alternatives at once. */
    private val maxOptions: Int = MAX_OPTIONS,
) {
    private val ui = MutableStateFlow<OptionsUiState>(OptionsUiState.Idle)
    val state: StateFlow<OptionsUiState> = ui

    @Volatile
    private var openId: Long? = null

    @Volatile
    private var offeredId: Long? = null

    /** The record whose options screen is open, as a set (empty when none). Read by the reconciliation. */
    fun openRecordIds(): Set<Long> = openId?.let { setOf(it) } ?: emptySet()

    /** Opens the options for [recordId] (from the notification). The notification is removed at once. */
    fun open(recordId: Long) {
        openId = recordId
        offeredId = null
        ui.value = OptionsUiState.Loading
        notifications.cancel(recordId)
        scope.launch { load(recordId) }
    }

    private suspend fun load(recordId: Long) {
        try {
            val record = invitations.byId(recordId)
            if (record == null || record.response != null) return finish(recordId, OptionsUiState.Closed)
            offeredId = record.offeredIntentionId
            showChoices(recordId)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (openId == recordId) ui.value = OptionsUiState.Failed
        }
    }

    /** Reads the active Intentions now and shows up to 3, or closes the record as closed_no_intention when none remain (7.15). */
    private suspend fun showChoices(recordId: Long, showAll: Boolean = false) {
        val active = activeIntentions()
        val options = InvitationOptions.select(active, offeredId, maxOptions)
        if (options.isEmpty()) {
            when (responder.respond(recordId, UserResponse.CLOSED_NO_INTENTION)) {
                ResponseCommit.Applied -> finish(recordId, OptionsUiState.NoIntention)
                else -> finish(recordId, OptionsUiState.Closed)
            }
            return
        }
        if (openId == recordId) {
            ui.value = OptionsUiState.Choose(options, if (showAll) InvitationOptions.select(active, offeredId, Int.MAX_VALUE) else null)
        }
    }

    private suspend fun activeIntentions(): List<IntentionRef> =
        intentions.observeAll().first().map { IntentionRef(it.id, it.text, it.isActive) }.filter { it.active }

    /** "Other options" (7.6): every active Intention, the offered one first. */
    fun showOtherOptions() {
        val id = openId ?: return
        if (ui.value !is OptionsUiState.Choose) return
        scope.launch {
            try {
                showChoices(id, showAll = true)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                if (openId == id) ui.value = OptionsUiState.Failed
            }
        }
    }

    /** The Person chose [intentionId]. If it is no longer active, the list is refreshed instead of storing a stale choice (7.15). */
    fun choose(intentionId: Long) {
        val id = openId ?: return
        if (ui.value !is OptionsUiState.Choose) return
        scope.launch {
            try {
                val chosen = activeIntentions().firstOrNull { it.id == intentionId }
                if (chosen == null) return@launch showChoices(id, showAll = (ui.value as? OptionsUiState.Choose)?.others != null)
                when (responder.respond(id, UserResponse.ACCEPTED, chosen.id)) {
                    ResponseCommit.Applied -> finish(id, OptionsUiState.Accepted(chosen.text))
                    else -> finish(id, OptionsUiState.Closed)
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                if (openId == id) ui.value = OptionsUiState.Failed
            }
        }
    }

    /** "Later": a fixed 60-minute Pause, not a Rejection (7.9). */
    fun later() = dismiss(UserResponse.LATER)

    /** "Not now": a Rejection, always available and valid (7.10). */
    fun notNow() = dismiss(UserResponse.NOT_NOW)

    private fun dismiss(response: UserResponse) {
        val id = openId ?: return
        val current = ui.value
        if (current !is OptionsUiState.Choose && current !is OptionsUiState.Failed) return
        scope.launch {
            try {
                when (responder.respond(id, response)) {
                    ResponseCommit.Applied -> finish(id, OptionsUiState.Dismissed(response))
                    else -> finish(id, OptionsUiState.Closed)
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                if (openId == id) ui.value = OptionsUiState.Failed
            }
        }
    }

    /** Retry after [OptionsUiState.Failed]: reads the record again. */
    fun retry() {
        val id = openId ?: return
        if (ui.value !is OptionsUiState.Failed) return
        ui.value = OptionsUiState.Loading
        scope.launch { load(id) }
    }

    private fun finish(recordId: Long, result: OptionsUiState) {
        if (openId == recordId) {
            ui.value = result
            // The record has an outcome: it no longer needs protection from the reconciliation.
            openId = null
        }
    }

    /** The screen is left (Close, navigation away). A record without a response stays pending for the reconciliation. */
    fun leave() {
        openId = null
        offeredId = null
        ui.update { OptionsUiState.Idle }
    }

    companion object {
        const val MAX_OPTIONS = 3
    }
}
