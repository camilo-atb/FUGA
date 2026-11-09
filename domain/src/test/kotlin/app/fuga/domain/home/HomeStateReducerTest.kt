package app.fuga.domain.home

import app.fuga.domain.detection.DetectionStatus
import app.fuga.domain.onboarding.OnboardingProgress
import app.fuga.domain.onboarding.OnboardingStep
import app.fuga.domain.onboarding.StepResult
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class HomeStateReducerTest {
    private val all = PermissionsState(usageAccess = true, notifications = true, batteryExemption = true, backgroundRestricted = false)

    private fun reduce(
        p: PermissionsState = all, apps: Int = 1, intentions: Int = 1,
        d: DetectionStatus = DetectionStatus.DETECTION_STOPPED, pending: Boolean = false,
    ) = HomeStateReducer.reduce(HomeInputs(p, apps, intentions, d, pending))

    @Test
    fun everythingGrantedWithAppsAndIntentionShowsOnlyDetection() {
        assertEquals(listOf<HomeNotice>(HomeNotice.Detection(DetectionStatus.DETECTION_STOPPED)), reduce())
    }

    @Test
    fun usageMissingShowsDetectionInactiveEvenWithoutApps() {
        val out = reduce(all.copy(usageAccess = false), apps = 0, d = DetectionStatus.PERMISSION_MISSING)
        assertEquals(HomeNotice.Detection(DetectionStatus.PERMISSION_MISSING), out.first())
        assertEquals(listOf(HomeNotice.Detection(DetectionStatus.PERMISSION_MISSING), HomeNotice.NoApps), out.filter { it !is HomeNotice.NoIntention && it !is HomeNotice.NotificationsMissing && it !is HomeNotice.BatteryHint })
    }

    @Test
    fun restrictedIsShownApartFromBatteryHint() {
        val out = reduce(all.copy(backgroundRestricted = true, batteryExemption = true), d = DetectionStatus.RESTRICTED)
        assertEquals(listOf<HomeNotice>(HomeNotice.Detection(DetectionStatus.RESTRICTED)), out)
        val both = reduce(all.copy(backgroundRestricted = true, batteryExemption = false), d = DetectionStatus.RESTRICTED)
        assertEquals(listOf(HomeNotice.Detection(DetectionStatus.RESTRICTED), HomeNotice.BatteryHint), both)
    }

    @Test
    fun noObservedAppsAddsNoAppsAndKeepsTheDetectionStateVisible() {
        val out = reduce(apps = 0)
        assertEquals(listOf(HomeNotice.Detection(DetectionStatus.DETECTION_STOPPED), HomeNotice.NoApps), out)
    }

    @Test
    fun notificationsAndBatteryAreIndependentNotices() {
        assertEquals(
            listOf(HomeNotice.Detection(DetectionStatus.DETECTION_STOPPED), HomeNotice.NotificationsMissing),
            reduce(all.copy(notifications = false)),
        )
        assertEquals(
            listOf(HomeNotice.Detection(DetectionStatus.DETECTION_STOPPED), HomeNotice.BatteryHint),
            reduce(all.copy(batteryExemption = false)),
        )
    }

    @Test
    fun noIntentionCoexistsWithOtherNoticesAndNeverBlocksThem() {
        val out = reduce(PermissionsState(false, false, false, false), apps = 0, intentions = 0, d = DetectionStatus.PERMISSION_MISSING, pending = true)
        assertEquals(
            listOf(
                HomeNotice.ContinueSetup,
                HomeNotice.Detection(DetectionStatus.PERMISSION_MISSING),
                HomeNotice.NoApps,
                HomeNotice.NotificationsMissing,
                HomeNotice.BatteryHint,
                HomeNotice.NoIntention,
            ),
            out,
        )
    }

    @Test
    fun truthTableOverAllPermissionCombinations() {
        for (bits in 0 until 16) {
            val p = PermissionsState(bits and 1 != 0, bits and 2 != 0, bits and 4 != 0, bits and 8 != 0)
            val out = reduce(p, apps = 2, intentions = 0, d = DetectionStatus.DETECTION_STOPPED)
            assertEquals(!p.notifications, HomeNotice.NotificationsMissing in out, "bits=$bits")
            assertEquals(!p.batteryExemption, HomeNotice.BatteryHint in out, "bits=$bits")
            assertTrue(HomeNotice.NoIntention in out, "bits=$bits")
            assertEquals(1, out.count { it is HomeNotice.Detection }, "exactly one detection state, bits=$bits")
        }
    }

    // --- Onboarding progress (resume from the first unresolved step, 2.8) ---

    @Test
    fun freshProgressStartsAtWelcome() {
        assertEquals(OnboardingStep.WELCOME, OnboardingProgress().firstUnresolved())
    }

    @Test
    fun resumeGoesToFirstUnresolvedEvenWhenLaterStepsAreResolved() {
        val p = OnboardingProgress()
            .with(OnboardingStep.WELCOME, StepResult.DONE)
            .with(OnboardingStep.NOTIFICATIONS, StepResult.NOT_GRANTED)
        assertEquals(OnboardingStep.USAGE_ACCESS, p.firstUnresolved())
        assertFalse(p.isComplete())
    }

    @Test
    fun anyResultResolvesAStepAndAllResolvedIsComplete() {
        var p = OnboardingProgress()
        OnboardingStep.entries.forEachIndexed { index, step ->
            p = p.with(step, StepResult.entries[index % StepResult.entries.size])
        }
        assertTrue(p.isComplete())
        assertNull(p.firstUnresolved())
    }

    @Test
    fun deniedPermissionStillLetsTheFlowContinue() {
        assertEquals(StepResult.NOT_GRANTED, OnboardingProgress.permissionResult(false))
        assertEquals(StepResult.GRANTED, OnboardingProgress.permissionResult(true))
        val p = OnboardingProgress().with(OnboardingStep.WELCOME, StepResult.DONE).with(OnboardingStep.USAGE_ACCESS, StepResult.NOT_GRANTED)
        assertEquals(OnboardingStep.NOTIFICATIONS, p.firstUnresolved())
    }
}
