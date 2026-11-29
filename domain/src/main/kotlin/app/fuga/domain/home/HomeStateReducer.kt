package app.fuga.domain.home

import app.fuga.domain.detection.DetectionStatus

/**
 * Real state of the permissions (design "PermissionChecker"). [backgroundRestricted] is separate from
 * [batteryExemption] (3.8): default battery optimization is not the "Restricted" background setting.
 */
data class PermissionsState(
    val usageAccess: Boolean,
    val notifications: Boolean,
    val batteryExemption: Boolean,
    val backgroundRestricted: Boolean,
)

data class HomeInputs(
    val permissions: PermissionsState,
    val observedAppCount: Int,
    val activeIntentionCount: Int,
    val detection: DetectionStatus,
    /** True when some onboarding step has no result yet (2.8). */
    val onboardingPending: Boolean,
    /** A Rato is active (D32, 18.5). Defaults to false so existing callers are unchanged. */
    val ratoActive: Boolean = false,
)

/** One notice or card of the home screen. Each carries its own action in the UI; none blocks another. */
sealed interface HomeNotice {
    /** Non-blocking card that leads to the first unresolved onboarding step (2.8). */
    data object ContinueSetup : HomeNotice

    /** The detection area: one of the four states, always as text (4.35, 14.7). */
    data class Detection(val status: DetectionStatus) : HomeNotice

    /** Detection cannot be expected because no Observed_App is selected (1.5). */
    data object NoApps : HomeNotice

    /** Invitations cannot be delivered (3.2). */
    data object NotificationsMissing : HomeNotice

    /** Optional, never blocking (3.3, 2.11). */
    data object BatteryHint : HomeNotice

    /** No active Intention (3.7, D16). Neutral; never a fault. */
    data object NoIntention : HomeNotice

    /**
     * A Rato is active (D32-N8). It leads: "End the stay" is the one primary action of Home, so no other notice can be the
     * filled one while it is shown.
     */
    data object RatoActive : HomeNotice
}

/**
 * Pure function from the real inputs to the ordered notices (design "Home screen states").
 * Detection area: the derived status is always shown as text. With no Observed_App (1.5) [HomeNotice.NoApps] is added
 * after it and the status stays visible. Deviation from the design text ("instead"), taken in Increment C so
 * the honest "Detection stopped" is visible while no app can be selected yet; revisit in Increment E.
 */
object HomeStateReducer {
    fun reduce(i: HomeInputs): List<HomeNotice> {
        val out = ArrayList<HomeNotice>()
        if (i.ratoActive) out += HomeNotice.RatoActive
        if (i.onboardingPending) out += HomeNotice.ContinueSetup
        out += HomeNotice.Detection(i.detection)
        if (i.observedAppCount <= 0) out += HomeNotice.NoApps
        if (!i.permissions.notifications) out += HomeNotice.NotificationsMissing
        if (!i.permissions.batteryExemption) out += HomeNotice.BatteryHint
        if (i.activeIntentionCount <= 0) out += HomeNotice.NoIntention
        return out
    }
}
