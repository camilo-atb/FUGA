package com.fuga.app.spaces

import android.content.Context
import androidx.annotation.StringRes
import app.fuga.domain.intentions.Intention
import app.fuga.domain.model.DomainDefaults
import app.fuga.domain.nfc.BeginResult
import app.fuga.domain.nfc.FreshRead
import app.fuga.domain.nfc.ReadOutcome
import app.fuga.domain.nfc.ReadOutcomeClassifier
import app.fuga.domain.nfc.TagRead
import app.fuga.domain.nfc.TagReadClassifier
import app.fuga.domain.nfc.RegistrationContext
import app.fuga.domain.nfc.RegistrationFailure
import app.fuga.domain.nfc.RegistrationState
import app.fuga.domain.nfc.RegistrationStep
import app.fuga.domain.nfc.SpaceRegistration
import app.fuga.domain.nfc.TagContent
import app.fuga.domain.nfc.WriteOutcome
import app.fuga.domain.spaces.Space
import app.fuga.domain.spaces.SpaceRejection
import app.fuga.domain.spaces.SpaceRules
import app.fuga.domain.spaces.SpaceWriteResult
import app.fuga.domain.validation.TextProblem
import com.fuga.app.R
import com.fuga.app.data.repo.IntentionRepository
import com.fuga.app.data.repo.SpaceRepository
import com.fuga.app.platform.nfc.ExistingTag
import com.fuga.app.platform.nfc.NfcAvailability
import com.fuga.app.platform.nfc.NfcSpaceManager
import com.fuga.app.platform.nfc.TagHandle
import com.fuga.app.platform.nfc.TagIo
import com.fuga.app.platform.nfc.TagListener
import com.fuga.app.rato.RatoController
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** One Space of the list. [intentionText] is the linked Intention, or null when none is linked. */
data class SpaceRow(val id: Long, val name: String, val intentionText: String?, val intentionId: Long? = null) {
    // Space names and Intention texts are never logged.
    override fun toString(): String = "SpaceRow(id=$id, linked=${intentionText != null})"
}

/** A user-visible message as a string resource and its format arguments (no literal text in code). */
data class SpaceMessage(@StringRes val resId: Int, val args: List<Any> = emptyList())

/**
 * The message for a refused Space write. Null means "no message defined" (a case the Person cannot act on: the caller
 * then says the Space was not saved).
 */
fun spaceRejectionMessage(
    reason: SpaceRejection,
    nameMaxGraphemes: Int = DomainDefaults.SPACE_NAME_MAX_GRAPHEMES,
): SpaceMessage? = when (reason) {
    is SpaceRejection.LimitReached -> SpaceMessage(R.string.spaces_limit_reached, listOf(reason.max))
    SpaceRejection.IntentionAlreadyLinked -> SpaceMessage(R.string.spaces_intention_linked)
    SpaceRejection.IntentionNotActive, SpaceRejection.IntentionNotFound -> SpaceMessage(R.string.spaces_intention_inactive)
    is SpaceRejection.InvalidName ->
        if (reason.problem == TextProblem.EMPTY) SpaceMessage(R.string.spaces_name_required)
        else SpaceMessage(R.string.spaces_name_too_long, listOf(nameMaxGraphemes))
    SpaceRejection.DuplicateTag -> SpaceMessage(R.string.spaces_already_registered)
    SpaceRejection.InvalidTokenHash, SpaceRejection.NotFound -> null
}

sealed interface SpacesLoad {
    data object Loading : SpacesLoad
    data object Failed : SpacesLoad
    data class Ready(val spaces: List<SpaceRow>) : SpacesLoad
}

/** An active Intention that has no Space yet: a choice of the picker. The text is never logged. */
data class IntentionOption(val id: Long, val text: String) {
    override fun toString(): String = "IntentionOption(id=$id)"
}

/** A problem with the request. [onNameField] is true when it belongs to the name field (error semantics there). */
data class FormError(val message: SpaceMessage, val onNameField: Boolean)

/** The registration form (name and chosen Intention). The typed name is never logged. */
data class RegisterForm(val name: String = "", val intentionId: Long? = null, val error: FormError? = null) {
    override fun toString(): String = "RegisterForm(intentionId=$intentionId, error=${error != null})"
}

enum class OutcomeAction { NONE, RETRY, TRY_ANOTHER }

/** What the registration shows now. */
sealed interface RegistrationUi {
    data object None : RegistrationUi

    /** Waiting for a tag. [holdStill] is the weak-read hint; the wait goes on. */
    data class Waiting(val name: String, val holdStill: Boolean) : RegistrationUi {
        override fun toString(): String = "Waiting(holdStill=$holdStill)"
    }

    data class Writing(val name: String) : RegistrationUi {
        override fun toString(): String = "Writing"
    }

    /** An ended attempt. Shown politely; [action] is the one thing the Person may do next, besides closing. */
    data class Outcome(val message: SpaceMessage, val action: OutcomeAction) : RegistrationUi
}

/** The Arrival a Rato may start from. The Space name is shown as in the card text and never logged. */
data class RatoOffer(val arrivalId: Long, val spaceId: Long, val demo: Boolean) {
    override fun toString(): String = "RatoOffer(arrivalId=$arrivalId)"
}

/** The one edit open at a time (F3). Names are never logged. */
sealed interface SpaceEdit {
    val spaceId: Long

    /** The rename field. [error] is a refusal or a failed write; the typed [name] stays. */
    data class Rename(override val spaceId: Long, val name: String, val error: FormError? = null) : SpaceEdit {
        override fun toString(): String = "Rename(error=${error != null})"
    }

    /** The Intention picker. Choosing an option writes at once; [error] is a refusal or a failed write. */
    data class Relink(override val spaceId: Long, val error: SpaceMessage? = null) : SpaceEdit

    /** The delete confirmation. */
    data class ConfirmDelete(override val spaceId: Long) : SpaceEdit
}

data class SpacesUiState(
    val load: SpacesLoad = SpacesLoad.Loading,
    /** The open edit of a Space, if any. */
    val edit: SpaceEdit? = null,
    /** Result of the last edit (renamed, linked, removed, deleted, not completed). Shown in a polite live region. */
    val notice: SpaceMessage? = null,
    /**
     * The Space [notice] is about, so it is shown inside that Space's card (renamed, linked, removed). Null for a notice
     * about a Space that no longer exists (deleted, not completed): it is shown where the list starts.
     */
    val noticeSpaceId: Long? = null,
    /** The register action was pressed with the maximum of Spaces reached. Nothing was opened or written. */
    val limitMessage: SpaceMessage? = null,
    /** What the last tag read outside a registration was (F3), when no Arrival was recorded. No write to the tag. */
    val readResult: SpaceMessage? = null,
    /**
     * The neutral confirmation of a Recognized read: the arrival at the Space was noted (9.4). Shown for a short time in a
     * polite live region, never a notification, never blocking. It says nothing about any activity (9.17).
     */
    val arrivalNotice: SpaceMessage? = null,
    /**
     * A Rato can be offered for the Arrival just noted (D32-N2). While it is not null the card shows two actions of the same
     * weight and does NOT close by itself. It closes on a choice, on a newer read, or when the screen is left (no Rato then).
     */
    val ratoOffer: RatoOffer? = null,
    val nfc: NfcAvailability = NfcAvailability.NoHardware,
    /** The system NFC settings could not be opened (9.9). */
    val settingsNotOpened: Boolean = false,
    /** Active Intentions without a Space, in creation order: the picker of the form. */
    val options: List<IntentionOption> = emptyList(),
    /** Not null while the form is open. */
    val form: RegisterForm? = null,
    val registration: RegistrationUi = RegistrationUi.None,
)

/**
 * State holder of the Spaces screen (tasks 9.4, F1, F2). Plain class like the other controllers (DD4).
 *
 * Registration (F2): the form is validated by the domain [SpaceRegistration] before anything waits; the reader is on
 * exactly while the screen is visible ([NfcSpaceManager.setReaderWanted]), whatever the machine state. A tag event
 * arrives on a binder thread, is handed to [scope], and is processed by one coroutine: the machine itself ignores a
 * second tag while one is being processed. NFC I/O runs on [io]. Only a verified write leads to a stored Space, and only
 * the SHA-256 is stored. Nothing here logs a name, an Intention text, a token or a hash.
 */
class SpacesController(
    private val spaces: SpaceRepository,
    private val intentions: IntentionRepository,
    private val nfc: NfcSpaceManager,
    private val scope: CoroutineScope,
    private val registration: SpaceRegistration,
    private val tagIo: TagIo,
    private val arrivals: ArrivalRecorder,
    val rules: SpaceRules = SpaceRules(),
    private val io: CoroutineDispatcher = Dispatchers.IO,
    /** How long the "arrival noted" message stays (9.4: about 2 s). Injected; the default comes from the domain defaults. */
    private val arrivalNoticeMs: Long = DomainDefaults.ARRIVAL_MESSAGE_MS,
    /** Called once per saved Arrival (never for a repeated touch or any error). */
    private val feedback: ArrivalFeedback = ArrivalFeedback.None,
    /** Starts the Rato from the offer on the Arrival card (D32-N2). Null: no offer is ever shown. */
    private val rato: RatoController? = null,
) {
    private val ui = MutableStateFlow(SpacesUiState(nfc = nfc.availability.value))
    val state: StateFlow<SpacesUiState> = ui
    private var loading: Job? = null
    private var following: Job? = null
    private var timer: Job? = null
    private var screenVisible = false
    private var launchRead: Job? = null
    private var noticeJob: Job? = null

    /** Compositions of the Spaces screen alive now. Two exist for a moment when a second Activity instance is created. */
    private var screensShown = 0
    private val tagReads = TagReadClassifier()
    private val readOutcomes = ReadOutcomeClassifier()

    /** Name (trimmed) and Intention of the last started request, for Retry and Try another tag. */
    private var lastRequest: Pair<String, Long?>? = null

    init {
        nfc.setTagListener(TagListener { handle -> scope.launch { handleTag(handle) } })
    }

    /** (Re)reads the stored Spaces and starts following them, the Intentions and the NFC state. */
    fun load() {
        loading?.cancel()
        following?.cancel()
        nfc.refresh()
        ui.update { it.copy(load = SpacesLoad.Loading, nfc = nfc.availability.value) }
        following = scope.launch {
            nfc.availability.collect { value ->
                ui.update { it.copy(nfc = value) }
                if (value != NfcAvailability.Available) {
                    registration.onNfcOff()
                    publish()
                }
            }
        }
        loading = scope.launch {
            try {
                combine(spaces.observeAll(), intentions.observeAll()) { stored, all ->
                    val texts = all.associate { it.id to it.text }
                    val linked = stored.mapNotNull { it.intentionId }.toSet()
                    val rows = stored.map { SpaceRow(it.id, it.name, it.intentionId?.let(texts::get), it.intentionId) }
                    rows to all.filter { it.isActive && it.id !in linked }.map { IntentionOption(it.id, it.text) }
                }.collect { (rows, options) -> ui.update { it.copy(load = SpacesLoad.Ready(rows), options = options) } }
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

    // ------------------------------------------------------------------ screen lifecycle

    /** The Spaces screen is visible. Reader mode may start if a registration waits. */
    fun onScreenShown() {
        screensShown++
        screenVisible = true
        syncReader()
    }

    /**
     * The Spaces screen is left. A waiting registration is cancelled (nothing was written), the reader is switched off
     * and the form and any outcome are cleared. A tag that is being written is not interrupted.
     *
     * Two guards for a second Activity instance (F3 field finding): while another composition of the screen is still
     * shown nothing changes, and [activityGoingAway] (the disposal comes from an Activity being destroyed) keeps the
     * tag read result, which belongs to the container and may already be meant for the instance in front.
     */
    fun onScreenHidden(activityGoingAway: Boolean = false) {
        if (screensShown > 0) screensShown--
        if (screensShown > 0) return
        screenVisible = false
        registration.cancel()
        registration.dismiss()
        if (!activityGoingAway) noticeJob?.cancel()
        ui.update {
            it.copy(
                form = null,
                edit = null,
                notice = null,
                noticeSpaceId = null,
                limitMessage = null,
                readResult = if (activityGoingAway) it.readResult else null,
                arrivalNotice = if (activityGoingAway) it.arrivalNotice else null,
                // Leaving the screen closes the offer and starts nothing; the Arrival stays recorded.
                ratoOffer = if (activityGoingAway) it.ratoOffer else null,
            )
        }
        publish()
    }

    // ------------------------------------------------------------------ form

    /**
     * Opens the form. Only when NFC is on; otherwise the screen shows the off notice and the settings action. With the
     * maximum of Spaces reached the form is not opened: the limit message is shown and nothing waits or is written (9.3).
     */
    fun startRegistering() {
        if (nfc.availability.value != NfcAvailability.Available) return
        val count = (ui.value.load as? SpacesLoad.Ready)?.spaces?.size
        val refusal = count?.let { rules.checkLimit(it) }
        if (refusal != null) {
            ui.update { it.copy(limitMessage = spaceRejectionMessage(refusal, rules.nameMaxGraphemes), readResult = null) }
            return
        }
        registration.dismiss()
        ui.update { it.copy(form = RegisterForm(), limitMessage = null, readResult = null, notice = null) }
        publish()
    }

    // ------------------------------------------------------------------ editing (F3). Never touches a tag.

    private fun rowOf(id: Long): SpaceRow? = (ui.value.load as? SpacesLoad.Ready)?.spaces?.firstOrNull { it.id == id }

    fun startRename(id: Long) {
        val row = rowOf(id) ?: return
        ui.update { it.copy(edit = SpaceEdit.Rename(id, row.name), notice = null) }
    }

    fun onRenameChange(text: String) {
        ui.update { s -> (s.edit as? SpaceEdit.Rename)?.let { s.copy(edit = it.copy(name = text, error = null)) } ?: s }
    }

    /** Saves the name. The hash is kept; a refusal or a failed write keeps the previous name and the typed text. */
    fun saveRename() {
        val edit = ui.value.edit as? SpaceEdit.Rename ?: return
        scope.launch {
            when (val result = spaces.rename(edit.spaceId, edit.name)) {
                SpaceWriteResult.Saved -> ui.update {
                    it.copy(edit = null, notice = SpaceMessage(R.string.spaces_renamed), noticeSpaceId = edit.spaceId)
                }
                is SpaceWriteResult.Rejected -> {
                    val message = spaceRejectionMessage(result.reason, rules.nameMaxGraphemes)
                    val error = message?.let { FormError(it, onNameField = result.reason is SpaceRejection.InvalidName) }
                        ?: FormError(SpaceMessage(R.string.spaces_op_failed), onNameField = false)
                    ui.update { s -> (s.edit as? SpaceEdit.Rename)?.let { s.copy(edit = it.copy(error = error)) } ?: s }
                }
                SpaceWriteResult.Failed -> ui.update { s ->
                    (s.edit as? SpaceEdit.Rename)?.let {
                        s.copy(edit = it.copy(error = FormError(SpaceMessage(R.string.spaces_op_failed), onNameField = false)))
                    } ?: s
                }
            }
        }
    }

    fun startRelink(id: Long) {
        if (rowOf(id) == null) return
        ui.update { it.copy(edit = SpaceEdit.Relink(id), notice = null) }
    }

    /** Links the Space to [intentionId], or removes the link when it is null. A refusal keeps the picker and the data. */
    fun chooseIntention(intentionId: Long?) {
        val edit = ui.value.edit as? SpaceEdit.Relink ?: return
        scope.launch {
            val error: SpaceMessage? = when (val result = spaces.setIntention(edit.spaceId, intentionId)) {
                SpaceWriteResult.Saved -> null
                is SpaceWriteResult.Rejected -> spaceRejectionMessage(result.reason, rules.nameMaxGraphemes) ?: SpaceMessage(R.string.spaces_op_failed)
                SpaceWriteResult.Failed -> SpaceMessage(R.string.spaces_op_failed)
            }
            if (error == null) {
                val done = if (intentionId == null) R.string.spaces_intention_removed else R.string.spaces_intention_set
                ui.update { it.copy(edit = null, notice = SpaceMessage(done), noticeSpaceId = edit.spaceId) }
            } else {
                ui.update { s -> (s.edit as? SpaceEdit.Relink)?.let { s.copy(edit = it.copy(error = error)) } ?: s }
            }
        }
    }

    fun askDelete(id: Long) {
        if (rowOf(id) == null) return
        ui.update { it.copy(edit = SpaceEdit.ConfirmDelete(id), notice = null) }
    }

    /** Deletes the Space and its hash. The tag is not touched: it reads as unregistered afterwards (9.8, 9.23). */
    fun confirmDelete() {
        val edit = ui.value.edit as? SpaceEdit.ConfirmDelete ?: return
        scope.launch {
            val done = spaces.delete(edit.spaceId) == SpaceWriteResult.Saved
            ui.update {
                it.copy(
                    edit = null,
                    notice = SpaceMessage(if (done) R.string.spaces_deleted else R.string.spaces_op_failed),
                    noticeSpaceId = null,
                    limitMessage = if (done) null else it.limitMessage,
                )
            }
        }
    }

    /** Closes the open edit without changing anything. */
    fun cancelEdit() {
        ui.update { it.copy(edit = null) }
    }

    fun dismissNotice() {
        ui.update { it.copy(notice = null) }
    }

    // ------------------------------------------------------------------ reading outside a registration (F3, B3: Arrival)

    fun dismissReadResult() {
        ui.update { it.copy(readResult = null) }
    }

    /** Closes the "arrival noted" message before its time is up. */
    fun dismissArrivalNotice() {
        noticeJob?.cancel()
        ui.update { it.copy(arrivalNotice = null, ratoOffer = null) }
    }

    /** "Start a Rato" on the Arrival card: closes the offer and starts. A failure leaves the Arrival and the card as they were. */
    fun acceptRatoOffer() {
        val offer = ui.value.ratoOffer ?: return
        val port = rato ?: return
        noticeJob?.cancel()
        ui.update { it.copy(arrivalNotice = null, ratoOffer = null) }
        scope.launch { port.startFromArrival(offer.arrivalId, offer.spaceId, offer.demo) }
    }

    /** "Just log the arrival": the Arrival is already noted; the offer closes and nothing else happens. */
    fun declineRatoOffer() {
        noticeJob?.cancel()
        ui.update { it.copy(arrivalNotice = null, ratoOffer = null) }
    }

    /**
     * A tag opened FUGA (NDEF_DISCOVERED). [message] is the bytes of its NDEF message, or null if none came. Classifies
     * with the same function as a tag read on this screen and shows the result. Writes nothing to the tag. A Recognized
     * tag records an Arrival unless [recordArrival] is false (the onboarding is on screen: no Arrival before it is done).
     */
    fun onLaunchMessage(message: ByteArray?, recordArrival: Boolean = true) {
        // Only the latest tag counts: an earlier classification still running is dropped. A write already admitted by the
        // recorder is not cancelled (see ArrivalRecorder).
        launchRead?.cancel()
        launchRead = scope.launch {
            val read = tagReads.classify(message, FreshRead.Message(message))
            showRead(read, recordArrival)
        }
    }

    private suspend fun readOnly(handle: TagHandle) {
        val existing = withContext(io) { guardedRead(handle) }
        try {
            showRead(
                when (existing) {
                    ExistingTag.Blank -> TagRead.Blank
                    ExistingTag.Foreign, ExistingTag.Incompatible -> TagRead.Foreign
                    ExistingTag.Incomplete -> TagRead.Incomplete
                    is ExistingTag.Fuga -> TagRead.Fuga(existing.value)
                },
            )
        } finally {
            (existing as? ExistingTag.Fuga)?.value?.fill(0)
        }
    }

    private suspend fun showRead(read: TagRead, recordArrival: Boolean = true) {
        val message: SpaceMessage? = try {
            val stored = spaces.observeAll().first()
            when (val outcome = readOutcomes.classify(read, stored)) {
                is ReadOutcome.Recognized -> when {
                    !recordArrival -> SpaceMessage(R.string.spaces_read_setup_open)
                    else -> when (val result = arrivals.record(outcome.spaceId)) {
                        // A repeated touch is the same arrival: it was already noted, so the same message is shown again.
                        ArrivalResult.Recorded -> {
                            showArrivalNotice(stored.firstOrNull { it.id == outcome.spaceId }?.name.orEmpty())
                            // Only a saved Arrival is confirmed physically, once, after the card state is set.
                            feedback.arrivalRecorded()
                            null
                        }
                        is ArrivalResult.RecordedWithOffer -> {
                            // The card keeps its text and gains two actions; it does not close by itself (D32-N2).
                            showArrivalNotice(
                                stored.firstOrNull { it.id == outcome.spaceId }?.name.orEmpty(),
                                RatoOffer(result.arrivalId, result.spaceId, result.demo),
                            )
                            feedback.arrivalRecorded()
                            null
                        }
                        // A repeated touch is the same arrival: it was already noted, so the same message is shown again.
                        // An open offer is never replaced by the plain card, and the repeat of an end touch claims nothing.
                        ArrivalResult.RepeatedTouch -> {
                            if (ui.value.ratoOffer == null) {
                                showArrivalNotice(stored.firstOrNull { it.id == outcome.spaceId }?.name.orEmpty())
                            }
                            null
                        }
                        // The Rato ended by this tag: the end message comes from the Rato controller; no Arrival card.
                        is ArrivalResult.RatoEnded, ArrivalResult.RepeatedAfterRatoEnd -> {
                            noticeJob?.cancel()
                            ui.update { it.copy(arrivalNotice = null, ratoOffer = null, readResult = null) }
                            null
                        }
                        ArrivalResult.SpaceMissing -> SpaceMessage(R.string.spaces_read_unregistered)
                        ArrivalResult.NotSaved -> SpaceMessage(R.string.spaces_arrival_not_saved)
                    }
                }
                ReadOutcome.Unregistered -> SpaceMessage(R.string.spaces_read_unregistered)
                ReadOutcome.InvalidFormat -> SpaceMessage(R.string.spaces_read_invalid)
                ReadOutcome.IncompleteRead -> SpaceMessage(R.string.spaces_read_incomplete)
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            // Unknown is not "unregistered": say that the tag could not be checked.
            SpaceMessage(R.string.spaces_read_unchecked)
        }
        if (message != null) {
            noticeJob?.cancel()
            ui.update { it.copy(readResult = message, arrivalNotice = null, ratoOffer = null) }
        }
    }

    /** Shows the confirmation and removes it after [arrivalNoticeMs]. A newer one replaces it and restarts the time. */
    private fun showArrivalNotice(spaceName: String, offer: RatoOffer? = null) {
        noticeJob?.cancel()
        ui.update {
            it.copy(arrivalNotice = SpaceMessage(R.string.spaces_arrival_noted, listOf(spaceName)), ratoOffer = offer, readResult = null)
        }
        // With an offer the person is choosing: nothing closes the card by itself (a choice cannot have a time limit).
        if (offer != null) return
        noticeJob = scope.launch {
            delay(arrivalNoticeMs)
            ui.update { it.copy(arrivalNotice = null) }
        }
    }

    fun onNameChange(text: String) {
        ui.update { s -> s.form?.let { s.copy(form = it.copy(name = text, error = null)) } ?: s }
    }

    fun onIntentionPick(id: Long?) {
        ui.update { s -> s.form?.let { s.copy(form = it.copy(intentionId = id, error = null)) } ?: s }
    }

    fun cancelForm() {
        ui.update { it.copy(form = null) }
    }

    /** Validates the request, then waits for a tag. A refusal keeps the form and its text (nothing is written). */
    fun continueRegistration() {
        val form = ui.value.form ?: return
        scope.launch { begin(form.name, form.intentionId) }
    }

    /** Starts again with the same name and Intention after Cancelled or TimedOut. A new token is used. */
    fun retry() = startAgain()

    /** After a defective, incompatible or already registered tag: a new wait with a NEW token. */
    fun tryAnotherTag() = startAgain()

    private fun startAgain() {
        val (name, intentionId) = lastRequest ?: return
        scope.launch { begin(name, intentionId) }
    }

    private suspend fun begin(rawName: String, intentionId: Long?) {
        if (nfc.availability.value != NfcAvailability.Available) {
            registration.dismiss()
            ui.update { it.copy(form = null, registration = outcome(RegistrationFailure.NfcOff)) }
            return
        }
        val context = try {
            val stored: List<Space> = spaces.observeAll().first()
            val all: List<Intention> = intentions.observeAll().first()
            RegistrationContext(
                spaceCount = stored.size,
                intention = intentionId?.let { id -> all.firstOrNull { it.id == id } },
                linkedSpaceId = intentionId?.let { id -> stored.firstOrNull { it.intentionId == id }?.id },
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            showFormError(rawName, intentionId, FormError(SpaceMessage(R.string.spaces_save_failed), onNameField = false))
            return
        }
        when (val result = registration.begin(rawName, intentionId, context)) {
            BeginResult.Started -> {
                (registration.state as? RegistrationState.WaitingForTag)?.let { lastRequest = it.name to it.intentionId }
                ui.update { it.copy(form = null) }
                publish()
            }
            is BeginResult.Rejected -> {
                val message = spaceRejectionMessage(result.reason, rules.nameMaxGraphemes) ?: SpaceMessage(R.string.spaces_save_failed)
                showFormError(rawName, intentionId, FormError(message, onNameField = result.reason is SpaceRejection.InvalidName))
            }
            BeginResult.Busy -> Unit
        }
    }

    private fun showFormError(rawName: String, intentionId: Long?, error: FormError) {
        registration.dismiss()
        ui.update { s -> s.copy(form = (s.form ?: RegisterForm(rawName, intentionId)).copy(error = error)) }
        publish()
    }

    // ------------------------------------------------------------------ waiting and outcome

    fun cancelRegistration() {
        registration.cancel()
        publish()
    }

    /** Closes the outcome. */
    fun dismissOutcome() {
        registration.dismiss()
        publish()
    }

    /** Ends the wait if its time is up. Called by the timer; tag events do the same check themselves. */
    fun checkTimeout() {
        registration.tick()
        publish()
    }

    // ------------------------------------------------------------------ tag processing

    private suspend fun handleTag(handle: TagHandle) {
        if (!registration.onTagDiscovered()) {
            // No registration is waiting: the tag is only read and classified, never written. A tag that arrives while
            // a tag is being written or checked is ignored (F2). The check may have ended the wait.
            val busy = when (registration.state) {
                is RegistrationState.WaitingForTag, is RegistrationState.Writing, is RegistrationState.Verifying -> true
                else -> false
            }
            publish()
            if (!busy) readOnly(handle)
            return
        }
        publish()
        try {
            var step = registration.onExistingTag(contentOf(withContext(io) { guardedRead(handle) }))
            while (step is RegistrationStep.Write) {
                val record = step.record
                val outcome = withContext(io) { guardedWrite(handle, record) }
                step = registration.onWriteResult(outcome)
            }
            if (step is RegistrationStep.Save) save(step)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            // Storage could not be read to check the tag: unknown is not "unregistered", so nothing is written.
            registration.onSaveFailed()
        }
        publish()
    }

    private fun guardedRead(handle: TagHandle): ExistingTag = try {
        tagIo.readExisting(handle)
    } catch (e: RuntimeException) {
        ExistingTag.Incomplete
    }

    private fun guardedWrite(handle: TagHandle, record: ByteArray): WriteOutcome = try {
        tagIo.writeAndVerify(handle, record)
    } catch (e: RuntimeException) {
        WriteOutcome.WRITE_FAILED
    }

    /** Maps what the tag held to the domain's view. A FUGA value counts as registered only if its hash is stored. */
    private suspend fun contentOf(existing: ExistingTag): TagContent = when (existing) {
        ExistingTag.Blank, ExistingTag.Foreign -> TagContent.WRITABLE
        ExistingTag.Incomplete -> TagContent.INCOMPLETE
        ExistingTag.Incompatible -> TagContent.INCOMPATIBLE
        is ExistingTag.Fuga -> {
            val hash = registration.hashOf(existing.value)
            existing.value.fill(0)
            // A hash that is not stored is a tag of a deleted Space (9.23): it may be written again.
            if (spaces.findByHash(hash) != null) TagContent.ALREADY_REGISTERED else TagContent.WRITABLE
        }
    }

    private suspend fun save(step: RegistrationStep.Save) {
        when (val result = spaces.register(step.name, step.tokenHash, step.intentionId)) {
            SpaceWriteResult.Saved -> {
                val id = try {
                    spaces.findByHash(step.tokenHash)?.id ?: 0L
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    0L
                }
                registration.onSaved(id)
            }
            is SpaceWriteResult.Rejected -> registration.onSaveRejected(result.reason)
            SpaceWriteResult.Failed -> registration.onSaveFailed()
        }
    }

    // ------------------------------------------------------------------ state to screen

    private fun publish() {
        val s = registration.state
        val view: RegistrationUi = when (s) {
            RegistrationState.Idle -> RegistrationUi.None
            is RegistrationState.WaitingForTag -> RegistrationUi.Waiting(s.name, s.holdStill)
            is RegistrationState.Writing -> RegistrationUi.Writing(s.name)
            is RegistrationState.Verifying -> RegistrationUi.Writing(s.name)
            is RegistrationState.Saved -> RegistrationUi.Outcome(
                SpaceMessage(R.string.spaces_saved, listOf(lastRequest?.first.orEmpty())), OutcomeAction.NONE,
            )
            is RegistrationState.Failed -> outcome(s.reason)
            RegistrationState.Cancelled -> RegistrationUi.Outcome(SpaceMessage(R.string.spaces_cancelled), OutcomeAction.RETRY)
            RegistrationState.TimedOut -> RegistrationUi.Outcome(
                SpaceMessage(R.string.spaces_timed_out, listOf(registration.timeout.seconds)), OutcomeAction.RETRY,
            )
        }
        ui.update { it.copy(registration = view) }
        syncReader()
        syncTimer(s is RegistrationState.WaitingForTag)
    }

    private fun outcome(reason: RegistrationFailure): RegistrationUi.Outcome = when (reason) {
        RegistrationFailure.WriteFailed, RegistrationFailure.VerifyFailed ->
            RegistrationUi.Outcome(SpaceMessage(R.string.spaces_defective), OutcomeAction.TRY_ANOTHER)
        RegistrationFailure.IncompatibleTag ->
            RegistrationUi.Outcome(SpaceMessage(R.string.spaces_incompatible), OutcomeAction.TRY_ANOTHER)
        RegistrationFailure.AlreadyRegistered ->
            RegistrationUi.Outcome(SpaceMessage(R.string.spaces_already_registered), OutcomeAction.TRY_ANOTHER)
        RegistrationFailure.NfcOff -> RegistrationUi.Outcome(SpaceMessage(R.string.spaces_register_nfc_off), OutcomeAction.NONE)
        RegistrationFailure.SaveFailed -> RegistrationUi.Outcome(SpaceMessage(R.string.spaces_save_failed), OutcomeAction.RETRY)
        is RegistrationFailure.Rejected -> {
            val message = spaceRejectionMessage(reason.reason, rules.nameMaxGraphemes)
            if (message != null) RegistrationUi.Outcome(message, OutcomeAction.NONE)
            else RegistrationUi.Outcome(SpaceMessage(R.string.spaces_save_failed), OutcomeAction.RETRY)
        }
    }

    /**
     * Reader mode follows the screen only (9.21): it stays on through waiting, writing, verifying and the outcome, so a
     * state change never cuts the tag connection mid-I/O. A tag that arrives while nothing waits is ignored by [handleTag].
     */
    private fun syncReader() {
        if (readerWanted == screenVisible) return
        readerWanted = screenVisible
        nfc.setReaderWanted(screenVisible)
    }

    private var readerWanted: Boolean? = null

    /** One timer job while waiting; it ends the wait at the deadline (the machine decides, using the injected clock). */
    private fun syncTimer(waiting: Boolean) {
        if (!waiting) {
            timer?.cancel()
            timer = null
            return
        }
        if (timer?.isActive == true) return
        timer = scope.launch {
            while (isActive) {
                delay(TIMER_TICK_MS)
                if (registration.tick() !is RegistrationState.WaitingForTag) {
                    publish()
                    break
                }
            }
        }
    }

    private companion object {
        /** How often the wait checks its deadline. Nothing is announced on each tick. */
        const val TIMER_TICK_MS = 500L
    }
}
