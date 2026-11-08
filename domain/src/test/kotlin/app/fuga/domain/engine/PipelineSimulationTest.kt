package app.fuga.domain.engine

import app.fuga.domain.limits.LimitsPolicy
import app.fuga.domain.model.Decision
import app.fuga.domain.model.DecisionInput
import app.fuga.domain.model.IntentionRef
import app.fuga.domain.model.Language
import app.fuga.domain.model.LimitsState
import app.fuga.domain.model.SessionFacts
import app.fuga.domain.model.UserResponse
import app.fuga.domain.support.Fixtures
import app.fuga.domain.support.ZONES
import app.fuga.domain.support.instantMs
import app.fuga.domain.support.propRandom
import app.fuga.domain.support.validSettings
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

/**
 * Pipeline simulator (design.md, "Testing Strategy"): `decide` + `LimitsPolicy.onDecision/onResponse` over generated
 * Sessions, responses and a simulated clock. A decision is recorded (limits advanced, Session marked invited) before
 * its response, as the InvitationCoordinator does.
 */
class PipelineSimulationTest {
    private val policy = LimitsPolicy()

    // Feature: fuga-mvp, Property 5: At most one Invitation per Session
    // **Validates: Requirements 4.5, 8.2, 10.12**
    @Test
    fun property5_atMostOneInvitationPerSession() = propRandom { r ->
        val zone = ZONES.random(r)
        val settings = r.validSettings()
        var now = r.instantMs()
        var state = LimitsState()
        repeat(r.nextInt(1, 6)) { sessionIndex ->
            var invited = false // persisted `invited` flag of this Session
            var invites = 0
            repeat(r.nextInt(1, 12)) { // evaluations of the same Session (reprocessing after restarts, retries)
                now += r.nextLong(0, 90_000)
                val d = Fixtures.engine().decide(input(now, zone, settings, state, invited, sessionIndex))
                if (d is Decision.Invite) {
                    invites++
                    invited = true
                    state = policy.onDecision(state, d.content.offeredIntentionId, now, zone)
                }
            }
            assertTrue(invites <= 1, "more than one Invitation in a Session")
            now += r.nextLong(0, 3_600_000)
        }
    }

    // Feature: fuga-mvp, Property 6: Daily cap
    // **Validates: Requirements 8.3, 10.12**
    @Test
    fun property6_dailyCap() = propRandom { r ->
        val zone = ZONES.random(r)
        val settings = r.validSettings()
        var now = r.instantMs()
        var state = LimitsState()
        val perDate = HashMap<String, Int>()
        repeat(r.nextInt(5, 60)) { i ->
            now += r.nextLong(60_000, 6L * 3_600_000)
            val d = Fixtures.engine().decide(input(now, zone, settings, state, false, i))
            if (d is Decision.Invite) {
                val date = policy.dateKey(now, zone)
                perDate.merge(date, 1, Int::plus)
                state = policy.onDecision(state, d.content.offeredIntentionId, now, zone)
                val response = UserResponse.entries.random(r)
                state = policy.onResponse(state, response, now + r.nextLong(1_000, 120_000), zone, settings)
            }
        }
        for ((date, count) in perDate) assertTrue(count <= settings.dailyCap, "cap ${settings.dailyCap} exceeded on $date: $count")
    }

    private fun input(now: Long, zone: java.time.ZoneId, settings: app.fuga.domain.model.LimitsSettings, state: LimitsState, invited: Boolean, i: Int) =
        DecisionInput(
            session = SessionFacts("session-$i", "pkg.app", "App", 7_200, invited), thresholdSeconds = 900,
            intentions = listOf(IntentionRef(1, "Read", true), IntentionRef(2, "Walk", true), IntentionRef(3, "Call", false)),
            preferredIntentionId = null, limits = state, settings = settings, nowMs = now, zone = zone,
            language = Language.ES, demo = false,
        ).also { assertEquals(7_200, it.session.durationSeconds) }
}
