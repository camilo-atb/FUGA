package com.fuga.app.intentions

import app.fuga.domain.intentions.Intention
import app.fuga.domain.intentions.IntentionRejection
import app.fuga.domain.intentions.IntentionWriteResult
import app.fuga.domain.validation.TextProblem
import com.fuga.app.data.repo.IntentionRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** What the list area shows (5.9, 5.10). */
sealed interface IntentionsLoad {
    data object Loading : IntentionsLoad
    data object Failed : IntentionsLoad
    data class Ready(val active: List<Intention>, val archived: List<Intention>) : IntentionsLoad
}

/** One message at a time. The first three belong to the text field; the rest are status messages. */
enum class IntentionNotice(val belongsToField: Boolean = false) {
    TEXT_REQUIRED(true),
    TEXT_TOO_LONG(true),
    ACTIVE_LIMIT_CREATE(true),
    ACTIVE_LIMIT_REACTIVATE,
    NOT_COMPLETED,
    CREATED,
    ARCHIVED,
    REACTIVATED,
    DELETED,
}

data class IntentionsUiState(
    val load: IntentionsLoad = IntentionsLoad.Loading,
    /** What the Person typed. Kept on every refusal or failure (5.3, 5.9); cleared only after a save. */
    val draft: String = "",
    val notice: IntentionNotice? = null,
    /** The Intention waiting for delete confirmation (5.7). Nothing is changed before the confirmation. */
    val pendingDelete: Intention? = null,
    /** A write is running; actions are ignored until it ends (no double submit). */
    val busy: Boolean = false,
)

/**
 * State holder of the Intentions screen (task 6.4). Same pattern as the onboarding controller: plain class, a
 * [StateFlow] for the UI, writes launched in [scope]. Every result comes from the repository; nothing is assumed.
 */
class IntentionsController(
    private val repository: IntentionRepository,
    private val scope: CoroutineScope,
    /** Called after a successful creation (the onboarding Intention step is then resolved). */
    private val onCreated: () -> Unit = {},
) {
    private val ui = MutableStateFlow(IntentionsUiState())
    val state: StateFlow<IntentionsUiState> = ui

    private var loading: Job? = null

    init {
        load()
    }

    /** (Re)starts reading the list. A read error shows the error state with a retry action (5.9). */
    fun load() {
        loading?.cancel()
        ui.update { it.copy(load = IntentionsLoad.Loading) }
        loading = scope.launch {
            try {
                repository.observeAll().collect { all ->
                    ui.update { it.copy(load = IntentionsLoad.Ready(all.filter { i -> i.isActive }, all.filterNot { i -> i.isActive })) }
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                ui.update { it.copy(load = IntentionsLoad.Failed) }
            }
        }
    }

    fun onDraftChange(text: String) {
        ui.update { it.copy(draft = text, notice = it.notice?.takeUnless { n -> n.belongsToField }) }
    }

    fun create() {
        val raw = ui.value.draft
        runWrite(
            write = { repository.create(raw) },
            apply = { result ->
                if (result == IntentionWriteResult.Saved) copy(draft = "", notice = IntentionNotice.CREATED)
                else copy(notice = noticeFor(result, IntentionNotice.CREATED))
            },
            after = { result -> if (result == IntentionWriteResult.Saved) onCreated() },
        )
    }

    fun archive(id: Long) {
        runWrite({ repository.archive(id) }, { copy(notice = noticeFor(it, IntentionNotice.ARCHIVED)) })
    }

    fun reactivate(id: Long) {
        runWrite({ repository.reactivate(id) }, { copy(notice = noticeFor(it, IntentionNotice.REACTIVATED)) })
    }

    fun requestDelete(intention: Intention) {
        ui.update { it.copy(pendingDelete = intention) }
    }

    /** Cancel keeps the Intention and its associations unchanged (5.7). */
    fun cancelDelete() {
        ui.update { it.copy(pendingDelete = null) }
    }

    fun confirmDelete() {
        val target = ui.value.pendingDelete ?: return
        ui.update { it.copy(pendingDelete = null) }
        runWrite({ repository.delete(target.id) }, { copy(notice = noticeFor(it, IntentionNotice.DELETED)) })
    }

    /** Clears the last message (for example when the screen is left). */
    fun clearNotice() {
        ui.update { it.copy(notice = null) }
    }

    private fun runWrite(
        write: suspend () -> IntentionWriteResult,
        apply: IntentionsUiState.(IntentionWriteResult) -> IntentionsUiState,
        after: (IntentionWriteResult) -> Unit = {},
    ) {
        if (ui.value.busy) return
        ui.update { it.copy(busy = true) }
        scope.launch {
            val result = try {
                write()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                IntentionWriteResult.Failed
            }
            ui.update { it.apply(result).copy(busy = false) }
            after(result)
        }
    }

    private fun noticeFor(result: IntentionWriteResult, success: IntentionNotice): IntentionNotice =
        when (result) {
            IntentionWriteResult.Saved -> success
            IntentionWriteResult.Failed -> IntentionNotice.NOT_COMPLETED
            is IntentionWriteResult.Rejected -> when (val r = result.reason) {
                is IntentionRejection.InvalidText ->
                    if (r.problem == TextProblem.EMPTY) IntentionNotice.TEXT_REQUIRED else IntentionNotice.TEXT_TOO_LONG
                IntentionRejection.ActiveLimitOnCreate -> IntentionNotice.ACTIVE_LIMIT_CREATE
                IntentionRejection.ActiveLimitOnReactivate -> IntentionNotice.ACTIVE_LIMIT_REACTIVATE
                // The Intention disappeared meanwhile: the operation was not completed.
                IntentionRejection.NotFound -> IntentionNotice.NOT_COMPLETED
            }
        }
}
