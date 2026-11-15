package com.fuga.app.spaces

import android.content.Context
import androidx.annotation.StringRes
import app.fuga.domain.spaces.SpaceRejection
import com.fuga.app.R
import com.fuga.app.data.repo.IntentionRepository
import com.fuga.app.data.repo.SpaceRepository
import com.fuga.app.platform.nfc.NfcAvailability
import com.fuga.app.platform.nfc.NfcSpaceManager
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** One Space of the list. [intentionText] is the linked Intention, or null when none is linked. */
data class SpaceRow(val id: Long, val name: String, val intentionText: String?) {
    // Space names and Intention texts are never logged.
    override fun toString(): String = "SpaceRow(id=$id, linked=${intentionText != null})"
}

/** A user-visible message as a string resource and its format arguments (no literal text in code). */
data class SpaceMessage(@StringRes val resId: Int, val args: List<Any> = emptyList())

/**
 * The message for a refused Space write. Only the limit has one for now; the register UI (F2) adds the others.
 * Null means "no message defined here yet".
 */
fun spaceRejectionMessage(reason: SpaceRejection): SpaceMessage? = when (reason) {
    is SpaceRejection.LimitReached -> SpaceMessage(R.string.spaces_limit_reached, listOf(reason.max))
    else -> null
}

sealed interface SpacesLoad {
    data object Loading : SpacesLoad
    data object Failed : SpacesLoad
    data class Ready(val spaces: List<SpaceRow>) : SpacesLoad
}

data class SpacesUiState(
    val load: SpacesLoad = SpacesLoad.Loading,
    val nfc: NfcAvailability = NfcAvailability.NoHardware,
    /** The system NFC settings could not be opened (9.9). */
    val settingsNotOpened: Boolean = false,
)

/**
 * State holder of the Spaces screen (tasks 9.4, F1). Plain class like the other controllers (DD4). F1 only shows the
 * NFC state and the stored Spaces; registering and editing arrive with F2 and F3, so nothing here writes a Space.
 */
class SpacesController(
    private val spaces: SpaceRepository,
    private val intentions: IntentionRepository,
    private val nfc: NfcSpaceManager,
    private val scope: CoroutineScope,
) {
    private val ui = MutableStateFlow(SpacesUiState(nfc = nfc.availability.value))
    val state: StateFlow<SpacesUiState> = ui
    private var loading: Job? = null
    private var following: Job? = null

    /** (Re)reads the stored Spaces and starts following them, the Intentions and the NFC state. */
    fun load() {
        loading?.cancel()
        following?.cancel()
        nfc.refresh()
        ui.update { it.copy(load = SpacesLoad.Loading, nfc = nfc.availability.value) }
        following = scope.launch { nfc.availability.collect { value -> ui.update { it.copy(nfc = value) } } }
        loading = scope.launch {
            try {
                combine(spaces.observeAll(), intentions.observeAll()) { stored, all ->
                    val texts = all.associate { it.id to it.text }
                    SpacesLoad.Ready(stored.map { SpaceRow(it.id, it.name, it.intentionId?.let(texts::get)) })
                }.collect { ready -> ui.update { it.copy(load = ready) } }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                ui.update { it.copy(load = SpacesLoad.Failed) }
            }
        }
    }

    fun openNfcSettings(context: Context) {
        val opened = nfc.openNfcSettings(context)
        ui.update { it.copy(settingsNotOpened = !opened) }
    }

    fun clearNotice() {
        ui.update { it.copy(settingsNotOpened = false) }
    }
}
