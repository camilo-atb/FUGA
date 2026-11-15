package com.fuga.app.observedapps

import android.graphics.Bitmap
import app.fuga.domain.intentions.Intention
import app.fuga.domain.observedapps.ObservedAppRejection
import app.fuga.domain.observedapps.ObservedAppRules
import app.fuga.domain.observedapps.ObservedAppWriteResult
import com.fuga.app.data.repo.IntentionRepository
import com.fuga.app.data.repo.ObservedAppRepository
import com.fuga.app.platform.catalog.AppCatalog
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** One app of the list (1.1). [thresholdMinutes] and [preferredIntentionId] only matter when [selected]. */
data class AppRow(
    val packageName: String,
    val label: String,
    val selected: Boolean,
    val thresholdMinutes: Int,
    val preferredIntentionId: Long?,
)

sealed interface ObservedAppsLoad {
    data object Loading : ObservedAppsLoad
    data object Failed : ObservedAppsLoad

    /** [apps] is empty when no installed app has a launcher (1.11). [activeIntentions] are the only candidates (1.8). */
    data class Ready(val apps: List<AppRow>, val activeIntentions: List<Intention>) : ObservedAppsLoad
}

/** Status messages (not tied to one field). */
enum class ObservedAppsNotice {
    /** The selection could not be saved; the list shows the last saved state (1.3). */
    SELECTION_NOT_SAVED,
    NOT_COMPLETED,
    THRESHOLD_SAVED,

    /** The chosen Intention is not active any more (D22). */
    INTENTION_NOT_ACTIVE,
}

/** A Threshold refusal tied to the app's field (1.7). Min and max come from the domain rules. */
data class ThresholdError(val packageName: String, val minMinutes: Int, val maxMinutes: Int)

data class ObservedAppsUiState(
    val load: ObservedAppsLoad = ObservedAppsLoad.Loading,
    /** What the Person typed per app, kept on every refusal or failure. */
    val drafts: Map<String, String> = emptyMap(),
    val thresholdError: ThresholdError? = null,
    val notice: ObservedAppsNotice? = null,
    /** The app whose Threshold was just saved; the confirmation is shown inside that app's card (F-TB-5). */
    val savedThresholdFor: String? = null,
    val busy: Boolean = false,
    /** True when the list is a stand-in (never for the real catalog). */
    val simulated: Boolean = false,
)

/**
 * State holder of the Observed apps screen (tasks 6.2, 6.3). Plain class like the other controllers (DD4). The list
 * shown is always what the repository stores plus the catalog; a failed write therefore leaves the previous state on
 * screen (1.3) and only adds a message.
 */
class ObservedAppsController(
    private val catalog: AppCatalog,
    private val apps: ObservedAppRepository,
    private val intentions: IntentionRepository,
    private val scope: CoroutineScope,
    private val rules: ObservedAppRules = ObservedAppRules(),
) {
    private val ui = MutableStateFlow(ObservedAppsUiState(simulated = catalog.isSimulated))
    val state: StateFlow<ObservedAppsUiState> = ui
    private var loading: Job? = null

    /** (Re)reads the catalog and starts following the stored selection and Intentions. */
    fun load() {
        loading?.cancel()
        ui.update { it.copy(load = ObservedAppsLoad.Loading) }
        loading = scope.launch {
            try {
                val installed = catalog.list()
                combine(apps.observeAll(), intentions.observeAll()) { selected, all ->
                    val byPackage = selected.associateBy { it.packageName }
                    ObservedAppsLoad.Ready(
                        apps = installed.map { app ->
                            val chosen = byPackage[app.packageName]
                            AppRow(
                                app.packageName,
                                app.label,
                                selected = chosen != null,
                                thresholdMinutes = chosen?.thresholdMinutes ?: rules.defaultThresholdMinutes,
                                preferredIntentionId = chosen?.preferredIntentionId,
                            )
                        },
                        activeIntentions = all.filter { it.isActive },
                    )
                }.collect { ready -> ui.update { it.copy(load = ready) } }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                ui.update { it.copy(load = ObservedAppsLoad.Failed) }
            }
        }
    }

    suspend fun icon(packageName: String): Bitmap? = try {
        catalog.icon(packageName)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        null
    }

    fun setSelected(row: AppRow, selected: Boolean) {
        runWrite(
            write = { if (selected) apps.select(row.packageName, row.label) else apps.deselect(row.packageName) },
            onResult = { result ->
                when (result) {
                    ObservedAppWriteResult.Saved -> copy(
                        notice = null,
                        drafts = drafts - row.packageName,
                        thresholdError = thresholdError?.takeUnless { it.packageName == row.packageName },
                    )
                    else -> copy(notice = ObservedAppsNotice.SELECTION_NOT_SAVED)
                }
            },
        )
    }

    fun onThresholdDraft(packageName: String, text: String) {
        ui.update {
            it.copy(
                drafts = it.drafts + (packageName to text),
                thresholdError = it.thresholdError?.takeUnless { e -> e.packageName == packageName },
                notice = it.notice?.takeUnless { n -> n == ObservedAppsNotice.THRESHOLD_SAVED },
            )
        }
    }

    /** The text of the field: what the Person typed, else the saved Threshold. */
    fun thresholdText(row: AppRow): String = ui.value.drafts[row.packageName] ?: row.thresholdMinutes.toString()

    fun saveThreshold(row: AppRow) {
        val minutes = thresholdText(row).trim().toIntOrNull()
        if (minutes == null) {
            // Not a whole number: same refusal and same message as an out-of-range value (1.7).
            ui.update { it.copy(thresholdError = ThresholdError(row.packageName, rules.minMinutes, rules.maxMinutes), notice = null) }
            return
        }
        runWrite(
            write = { apps.setThreshold(row.packageName, minutes) },
            onResult = { result ->
                when (result) {
                    ObservedAppWriteResult.Saved ->
                        copy(
                            drafts = drafts - row.packageName,
                            thresholdError = null,
                            notice = ObservedAppsNotice.THRESHOLD_SAVED,
                            savedThresholdFor = row.packageName,
                        )
                    is ObservedAppWriteResult.Rejected -> when (val r = result.reason) {
                        is ObservedAppRejection.ThresholdOutOfRange ->
                            copy(thresholdError = ThresholdError(row.packageName, r.minMinutes, r.maxMinutes), notice = null)
                        else -> copy(notice = ObservedAppsNotice.NOT_COMPLETED)
                    }
                    ObservedAppWriteResult.Failed -> copy(notice = ObservedAppsNotice.NOT_COMPLETED)
                }
            },
        )
    }

    /** [intentionId] null removes the association (1.8). */
    fun setPreferred(row: AppRow, intentionId: Long?) {
        runWrite(
            write = { apps.setPreferredIntention(row.packageName, intentionId) },
            onResult = { result ->
                when (result) {
                    ObservedAppWriteResult.Saved -> copy(notice = null)
                    is ObservedAppWriteResult.Rejected ->
                        copy(notice = if (result.reason == ObservedAppRejection.IntentionNotActive) ObservedAppsNotice.INTENTION_NOT_ACTIVE else ObservedAppsNotice.NOT_COMPLETED)
                    ObservedAppWriteResult.Failed -> copy(notice = ObservedAppsNotice.NOT_COMPLETED)
                }
            },
        )
    }

    /** Allowed range (min, max) from the injected rules, for the help text. */
    fun thresholdRange(): Pair<Int, Int> = rules.minMinutes to rules.maxMinutes

    fun clearNotice() {
        ui.update { it.copy(notice = null) }
    }

    private fun runWrite(
        write: suspend () -> ObservedAppWriteResult,
        onResult: ObservedAppsUiState.(ObservedAppWriteResult) -> ObservedAppsUiState,
    ) {
        if (ui.value.busy) return
        ui.update { it.copy(busy = true) }
        scope.launch {
            val result = try {
                write()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                ObservedAppWriteResult.Failed
            }
            ui.update { it.onResult(result).copy(busy = false) }
        }
    }
}
