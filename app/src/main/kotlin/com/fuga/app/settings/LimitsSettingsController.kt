package com.fuga.app.settings

import app.fuga.domain.limits.LimitEdits
import app.fuga.domain.limits.PauseChoice
import app.fuga.domain.model.Clock
import app.fuga.domain.model.LimitsSettings
import app.fuga.domain.model.SettingsProblem
import app.fuga.domain.model.SettingsValidation
import com.fuga.app.data.repo.PauseRepository
import com.fuga.app.data.settings.LimitsStorage
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/**
 * What the Limits section shows besides the saved values. [capProblems] and [quietProblems] come from the one rule set,
 * [app.fuga.domain.model.LimitsSettings.validate]; a refusal never changes the saved value (8.11).
 */
data class LimitsUiState(
    val saved: LimitsSettings = LimitsSettings(),
    val capProblems: List<SettingsProblem> = emptyList(),
    val saveFailed: Boolean = false,
    val confirmingRestore: Boolean = false,
    val restoreDone: Boolean = false,
)

/**
 * Limits settings of the NORMAL profile (task 8.7, requirements 8.10, 8.11, 8.14, 8.15). Plain class (DD4). It validates every
 * proposal with `LimitsSettings.validate` through [LimitEdits], never clamps, saves the three DataStore keys in one edit and
 * keeps the previous saved value when a proposal is refused or a write fails. It has no access to the limit counters, the
 * Pause, the Demo profile or the History, so restoring defaults cannot reach them. Nothing here logs.
 */
class LimitsSettingsController(
    private val storage: LimitsStorage,
    initial: LimitsSettings,
    private val scope: CoroutineScope,
) {
    private val flow = MutableStateFlow(LimitsUiState(saved = initial))
    val state: StateFlow<LimitsUiState> = flow

    /** The stored normal settings: what the planner reads for decisions made outside Demo_Mode (one snapshot per decision). */
    val saved: LimitsSettings get() = flow.value.saved

    /** Saves a new daily cap. Returns the refusal reasons (empty when accepted and the write was started). */
    fun saveCap(cap: Int): List<SettingsProblem> {
        val current = saved
        val problems = problemsOf(LimitEdits.validate(cap, current.quietStart, current.quietEnd)).filter { it == SettingsProblem.CAP_OUT_OF_RANGE }
        flow.update { it.copy(capProblems = problems, saveFailed = false, restoreDone = false) }
        if (problems.isNotEmpty()) return problems
        write(cap, LimitEdits.minuteOf(current.quietStart), LimitEdits.minuteOf(current.quietEnd))
        return emptyList()
    }

    /** Checks a proposed quiet window without saving (the editor shows the reasons next to its fields). */
    fun checkQuiet(startMin: Int, endMin: Int): List<SettingsProblem> {
        val start = LimitEdits.timeOf(startMin)
        val end = LimitEdits.timeOf(endMin)
        if (start == null || end == null) return listOf(SettingsProblem.QUIET_LENGTH_OUT_OF_RANGE)
        return problemsOf(LimitEdits.validate(saved.dailyCap, start, end)).filter {
            it == SettingsProblem.QUIET_START_EQUALS_END || it == SettingsProblem.QUIET_LENGTH_OUT_OF_RANGE
        }
    }

    /** Saves a new quiet window if it is valid. Returns the refusal reasons (empty when accepted); a refusal keeps the saved window. */
    fun saveQuiet(startMin: Int, endMin: Int): List<SettingsProblem> {
        val problems = checkQuiet(startMin, endMin)
        flow.update { it.copy(saveFailed = false, restoreDone = false) }
        if (problems.isNotEmpty()) return problems
        write(saved.dailyCap, startMin, endMin)
        return emptyList()
    }

    fun requestRestore() {
        flow.update { it.copy(confirmingRestore = true, restoreDone = false) }
    }

    fun cancelRestore() {
        flow.update { it.copy(confirmingRestore = false) }
    }

    /** The confirmed restore: writes cap 3 and 22:00 to 08:00 and nothing else. Runs only from the confirmation. */
    fun confirmRestore(): Job? {
        if (!flow.value.confirmingRestore) return null
        return scope.launch {
            try {
                storage.restoreLimitDefaults()
                flow.update { it.copy(saved = LimitsSettings(), confirmingRestore = false, saveFailed = false, capProblems = emptyList(), restoreDone = true) }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                flow.update { it.copy(confirmingRestore = false, saveFailed = true) }
            }
        }
    }

    /** The latest started save, so a caller (and a test) can wait for it. */
    var lastWrite: Job? = null
        private set

    private fun write(cap: Int, startMin: Int, endMin: Int) {
        lastWrite = launchWrite(cap, startMin, endMin)
    }

    private fun launchWrite(cap: Int, startMin: Int, endMin: Int): Job = scope.launch {
        try {
            storage.setLimits(cap, startMin, endMin)
            val start = LimitEdits.timeOf(startMin)!!
            val end = LimitEdits.timeOf(endMin)!!
            flow.update { it.copy(saved = it.saved.copy(dailyCap = cap, quietStart = start, quietEnd = end), saveFailed = false) }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            // The previous values stay (8.11).
            flow.update { it.copy(saveFailed = true) }
        }
    }

    private fun problemsOf(result: SettingsValidation): List<SettingsProblem> =
        (result as? SettingsValidation.Rejected)?.problems.orEmpty()
}

/** What the Pause section shows. */
data class PauseUiState(
    /** End of the active Person-chosen or Later Pause of the normal state, or null. Always in the future when set. */
    val activeUntilMs: Long? = null,
    val failed: Boolean = false,
)

/**
 * The Person-chosen Pause (task 8.7, requirement 8.13): start with a length of 15 to 240 minutes or until the end of the day,
 * and cancel. It writes the normal `paused_until_ms` through [PauseRepository] and never the Demo row. The injected [Clock]
 * and its zone give the start instant and the next local midnight.
 */
class PauseController(
    private val pauses: PauseRepository,
    private val clock: Clock,
    private val scope: CoroutineScope,
) {
    private val flow = MutableStateFlow(PauseUiState())
    val state: StateFlow<PauseUiState> = flow

    /** Follows the stored Pause. Call once from the container; the collection ends with [scope]. */
    fun start() {
        scope.launch {
            try {
                pauses.observePausedUntil().collect { until -> flow.update { it.copy(activeUntilMs = until) } }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                flow.update { it.copy(activeUntilMs = null) }
            }
        }
    }

    /** The active Pause end, or null when none is stored or it has passed (the expiry is checked against the clock, not stored). */
    fun activeUntil(nowMs: Long = clock.nowWallMs()): Long? = flow.value.activeUntilMs?.takeIf { nowMs < it }

    fun begin(choice: PauseChoice): Job = scope.launch {
        try {
            val end = pauses.start(choice, clock.nowWallMs(), clock.zone())
            flow.update { it.copy(failed = end == null) }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            flow.update { it.copy(failed = true) }
        }
    }

    fun cancel(): Job = scope.launch {
        try {
            pauses.cancel()
            flow.update { it.copy(failed = false) }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            flow.update { it.copy(failed = true) }
        }
    }
}
