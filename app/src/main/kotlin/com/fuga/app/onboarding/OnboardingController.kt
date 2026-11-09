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
 * [leave] hides it for this process only; the Home card and the next launch offer to continue.
 */
class OnboardingController(
    private val settings: SettingsStore,
    private val scope: CoroutineScope,
    initialProgress: OnboardingProgress,
    initialDone: Boolean,
) {
    private val progressState = MutableStateFlow(initialProgress)
    private val doneState = MutableStateFlow(initialDone)
    private val leftState = MutableStateFlow(false)

    val progress: StateFlow<OnboardingProgress> = progressState
    val done: StateFlow<Boolean> = doneState

    /** True while the full-screen flow should be shown. */
    val visible: StateFlow<Boolean> = combine(doneState, leftState) { done, left -> !done && !left }
        .stateIn(scope, SharingStarted.Eagerly, !initialDone)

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

    /** Show the flow again, at the first unresolved step (Home card). */
    fun resume() {
        leftState.value = false
        if (doneState.value && !progressState.value.isComplete()) doneState.value = false
    }
}
