package com.fuga.app.onboarding

import app.fuga.domain.onboarding.OnboardingProgress
import app.fuga.domain.onboarding.OnboardingStep
import app.fuga.domain.onboarding.StepResult
import com.fuga.app.data.settings.SettingsStore
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.launch

/**
 * Progress of the onboarding (design "Onboarding"). Results are saved as they happen, so an interruption keeps
 * what was resolved and the flow resumes at the first unresolved step (2.8). Leaving the flow never blocks the app:
 * [leave] hides it for this process only (the next launch resumes it); [defer] ("Configure later") also
 * persists, so later launches go to Home, which keeps offering to continue.
 */
class OnboardingController(
    private val settings: SettingsStore,
    private val scope: CoroutineScope,
    initialProgress: OnboardingProgress,
    initialDone: Boolean,
    initialDeferred: Boolean = false,
) {
    private val progressState = MutableStateFlow(initialProgress)
    private val doneState = MutableStateFlow(initialDone)
    private val leftState = MutableStateFlow(false)
    private val deferredState = MutableStateFlow(initialDeferred)

    val progress: StateFlow<OnboardingProgress> = progressState
    val done: StateFlow<Boolean> = doneState

    /** "Configure later" was chosen and persists across launches (F1). */
    val deferred: StateFlow<Boolean> = deferredState

    /** True while the full-screen flow should be shown. */
    val visible: StateFlow<Boolean> = combine(doneState, leftState, deferredState) { done, left, deferred ->
        !done && !left && !deferred
    }.stateIn(scope, SharingStarted.Eagerly, !initialDone && !initialDeferred)

    fun record(step: OnboardingStep, result: StepResult) {
        progressState.value = progressState.value.with(step, result)
        scope.launch { settings.recordStep(step, result) }
    }

    /** Marks the flow as finished (every step resolved). */
    fun finish() {
        doneState.value = true
        scope.launch { settings.setOnboardingDone(true) }
    }

    /** Hide the flow for now (back, "Set up later", or leaving for another screen). Progress is kept. */
    fun leave() {
        leftState.value = true
    }

    /**
     * "Configure later" (F1): leave the flow and do not show it again on later launches. Stored results are kept;
     * nothing is marked as resolved. Home and Settings keep offering [resume] while steps are pending.
     */
    fun defer() {
        leftState.value = true
        deferredState.value = true
        scope.launch { settings.setOnboardingDeferred(true) }
    }

    /** Show the flow again, at the first unresolved step (Home row or Settings entry). Ends the deferral. */
    fun resume() {
        leftState.value = false
        if (deferredState.value) {
            deferredState.value = false
            scope.launch { settings.setOnboardingDeferred(false) }
        }
        if (doneState.value && !progressState.value.isComplete()) doneState.value = false
    }
}
