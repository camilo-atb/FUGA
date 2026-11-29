package app.fuga.domain.invitation

import app.fuga.domain.limits.LimitsBook
import app.fuga.domain.model.IntentionRef
import app.fuga.domain.model.Language
import app.fuga.domain.model.LimitProfiles
import app.fuga.domain.model.LimitsSettings
import app.fuga.domain.model.LimitsState
import app.fuga.domain.model.SkipReason
import app.fuga.domain.support.Fixtures
import app.fuga.domain.support.UTC
import app.fuga.domain.support.instantMs
import app.fuga.domain.support.limitsState
import app.fuga.domain.support.propRandom
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import java.time.Instant

/** D32-N4: no Invitation while a Rato is active, in both profiles, with no effect on limits or records. */
class RatoPlannerTest {
    private val planner = InvitationPlanner(Fixtures.engine())
    private val noon = Instant.parse("2026-06-01T12:00:00Z").toEpochMilli()
    private val active = IntentionRef(1, "Read ten pages", true)

    private fun request(
        duration: Long = 900, threshold: Long = 900, ratoActive: Boolean = true, demo: Boolean = false,
        intentions: List<IntentionRef> = listOf(active), limits: LimitsState = LimitsState(), now: Long = noon, invited: Boolean = false,
    ) = EvaluationRequest(
        sessionKey = SessionKeys.of("pkg.app", 1_000), appId = "pkg.app", appDisplayName = "Feed",
        durationSeconds = duration, thresholdSeconds = threshold, alreadyInvited = invited, intentions = intentions,
        preferredIntentionId = null, limits = limits, settings = LimitsSettings(), nowMs = now, zone = UTC,
        language = Language.EN, demo = demo, ratoActive = ratoActive,
    )

    private fun reason(r: EvaluationRequest) = (planner.plan(r) as Plan.Skip).reason

    @Test
    fun withARatoActiveAProlongedSessionWithAnIntentionSkipsWithRatoActive() {
        assertEquals(SkipReason.RATO_ACTIVE, reason(request()))
        assertEquals(SkipReason.RATO_ACTIVE, reason(request(demo = true, duration = 15, threshold = 15)), "also in Demo_Mode")
    }

    @Test
    fun withoutARatoTheSameRequestInvites() {
        assertTrue(planner.plan(request(ratoActive = false)) is Plan.Invite)
        assertTrue(planner.plan(request(ratoActive = false, demo = true, duration = 15, threshold = 15)) is Plan.Invite)
    }

    @Test
    fun notProlongedAndNoActiveIntentionKeepTheirReasonsBeforeRatoActive() {
        assertEquals(SkipReason.NOT_PROLONGED, reason(request(duration = 899)))
        assertEquals(SkipReason.NO_ACTIVE_INTENTION, reason(request(intentions = emptyList())))
        assertEquals(SkipReason.NO_ACTIVE_INTENTION, reason(request(intentions = listOf(IntentionRef(1, "x", false)))))
    }

    @Test
    fun ratoActiveComesBeforeTheLimits() {
        val paused = LimitsState(pausedUntilMs = noon + 3_600_000)
        assertEquals(SkipReason.RATO_ACTIVE, reason(request(limits = paused)))
        assertEquals(SkipReason.RATO_ACTIVE, reason(request(invited = true)))
        val quiet = Instant.parse("2026-06-01T23:00:00Z").toEpochMilli()
        assertEquals(SkipReason.RATO_ACTIVE, reason(request(now = quiet)))
    }

    @Test
    fun theThresholdBoundaryStillAppliesWithARato() {
        assertEquals(SkipReason.RATO_ACTIVE, reason(request(duration = 900, threshold = 900)))
        assertEquals(SkipReason.NOT_PROLONGED, reason(request(duration = 899, threshold = 900)))
    }

    @Test
    fun theBookEntryPointAlsoSkipsAndReadsTheModeProfile() {
        val skip = planner.plan(request(demo = true, duration = 20, threshold = 15), LimitsBook(), LimitProfiles({ LimitsSettings() })) as Plan.Skip
        assertEquals(SkipReason.RATO_ACTIVE, skip.reason)
    }

    // Feature: fuga-mvp, Property 29: while a Rato is active no request ever yields an Invitation
    // **Validates: Requirements 18.12, 6.7, 10.17**
    @Test
    fun property29_noInvitationWhileARatoIsActive() = propRandom { r ->
        val zone = UTC
        val now = r.instantMs()
        val ids = listOf(1L, 2L, 3L).take(r.nextInt(0, 4))
        val intentions = ids.map { IntentionRef(it, "t$it", r.nextBoolean()) }
        val limits = r.limitsState(now, zone, ids)
        val threshold = r.nextLong(1, 3_600)
        val duration = r.nextLong(0, 7_200)
        val request = request(
            duration = duration, threshold = threshold, demo = r.nextBoolean(), intentions = intentions, limits = limits,
            now = now, invited = r.nextBoolean(),
        )
        val skip = planner.plan(request) as Plan.Skip
        val expected = when {
            duration < threshold -> SkipReason.NOT_PROLONGED
            intentions.none { it.active } -> SkipReason.NO_ACTIVE_INTENTION
            else -> SkipReason.RATO_ACTIVE
        }
        assertEquals(expected, skip.reason)
        // The request is a value: the limit state the caller holds is untouched because a Skip has no limitsAfter.
        assertEquals(limits, request.limits)
    }
}
