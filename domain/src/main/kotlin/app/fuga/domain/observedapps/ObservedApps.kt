package app.fuga.domain.observedapps

import app.fuga.domain.intentions.Intention
import app.fuga.domain.model.ThresholdConfig
import app.fuga.domain.validation.ThresholdValidator

/**
 * An Observed_App (R1): an app the Person chose to observe, with the Person's Threshold in minutes and an optional
 * preferred Intention (D22). [displayName] is only a label cache. toString is redacted: package names and labels are
 * never logged.
 *
 * [observed] (B2-H2): false when the Person deselected the app. The row keeps its Threshold, preferred Intention and
 * name so that selecting the app again restores them, but the app is NOT observed: nothing monitors it and it does
 * not count as an Observed_App.
 */
data class ObservedApp(
    val packageName: String,
    val displayName: String,
    val thresholdMinutes: Int,
    val preferredIntentionId: Long? = null,
    val observed: Boolean = true,
) {
    override fun toString(): String =
        "ObservedApp(threshold=$thresholdMinutes, preferred=${preferredIntentionId != null}, observed=$observed)"
}

/** Why an Observed_App write was refused. A refusal never changes the stored state (1.7, 1.8). */
sealed interface ObservedAppRejection {
    /** The Threshold is outside the allowed range; the message states [minMinutes] to [maxMinutes] (1.7). */
    data class ThresholdOutOfRange(val minMinutes: Int, val maxMinutes: Int) : ObservedAppRejection

    /** The Intention is archived (D22, 1.8). */
    data object IntentionNotActive : ObservedAppRejection

    /** The Intention does not exist (any more). */
    data object IntentionNotFound : ObservedAppRejection

    /** The app is not selected (for example it was deselected meanwhile). */
    data object AppNotSelected : ObservedAppRejection
}

/** Outcome of an Observed_App write. */
sealed interface ObservedAppWriteResult {
    data object Saved : ObservedAppWriteResult
    data class Rejected(val reason: ObservedAppRejection) : ObservedAppWriteResult

    /** Storage failed. The previous state is kept (1.3). */
    data object Failed : ObservedAppWriteResult
}

/**
 * Rules every Observed_App store applies inside its write (design "Repositories"). Pure. The Threshold range and the
 * default are injected through [ThresholdConfig] (D2 open, PROVISIONAL): nothing here hard-codes 5, 15 or 120.
 */
class ObservedAppRules(private val config: ThresholdConfig = ThresholdConfig()) {
    private val validator = ThresholdValidator(config)

    /** Threshold given to an app when it is selected (1.6). */
    val defaultThresholdMinutes: Int get() = config.defaultMinutes
    val minMinutes: Int get() = config.minMinutes
    val maxMinutes: Int get() = config.maxMinutes

    /** Null means "allowed" (1.6, 1.7). */
    fun checkThreshold(minutes: Int): ObservedAppRejection? =
        if (validator.isValidNormalMinutes(minutes)) null
        else ObservedAppRejection.ThresholdOutOfRange(config.minMinutes, config.maxMinutes)

    /** Setting a preferred Intention: the app must be selected and the Intention must exist and be active (1.8, D22). */
    fun checkPreferred(app: ObservedApp?, intention: Intention?): ObservedAppRejection? = when {
        app == null -> ObservedAppRejection.AppNotSelected
        intention == null -> ObservedAppRejection.IntentionNotFound
        !intention.isActive -> ObservedAppRejection.IntentionNotActive
        else -> null
    }
}

/**
 * Immutable set of stored apps keyed by package name, in package-name order. [apps] holds every stored row, including
 * the deselected ones that only keep their configuration (B2-H2). Everything that means "observed" ([observed], [find],
 * [count]) sees the observed rows only.
 */
data class ObservedAppState(val apps: List<ObservedApp> = emptyList()) {
    /** The observed apps only. */
    val observed: List<ObservedApp> get() = apps.filter { it.observed }

    /** The OBSERVED app with that package, or null if it is unknown or deselected. */
    fun find(packageName: String): ObservedApp? = apps.firstOrNull { it.packageName == packageName && it.observed }

    /** The stored row with that package, observed or not. */
    fun findStored(packageName: String): ObservedApp? = apps.firstOrNull { it.packageName == packageName }

    /** Number of observed apps (deselected rows do not count). */
    val count: Int get() = apps.count { it.observed }
}

data class ObservedAppTransition(val state: ObservedAppState, val result: ObservedAppWriteResult)

/**
 * Pure in-memory model of the Observed_App store, built on [ObservedAppRules]. Reference for the Room store and base
 * of test fakes; not a data source of the app.
 */
class ObservedAppBook(private val rules: ObservedAppRules = ObservedAppRules()) {
    /**
     * Selecting an already observed app changes nothing. Selecting a deselected app observes it again with the
     * Threshold, preferred Intention and name it kept (B2-H2). A new one starts with the default Threshold, no Intention.
     */
    fun select(s: ObservedAppState, packageName: String, displayName: String): ObservedAppTransition {
        val stored = s.findStored(packageName)
        return when {
            stored == null ->
                saved(ObservedAppState((s.apps + ObservedApp(packageName, displayName, rules.defaultThresholdMinutes)).sortedBy { it.packageName }))
            stored.observed -> saved(s)
            else -> saved(s.copy(apps = s.apps.map { if (it.packageName == packageName) it.copy(observed = true) else it }))
        }
    }

    /**
     * Deselecting stops observing the app and KEEPS its row, Threshold, preferred Intention and name (B2-H2); it never
     * deletes preferences. Deselecting an app that is not stored changes nothing.
     */
    fun deselect(s: ObservedAppState, packageName: String): ObservedAppTransition =
        saved(s.copy(apps = s.apps.map { if (it.packageName == packageName) it.copy(observed = false) else it }))

    fun setThreshold(s: ObservedAppState, packageName: String, minutes: Int): ObservedAppTransition {
        if (s.find(packageName) == null) return rejected(s, ObservedAppRejection.AppNotSelected)
        rules.checkThreshold(minutes)?.let { return rejected(s, it) }
        return saved(s.copy(apps = s.apps.map { if (it.packageName == packageName) it.copy(thresholdMinutes = minutes) else it }))
    }

    /** [intention] is the current stored Intention with that id, or null if none. */
    fun setPreferred(s: ObservedAppState, packageName: String, intention: Intention?): ObservedAppTransition {
        rules.checkPreferred(s.find(packageName), intention)?.let { return rejected(s, it) }
        return saved(s.copy(apps = s.apps.map { if (it.packageName == packageName) it.copy(preferredIntentionId = intention!!.id) else it }))
    }

    /** Removing the association is always allowed (1.8). */
    fun clearPreferred(s: ObservedAppState, packageName: String): ObservedAppTransition =
        saved(s.copy(apps = s.apps.map { if (it.packageName == packageName) it.copy(preferredIntentionId = null) else it }))

    /** Archive or delete of an Intention (1.10): drop every association to it and keep the Thresholds. */
    fun clearAssociationsTo(s: ObservedAppState, intentionId: Long): ObservedAppState =
        s.copy(apps = s.apps.map { if (it.preferredIntentionId == intentionId) it.copy(preferredIntentionId = null) else it })

    private fun saved(s: ObservedAppState) = ObservedAppTransition(s, ObservedAppWriteResult.Saved)
    private fun rejected(s: ObservedAppState, r: ObservedAppRejection) = ObservedAppTransition(s, ObservedAppWriteResult.Rejected(r))
}
