package app.fuga.domain.onboarding

/** Steps of the onboarding (design "Onboarding and permissions"). Each one can end in one [StepResult]. */
enum class OnboardingStep { WELCOME, USAGE_ACCESS, NOTIFICATIONS, BATTERY_EXEMPTION, INTENTION }

/** Any result means the step is resolved (2.8). Nothing here is a judgement of the Person. */
enum class StepResult { DONE, GRANTED, NOT_GRANTED, SKIPPED }

/** Saved progress: the result of each step that was resolved. */
data class OnboardingProgress(val results: Map<OnboardingStep, StepResult> = emptyMap()) {
    fun with(step: OnboardingStep, result: StepResult): OnboardingProgress = copy(results = results + (step to result))

    fun isResolved(step: OnboardingStep): Boolean = step in results

    /** First step without a result, in order, or null when every step is resolved (2.8). */
    fun firstUnresolved(): OnboardingStep? = OnboardingStep.entries.firstOrNull { it !in results }

    fun isComplete(): Boolean = firstUnresolved() == null

    companion object {
        /** Result of a permission step once the Person leaves it: what the real state says, or skipped. */
        fun permissionResult(granted: Boolean): StepResult = if (granted) StepResult.GRANTED else StepResult.NOT_GRANTED
    }
}
