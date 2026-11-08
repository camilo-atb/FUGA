package app.fuga.domain.limits

import app.fuga.domain.engine.oracleBlock
import app.fuga.domain.model.Decision
import app.fuga.domain.model.IntentionRef
import app.fuga.domain.model.Language
import app.fuga.domain.model.LimitsSettings
import app.fuga.domain.model.LimitsState
import app.fuga.domain.model.SessionFacts
import app.fuga.domain.model.DecisionInput
import app.fuga.domain.model.SettingsValidation
import app.fuga.domain.model.SkipReason
import app.fuga.domain.model.UserResponse
import app.fuga.domain.support.UTC
import app.fuga.domain.support.ZONES
import app.fuga.domain.support.Fixtures
import app.fuga.domain.support.instantMs
import app.fuga.domain.support.permissiveInput
import app.fuga.domain.support.propRandom
import app.fuga.domain.support.quietInterval
import app.fuga.domain.support.validSettings
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import java.time.Instant
import java.time.LocalTime
import java.time.ZoneId

class LimitsPropertiesTest {
    private val policy = LimitsPolicy()

    private fun prolonged(now: Long, zone: ZoneId, settings: LimitsSettings, state: LimitsState, invited: Boolean = false): DecisionInput =
        DecisionInput(
            session = SessionFacts("k", "pkg.app", "App", 7_200, invited), thresholdSeconds = 900,
            intentions = listOf(IntentionRef(1, "Read", true), IntentionRef(2, "Walk", true)), preferredIntentionId = null,
            limits = state, settings = settings, nowMs = now, zone = zone, language = Language.EN, demo = false,
        )

    // Feature: fuga-mvp, Property 7: Quiet hours, including midnight crossing
    // **Validates: Requirements 8.4, 10.12**
    @Test
    fun property7_quietHours() = propRandom { r ->
        val (start, end) = if (r.nextInt(3) == 0) {
            // arbitrary start != end, not restricted by the validation range
            val s = LocalTime.ofSecondOfDay(r.nextInt(1440) * 60L)
            var e = LocalTime.ofSecondOfDay(r.nextInt(1440) * 60L)
            if (e == s) e = s.plusMinutes(1)
            s to e
        } else r.quietInterval()
        val t = LocalTime.ofSecondOfDay(r.nextLong(0, 86_400))
        val expected = if (start < end) t >= start && t < end else t >= start || t < end
        assertEquals(expected, QuietHours.contains(start, end, t))
        // The decision at that local time is never an Invite when inside.
        val day = Instant.ofEpochMilli(r.instantMs()).atZone(UTC).toLocalDate()
        val now = day.atTime(t).atZone(UTC).toInstant().toEpochMilli()
        val settings = LimitsSettings(3, start, end, 60)
        val d = Fixtures.engine().decide(prolonged(now, UTC, settings, LimitsState()))
        if (expected) assertEquals(SkipReason.QUIET_HOURS, (d as Decision.Skip).reason) else assertTrue(d is Decision.Invite)
    }

    // Feature: fuga-mvp, Property 8: Pause
    // **Validates: Requirements 8.5, 8.6, 7.9, 10.12**
    @Test
    fun property8_pause() = propRandom { r ->
        val zone = ZONES.random(r)
        val now = r.instantMs()
        val settings = r.validSettings()
        val existing = when (r.nextInt(3)) { 0 -> null; 1 -> now + r.nextLong(1, 20_000_000); else -> now - r.nextLong(0, 1_000_000) }
        val state = LimitsState(dailyCount = 1, dailyDateKey = policy.dateKey(now, zone), consecutiveRejections = 2, rejectionsDateKey = policy.dateKey(now, zone), pausedUntilMs = existing)
        val effectiveExisting = existing?.takeIf { now < it }

        // Engine: inside a Pause the result is not an Invite.
        val blockedInput = prolonged(now, zone, settings, state)
        if (effectiveExisting != null) assertEquals(SkipReason.PAUSE_ACTIVE, (Fixtures.engine().decide(blockedInput) as Decision.Skip).reason)

        // Person-chosen Pause.
        val chosen = policy.pause(state, PauseKind.PERSON_CHOSEN, now, zone, settings)
        assertEquals(maxOf(effectiveExisting ?: Long.MIN_VALUE, now + settings.pauseMinutes * 60_000L), chosen.pausedUntilMs)
        // Until the end of the day: first instant whose local date differs (independent search).
        val eod = policy.pause(state, PauseKind.END_OF_DAY, now, zone, settings)
        assertEquals(maxOf(effectiveExisting ?: Long.MIN_VALUE, firstInstantOfNextLocalDay(now, zone)), eod.pausedUntilMs)
        // A longer Pause is never shortened.
        val longer = policy.pause(eod, PauseKind.PERSON_CHOSEN, now, zone, settings)
        assertTrue(longer.pausedUntilMs!! >= eod.pausedUntilMs!!)
        // Later: fixed 60 minutes whatever the configured pause, counters unchanged.
        val other = settings.copy(pauseMinutes = if (settings.pauseMinutes == 15) 240 else 15)
        val later = policy.onResponse(state, UserResponse.LATER, now, zone, settings)
        val later2 = policy.onResponse(state, UserResponse.LATER, now, zone, other)
        assertEquals(later, later2)
        assertEquals(maxOf(effectiveExisting ?: Long.MIN_VALUE, now + 3_600_000L), later.pausedUntilMs)
        assertEquals(state.consecutiveRejections, later.consecutiveRejections)
        assertEquals(state.rejectionsDateKey, later.rejectionsDateKey)
        assertEquals(state.dailyCount, later.dailyCount)
        // Cancel: first evaluation is not blocked by Pause; other limits still apply.
        val cancelled = policy.cancelPause(eod)
        assertNull(cancelled.pausedUntilMs)
        assertTrue(policy.firstBlock(cancelled, settings, now, zone, false) != SkipReason.PAUSE_ACTIVE)
    }

    private fun firstInstantOfNextLocalDay(now: Long, zone: ZoneId): Long {
        val today = Instant.ofEpochMilli(now).atZone(zone).toLocalDate()
        var lo = now
        var hi = now + 40L * 3_600_000L
        while (hi - lo > 1) {
            val mid = (lo + hi) / 2
            if (Instant.ofEpochMilli(mid).atZone(zone).toLocalDate() == today) lo = mid else hi = mid
        }
        return hi
    }

    // Feature: fuga-mvp, Property 9: Rejection spacing
    // **Validates: Requirements 8.7, 8.8, 7.9, 7.10, 7.11, 7.12, 7.15**
    @Test
    fun property9_rejectionSpacing() = propRandom { r ->
        val zone = ZONES.random(r)
        val settings = r.validSettings()
        var now = r.instantMs()
        var state = LimitsState()
        var oracleCount = 0
        var oracleDate: String? = null
        repeat(r.nextInt(1, 15)) {
            now += if (r.nextInt(3) == 0) r.nextLong(0, 30L * 3_600_000) else r.nextLong(0, 600_000)
            val response = UserResponse.entries.random(r)
            state = policy.onResponse(state, response, now, zone, settings)
            val date = Instant.ofEpochMilli(now).atZone(zone).toLocalDate().toString()
            when (response) {
                UserResponse.NOT_NOW, UserResponse.IGNORED -> {
                    if (date != oracleDate) oracleCount = 0
                    oracleCount++
                    oracleDate = date
                }
                UserResponse.ACCEPTED -> { oracleCount = 0; oracleDate = date }
                else -> Unit
            }
            val check = now + r.nextLong(0, 3_000_000)
            val checkDate = Instant.ofEpochMilli(check).atZone(zone).toLocalDate().toString()
            val expected = if (oracleDate == checkDate) oracleCount else 0
            assertEquals(expected, policy.effective(state, check, zone).consecutiveRejections)
            if (expected >= 3) {
                assertTrue(policy.firstBlock(state, settings, check, zone, false) != null)
                val d = Fixtures.engine().decide(prolonged(check, zone, settings, state))
                assertFalse(d is Decision.Invite)
                // Still blocked until 00:00:00 local of the next day, free of Rejection spacing right after.
                val next = firstInstantOfNextLocalDay(check, zone)
                assertEquals(0, policy.effective(state, next, zone).consecutiveRejections)
                assertEquals(expected, policy.effective(state, next - 1, zone).consecutiveRejections)
            }
        }
    }

    // Feature: fuga-mvp, Property 12: Limits cannot be disabled through settings
    // **Validates: Requirements 8.10, 8.11, 11.7**
    @Test
    fun property12_settingsValidation() = propRandom { r ->
        val s = LocalTime.ofSecondOfDay(r.nextInt(1440) * 60L)
        val e = if (r.nextInt(8) == 0) s else LocalTime.ofSecondOfDay(r.nextInt(1440) * 60L)
        val proposed = LimitsSettings(r.nextInt(-2, 10), s, e, r.nextInt(0, 300))
        val lengthMin = if (s == e) 0 else minutes(s, e)
        val expectedOk = proposed.dailyCap in 1..6 && s != e && lengthMin in 60..720 && proposed.pauseMinutes in 15..240
        val result = LimitsSettings.validate(proposed)
        assertEquals(expectedOk, result is SettingsValidation.Accepted)
        if (result is SettingsValidation.Accepted) {
            assertEquals(proposed, result.settings)
            // Accepted settings still block (Properties 6, 7, 8, 9), in UTC at known instants.
            val day = Instant.ofEpochMilli(r.instantMs()).atZone(UTC).toLocalDate()
            val outside = day.atTime(e).atZone(UTC).toInstant().toEpochMilli()
            val inside = day.atTime(s).atZone(UTC).toInstant().toEpochMilli()
            val key = policy.dateKey(outside, UTC)
            val engine = Fixtures.engine()
            val atCap = LimitsState(dailyCount = proposed.dailyCap, dailyDateKey = key)
            assertEquals(SkipReason.DAILY_CAP, (engine.decide(prolonged(outside, UTC, proposed, atCap)) as Decision.Skip).reason)
            val spaced = LimitsState(consecutiveRejections = 3, rejectionsDateKey = key)
            assertEquals(SkipReason.REJECTION_SPACING, (engine.decide(prolonged(outside, UTC, proposed, spaced)) as Decision.Skip).reason)
            val paused = LimitsState(pausedUntilMs = outside + 1)
            assertEquals(SkipReason.PAUSE_ACTIVE, (engine.decide(prolonged(outside, UTC, proposed, paused)) as Decision.Skip).reason)
            assertEquals(SkipReason.QUIET_HOURS, (engine.decide(prolonged(inside, UTC, proposed, LimitsState())) as Decision.Skip).reason)
        }
    }

    // Supports Property 21 (zone in effect at evaluation time)
    // **Validates: Requirements 8.12, 8.3, 8.7**
    @Test
    fun zoneChangeKeepsStoredKeysAndUsesCurrentZone() = propRandom { r ->
        val now = r.instantMs()
        val z1 = ZONES.random(r)
        val z2 = ZONES.random(r)
        val state = policy.onDecision(LimitsState(), 1, now, z1)
        assertEquals(policy.dateKey(now, z1), state.dailyDateKey)
        val eff = policy.effective(state, now, z2)
        assertEquals(if (policy.dateKey(now, z2) == state.dailyDateKey) 1 else 0, eff.dailyCount)
        assertEquals(policy.dateKey(now, z1), state.dailyDateKey) // the key does not change with the zone
    }

    @Test
    fun permissiveInputsAreNotBlocked() = propRandom { r ->
        assertNull(oracleBlock(r.permissiveInput()))
    }

    /** Interval length in whole minutes, wrapping over midnight (independent of QuietHours). */
    private fun minutes(s: LocalTime, e: LocalTime): Int = ((e.toSecondOfDay() - s.toSecondOfDay() + 86_400) % 86_400) / 60
}
