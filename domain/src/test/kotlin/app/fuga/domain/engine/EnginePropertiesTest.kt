package app.fuga.domain.engine

import app.fuga.domain.model.Decision
import app.fuga.domain.model.DecisionInput
import app.fuga.domain.model.SelectionSource
import app.fuga.domain.model.SkipReason
import app.fuga.domain.support.Fixtures
import app.fuga.domain.support.decisionInput
import app.fuga.domain.support.permissiveInput
import app.fuga.domain.support.propRandom
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNotEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import java.time.Instant

/** Independent oracle for the first blocking limit (written from the design text, not from LimitsPolicy). */
fun oracleBlock(i: DecisionInput): SkipReason? {
    val z = Instant.ofEpochMilli(i.nowMs).atZone(i.zone)
    val today = z.toLocalDate().toString()
    val t = z.toLocalTime()
    val s = i.limits
    val paused = s.pausedUntilMs?.let { i.nowMs < it } ?: false
    val qs = i.settings.quietStart
    val qe = i.settings.quietEnd
    val quiet = if (qs < qe) (t >= qs && t < qe) else (t >= qs || t < qe)
    val daily = if (s.dailyDateKey == today) s.dailyCount else 0
    val rej = if (s.rejectionsDateKey == today) s.consecutiveRejections else 0
    return when {
        paused -> SkipReason.PAUSE_ACTIVE
        quiet -> SkipReason.QUIET_HOURS
        daily >= i.settings.dailyCap -> SkipReason.DAILY_CAP
        rej >= 3 -> SkipReason.REJECTION_SPACING
        i.session.alreadyInvited -> SkipReason.ALREADY_INVITED_IN_SESSION
        else -> null
    }
}

class EnginePropertiesTest {

    // Feature: fuga-mvp, Property 1: Engine determinism
    // **Validates: Requirements 6.8, 6.9**
    @Test
    fun property1_determinism() = propRandom { r ->
        val input = if (r.nextBoolean()) r.decisionInput() else r.permissiveInput()
        val a = Fixtures.engine().decide(input)
        val b = Fixtures.engine().decide(input)
        assertEquals(a, b)
        if (a is Decision.Invite && b is Decision.Invite) {
            assertEquals(a.content.body.toByteArray(Charsets.UTF_8).toList(), b.content.body.toByteArray(Charsets.UTF_8).toList())
        }
    }

    // Feature: fuga-mvp, Property 2: Prolonged if and only if duration >= Threshold
    // **Validates: Requirements 6.1**
    @Test
    fun property2_prolongedIffDurationReachesThreshold() = propRandom { r ->
        val thresholdMinutes = r.nextLong(1, 200)
        val base = r.decisionInput(thresholdSeconds = thresholdMinutes * 60)
        val duration = listOf(thresholdMinutes * 60, thresholdMinutes * 60 - 1, thresholdMinutes * 60 + 1, r.nextLong(0, thresholdMinutes * 120 + 3)).random(r)
        val input = base.copy(session = base.session.copy(durationSeconds = duration))
        val d = Fixtures.engine().decide(input)
        val facts = if (d is Decision.Invite) d.facts else (d as Decision.Skip).facts
        val expected = duration / 60 >= thresholdMinutes
        assertEquals(expected, duration >= thresholdMinutes * 60)
        assertEquals(expected, facts.reachedThreshold)
        if (!expected) assertEquals(Decision.Skip(SkipReason.NOT_PROLONGED, facts), d)
    }

    // Feature: fuga-mvp, Property 3: Verifiable facts are complete and coherent
    // **Validates: Requirements 6.2, 6.12**
    @Test
    fun property3_factsAreCompleteAndCoherent() = propRandom { r ->
        val input = if (r.nextBoolean()) r.decisionInput() else r.permissiveInput()
        val d = Fixtures.engine().decide(input)
        val facts = if (d is Decision.Invite) d.facts else (d as Decision.Skip).facts
        assertEquals(input.session.appId, facts.appId)
        assertEquals(input.session.appDisplayName, facts.appDisplayName)
        assertEquals(input.session.durationSeconds, facts.durationSeconds)
        assertEquals(input.session.durationSeconds / 60, facts.durationMinutes)
        assertEquals(input.thresholdSeconds / 60, facts.thresholdMinutes)
        assertEquals(input.session.durationSeconds >= input.thresholdSeconds, facts.reachedThreshold)
    }

    // Feature: fuga-mvp, Property 4: Limit order and precedence
    // **Validates: Requirements 8.1, 6.3, 6.12**
    @Test
    fun property4_limitOrderAndNoSelectionWhenBlocked() = propRandom { r ->
        val base = r.decisionInput()
        val input = base.copy(session = base.session.copy(durationSeconds = base.thresholdSeconds + r.nextLong(0, 100)))
        val spy = Fixtures.spy()
        val d = Fixtures.engine(spy).decide(input)
        val blocked = oracleBlock(input)
        if (blocked != null) {
            assertEquals(blocked, (d as Decision.Skip).reason)
            assertEquals(0, spy.calls)
        } else {
            val active = input.intentions.any { it.active }
            if (active) {
                assertTrue(d is Decision.Invite)
                assertEquals(1, spy.calls)
            } else {
                assertEquals(SkipReason.NO_ACTIVE_INTENTION, (d as Decision.Skip).reason)
                assertEquals(0, spy.calls)
            }
        }
    }

    // Feature: fuga-mvp, Property 10: The same Intention is not repeated consecutively
    // **Validates: Requirements 8.9, 6.5, 10.12**
    @Test
    fun property10_noConsecutiveRepeat() = propRandom { r ->
        val input = r.permissiveInput()
        val d = Fixtures.engine().decide(input)
        val active = input.intentions.filter { it.active }
        if (d is Decision.Invite) {
            val last = input.limits.lastOfferedIntentionId
            if (active.size > 1) assertNotEquals(last, d.content.offeredIntentionId)
            if (active.size == 1) assertEquals(active.single().id, d.content.offeredIntentionId)
            assertTrue(active.any { it.id == d.content.offeredIntentionId })
        } else {
            assertTrue(active.isEmpty())
        }
    }

    // Feature: fuga-mvp, Property 11: Selection offers only active Intentions and honors the preferred one
    // **Validates: Requirements 6.4, 6.5, 5.6**
    @Test
    fun property11_selectionHonorsPreferred() = propRandom { r ->
        val input = r.permissiveInput()
        val d = Fixtures.engine().decide(input)
        val active = input.intentions.filter { it.active }
        if (d !is Decision.Invite) return@propRandom
        assertTrue(active.any { it.id == d.content.offeredIntentionId })
        val preferred = active.firstOrNull { it.id == input.preferredIntentionId }
        val last = input.limits.lastOfferedIntentionId
        if (preferred != null && (preferred.id != last || active.size == 1)) {
            assertEquals(preferred.id, d.content.offeredIntentionId)
            assertEquals(SelectionSource.PREFERRED, d.content.selectionSource)
        } else {
            assertEquals(SelectionSource.ROTATION, d.content.selectionSource)
        }
        if (preferred != null && preferred.id == last && active.size > 1) assertNotEquals(last, d.content.offeredIntentionId)
    }

    // Feature: fuga-mvp, Property 25: No Invitation without an active Intention
    // **Validates: Requirements 6.7, 10.12**
    @Test
    fun property25_noInvitationWithoutActiveIntention() = propRandom { r ->
        val base = if (r.nextBoolean()) r.decisionInput() else r.permissiveInput()
        val ints = if (r.nextBoolean()) emptyList() else base.intentions.map { it.copy(active = false) }
        val input = base.copy(intentions = ints, preferredIntentionId = base.preferredIntentionId)
        val spy = Fixtures.spy()
        val d = Fixtures.engine(spy).decide(input)
        assertFalse(d is Decision.Invite)
        assertEquals(0, spy.calls)
        val prolonged = input.session.durationSeconds >= input.thresholdSeconds
        val expected = when {
            !prolonged -> SkipReason.NOT_PROLONGED
            else -> oracleBlock(input) ?: SkipReason.NO_ACTIVE_INTENTION
        }
        assertEquals(expected, (d as Decision.Skip).reason)
    }

    // Supports Property 5: alreadyInvited true never gives an Invite
    // **Validates: Requirements 4.5, 8.2**
    @Test
    fun alreadyInvitedNeverInvites() = propRandom { r ->
        val base = r.permissiveInput()
        val input = base.copy(session = base.session.copy(alreadyInvited = true))
        val d = Fixtures.engine().decide(input)
        assertEquals(SkipReason.ALREADY_INVITED_IN_SESSION, (d as Decision.Skip).reason)
    }
}
