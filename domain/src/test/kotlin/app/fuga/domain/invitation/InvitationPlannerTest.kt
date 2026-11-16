package app.fuga.domain.invitation

import app.fuga.domain.limits.LimitsPolicy
import app.fuga.domain.model.IntentionRef
import app.fuga.domain.model.Language
import app.fuga.domain.model.LimitsSettings
import app.fuga.domain.model.LimitsState
import app.fuga.domain.model.SelectionSource
import app.fuga.domain.model.SkipReason
import app.fuga.domain.model.ThresholdConfig
import app.fuga.domain.support.Fixtures
import app.fuga.domain.support.UTC
import app.fuga.domain.support.prop
import app.fuga.domain.support.propRandom
import app.fuga.domain.validation.ThresholdValidator
import io.kotest.property.Arb
import io.kotest.property.arbitrary.int
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNotEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import java.time.Instant

class InvitationPlannerTest {
    private val policy = LimitsPolicy()
    private val planner = InvitationPlanner(Fixtures.engine())
    private val noon = Instant.parse("2026-06-01T12:00:00Z").toEpochMilli()
    private val read = IntentionRef(1, "Read ten pages", true)
    private val walk = IntentionRef(2, "Take a walk", true)

    private fun request(
        duration: Long = 900, threshold: Long = 900, now: Long = noon, limits: LimitsState = LimitsState(),
        intentions: List<IntentionRef> = listOf(read, walk), preferred: Long? = null, invited: Boolean = false,
        settings: LimitsSettings = LimitsSettings(), demo: Boolean = false,
    ) = EvaluationRequest(
        sessionKey = SessionKeys.of("pkg.app", 1_000), appId = "pkg.app", appDisplayName = "Feed",
        durationSeconds = duration, thresholdSeconds = threshold, alreadyInvited = invited, intentions = intentions,
        preferredIntentionId = preferred, limits = limits, settings = settings, nowMs = now, zone = UTC,
        language = Language.EN, demo = demo,
    )

    @Test
    fun sessionKeyIsStableDistinctAndHoldsNoAppId() {
        val k = SessionKeys.of("pkg.app", 1_000)
        assertEquals(k, SessionKeys.of("pkg.app", 1_000))
        assertNotEquals(k, SessionKeys.of("pkg.app", 1_001))
        assertNotEquals(k, SessionKeys.of("pkg.other", 1_000))
        assertEquals(64, k.length)
        assertFalse(k.contains("pkg"))
    }

    @Test
    fun theThresholdIsReachedWhenTheDurationIsEqualAndNotOneSecondBefore() {
        assertTrue(planner.plan(request(duration = 900, threshold = 900)) is Plan.Invite)
        assertEquals(SkipReason.NOT_PROLONGED, (planner.plan(request(duration = 899, threshold = 900)) as Plan.Skip).reason)
        assertTrue(planner.plan(request(duration = 15, threshold = 15, demo = true)) is Plan.Invite)
        assertEquals(SkipReason.NOT_PROLONGED, (planner.plan(request(duration = 14, threshold = 15, demo = true)) as Plan.Skip).reason)
    }

    @Test
    fun anInviteCarriesTheDraftAndTheAdvancedLimitState() {
        val plan = planner.plan(request(demo = true)) as Plan.Invite
        assertEquals(SessionKeys.of("pkg.app", 1_000), plan.draft.sessionKey)
        assertEquals(noon, plan.draft.decidedAtMs)
        assertEquals("2026-06-01", plan.draft.localDay)
        assertEquals("pkg.app", plan.draft.appId)
        assertEquals(900L, plan.draft.sessionDurationSeconds)
        assertEquals(plan.content.offeredIntentionId, plan.draft.offeredIntentionId)
        assertTrue(plan.draft.demo)
        assertEquals(1, plan.limitsAfter.dailyCount)
        assertEquals("2026-06-01", plan.limitsAfter.dailyDateKey)
        assertEquals(plan.content.offeredIntentionId, plan.limitsAfter.lastOfferedIntentionId)
        assertFalse(plan.draft.toString().contains("pkg.app"))
    }

    @Test
    fun aSkipHasNoDraftAndNoLimitChange() {
        val key = policy.dateKey(noon, UTC)
        val skips = listOf(
            request(limits = LimitsState(pausedUntilMs = noon + 1)) to SkipReason.PAUSE_ACTIVE,
            request(now = Instant.parse("2026-06-01T23:00:00Z").toEpochMilli()) to SkipReason.QUIET_HOURS,
            request(limits = LimitsState(dailyCount = 3, dailyDateKey = key)) to SkipReason.DAILY_CAP,
            request(limits = LimitsState(consecutiveRejections = 3, rejectionsDateKey = key)) to SkipReason.REJECTION_SPACING,
            request(invited = true) to SkipReason.ALREADY_INVITED_IN_SESSION,
            request(intentions = emptyList()) to SkipReason.NO_ACTIVE_INTENTION,
        )
        for ((r, reason) in skips) assertEquals(reason, (planner.plan(r) as Plan.Skip).reason)
    }

    @Test
    fun quietHoursAcrossMidnightBlockAtBothSides() {
        for (t in listOf("2026-06-01T23:30:00Z", "2026-06-02T01:00:00Z", "2026-06-02T07:59:59Z")) {
            val plan = planner.plan(request(now = Instant.parse(t).toEpochMilli()))
            assertEquals(SkipReason.QUIET_HOURS, (plan as Plan.Skip).reason)
        }
        assertTrue(planner.plan(request(now = Instant.parse("2026-06-02T08:00:00Z").toEpochMilli())) is Plan.Invite)
    }

    @Test
    fun preferredIsUsedWhenActiveAndRotationNeverRepeatsTheLastOffered() {
        val preferred = planner.plan(request(preferred = 2)) as Plan.Invite
        assertEquals(SelectionSource.PREFERRED, preferred.content.selectionSource)
        assertEquals(2L, preferred.draft.offeredIntentionId)
        val rotated = planner.plan(request(limits = LimitsState(lastOfferedIntentionId = 1))) as Plan.Invite
        assertEquals(SelectionSource.ROTATION, rotated.content.selectionSource)
        assertEquals(2L, rotated.draft.offeredIntentionId)
        val only = planner.plan(request(intentions = listOf(read), limits = LimitsState(lastOfferedIntentionId = 1))) as Plan.Invite
        assertEquals(1L, only.draft.offeredIntentionId)
    }

    // Feature: fuga-mvp, Property 22: Effective Threshold and Demo mark
    // **Validates: Requirements 11.1, 11.3, 11.4, 11.8**
    @Test
    fun property22_effectiveThresholdIsDemoIffDemoModeAndThePersonValueIsNeverChanged() {
        val config = ThresholdConfig()
        val v = ThresholdValidator(config)
        prop(Arb.int(config.minMinutes..config.maxMinutes)) { minutes ->
            assertEquals(config.demoThresholdSeconds, v.effectiveThresholdSeconds(minutes, demoMode = true))
            assertEquals(minutes * 60L, v.effectiveThresholdSeconds(minutes, demoMode = false))
            // On, off, on, off: the Person's value comes back exactly.
            v.effectiveThresholdSeconds(minutes, demoMode = true)
            assertEquals(minutes * 60L, v.effectiveThresholdSeconds(minutes, demoMode = false))
            // The Demo value is never a normal Threshold.
            assertFalse(v.isValidNormalMinutes((config.demoThresholdSeconds / 60).toInt()))
        }
    }

    // Feature: fuga-mvp, Property 22 (record mark): every record generated with the mode on has demo = true.
    // **Validates: Requirements 11.8**
    @Test
    fun property22_theDemoMarkOfTheRecordEqualsTheModeAtDecisionTime() = propRandom { r ->
        val demo = r.nextBoolean()
        val threshold = if (demo) 15L else r.nextInt(5, 121) * 60L
        val plan = planner.plan(request(duration = threshold + r.nextLong(0, 100), threshold = threshold, demo = demo))
        assertEquals(demo, (plan as Plan.Invite).draft.demo)
    }

    // Feature: fuga-mvp, Property 4 (planner side): a blocked input gives a Skip and the plan has no effect to apply.
    // **Validates: Requirements 6.3, 8.1, 6.12**
    @Test
    fun aBlockedPlanIsAlwaysASkipWithNoDraft() = propRandom { r ->
        val now = noon + r.nextLong(0, 86_400_000L)
        val key = policy.dateKey(now, UTC)
        val limits = LimitsState(dailyCount = 3, dailyDateKey = key)
        val plan = planner.plan(request(now = now, limits = limits, duration = 900 + r.nextLong(0, 5_000)))
        assertTrue(plan is Plan.Skip)
        assertNull((plan as? Plan.Invite)?.draft)
    }
}
