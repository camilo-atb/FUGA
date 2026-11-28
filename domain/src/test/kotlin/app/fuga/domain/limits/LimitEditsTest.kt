package app.fuga.domain.limits

import app.fuga.domain.model.LimitsSettings
import app.fuga.domain.model.LimitsState
import app.fuga.domain.model.SettingsProblem
import app.fuga.domain.model.SettingsValidation
import app.fuga.domain.support.UTC
import app.fuga.domain.support.ZONES
import app.fuga.domain.support.instantMs
import app.fuga.domain.support.propRandom
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import java.time.Instant
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.ZoneId

/** Task 8.7: validation boundaries, stored fallback and Pause end computation. */
class LimitEditsTest {
    private fun t(h: Int, m: Int = 0) = LocalTime.of(h, m)
    private fun problems(cap: Int, s: LocalTime, e: LocalTime): List<SettingsProblem> =
        (LimitEdits.validate(cap, s, e) as? SettingsValidation.Rejected)?.problems ?: emptyList()

    @Test
    fun capBoundaries() {
        assertEquals(listOf(SettingsProblem.CAP_OUT_OF_RANGE), problems(0, t(22), t(8)))
        assertEquals(emptyList<SettingsProblem>(), problems(1, t(22), t(8)))
        assertEquals(emptyList<SettingsProblem>(), problems(6, t(22), t(8)))
        assertEquals(listOf(SettingsProblem.CAP_OUT_OF_RANGE), problems(7, t(22), t(8)))
    }

    @Test
    fun quietDurationBoundaries() {
        // 59, 60, 720 and 721 minutes
        assertEquals(listOf(SettingsProblem.QUIET_LENGTH_OUT_OF_RANGE), problems(3, t(10, 0), t(10, 59)))
        assertEquals(emptyList<SettingsProblem>(), problems(3, t(10, 0), t(11, 0)))
        assertEquals(emptyList<SettingsProblem>(), problems(3, t(10, 0), t(22, 0)))
        assertEquals(listOf(SettingsProblem.QUIET_LENGTH_OUT_OF_RANGE), problems(3, t(10, 0), t(22, 1)))
        assertEquals(listOf(SettingsProblem.QUIET_START_EQUALS_END), problems(3, t(9), t(9)))
    }

    @Test
    fun midnightCrossingWindows() {
        assertEquals(emptyList<SettingsProblem>(), problems(3, t(22), t(8)))
        assertEquals(emptyList<SettingsProblem>(), problems(3, t(23, 30), t(0, 30)))
        assertEquals(listOf(SettingsProblem.QUIET_LENGTH_OUT_OF_RANGE), problems(3, t(8), t(22)))
        assertEquals(60, LimitEdits.quietDurationMinutes(23 * 60 + 30, 30))
        assertEquals(600, LimitEdits.quietDurationMinutes(22 * 60, 8 * 60))
        assertEquals(0, LimitEdits.quietDurationMinutes(100, 100))
    }

    @Test
    fun fromStoredFallsBackToDefaultsAsAWholeSet() {
        val defaults = LimitsSettings()
        assertEquals(defaults, LimitEdits.fromStored(null, null, null))
        assertEquals(defaults, LimitEdits.fromStored(2, 1320, null))
        assertEquals(defaults, LimitEdits.fromStored(9, 1320, 480)) // cap not clamped to 6
        assertEquals(defaults, LimitEdits.fromStored(3, 600, 600))
        assertEquals(defaults, LimitEdits.fromStored(3, 1440, 480))
        assertEquals(defaults, LimitEdits.fromStored(3, -1, 480))
        assertEquals(defaults, LimitEdits.fromStored(2, 480, 1320)) // 14 h
        assertEquals(LimitsSettings(dailyCap = 2, quietStart = t(13), quietEnd = t(14)), LimitEdits.fromStored(2, 780, 840))
    }

    @Test
    fun pauseUntilMinutesAndRange() {
        val now = 1_000_000L
        assertEquals(now + 15 * 60_000L, LimitEdits.pauseUntil(now, UTC, PauseChoice.Minutes(15)))
        assertEquals(now + 240 * 60_000L, LimitEdits.pauseUntil(now, UTC, PauseChoice.Minutes(240)))
        assertNull(LimitEdits.pauseUntil(now, UTC, PauseChoice.Minutes(14)))
        assertNull(LimitEdits.pauseUntil(now, UTC, PauseChoice.Minutes(241)))
    }

    private fun ms(zone: ZoneId, y: Int, mo: Int, d: Int, h: Int, mi: Int, s: Int = 0) =
        LocalDateTime.of(y, mo, d, h, mi, s).atZone(zone).toInstant().toEpochMilli()

    @Test
    fun endOfDayIsNextLocalMidnight() {
        val madrid = ZoneId.of("Europe/Madrid")
        // 23:59:59 and exactly midnight both end at the following midnight.
        assertEquals(ms(UTC, 2026, 11, 29, 0, 0), LimitEdits.pauseUntil(ms(UTC, 2026, 11, 28, 23, 59, 59), UTC, PauseChoice.EndOfDay))
        assertEquals(ms(UTC, 2026, 11, 29, 0, 0), LimitEdits.pauseUntil(ms(UTC, 2026, 11, 28, 0, 0), UTC, PauseChoice.EndOfDay))
        // The same instant ends at a different instant when the zone differs.
        val now = ms(UTC, 2026, 11, 28, 23, 30)
        // 23:30 UTC is already 00:30 on 29 Nov in Madrid, so that zone's day ends on 30 Nov.
        assertEquals(ms(madrid, 2026, 11, 30, 0, 0), LimitEdits.pauseUntil(now, madrid, PauseChoice.EndOfDay))
        // DST days (Madrid 29 Mar 2026 has 23 h; 25 Oct 2026 has 25 h).
        assertEquals(ms(madrid, 2026, 3, 30, 0, 0), LimitEdits.pauseUntil(ms(madrid, 2026, 3, 29, 12, 0), madrid, PauseChoice.EndOfDay))
        assertEquals(ms(madrid, 2026, 10, 26, 0, 0), LimitEdits.pauseUntil(ms(madrid, 2026, 10, 25, 12, 0), madrid, PauseChoice.EndOfDay))
        // Before the 02:00 gap on the 23 h day the end is 22 h away, not 24 h.
        assertEquals(22 * 3_600_000L, LimitEdits.pauseUntil(ms(madrid, 2026, 3, 29, 1, 0), madrid, PauseChoice.EndOfDay)!! - ms(madrid, 2026, 3, 29, 1, 0))
    }

    @Test
    fun startPauseKeepsLongerPauseAndRejectsOutOfRange() {
        val policy = LimitsPolicy()
        val now = 5_000_000L
        val long = LimitsState(pausedUntilMs = now + 10_000_000L)
        assertEquals(long.pausedUntilMs, policy.startPause(long, PauseChoice.Minutes(15), now, UTC).pausedUntilMs)
        val empty = policy.startPause(LimitsState(), PauseChoice.Minutes(30), now, UTC)
        assertEquals(now + 1_800_000L, empty.pausedUntilMs)
        assertEquals(LimitsState(), policy.startPause(LimitsState(), PauseChoice.Minutes(5), now, UTC))
        assertNull(policy.cancelPause(empty).pausedUntilMs)
    }

    // Feature: fuga-mvp, Property 12 (8.10): no accepted value disables a limit
    // **Validates: Requirements 8.10, 8.11**
    @Test
    fun property12_acceptedValuesNeverDisableALimit() = propRandom { r ->
        val cap = r.nextInt(-2, 10)
        val s = r.nextInt(0, 1440)
        val e = r.nextInt(0, 1440)
        val stored = LimitEdits.fromStored(cap, s, e)
        // Whatever was stored, the result is valid and a limit is always in force.
        assertTrue(LimitsSettings.validate(stored) is SettingsValidation.Accepted)
        assertTrue(stored.dailyCap in 1..6)
        val len = LimitEdits.quietDurationMinutes(LimitEdits.minuteOf(stored.quietStart), LimitEdits.minuteOf(stored.quietEnd))
        assertTrue(len in 60..720)
        // No clamping: a valid set round-trips unchanged, an invalid one becomes the defaults.
        val validInput = cap in 1..6 && s != e && LimitEdits.quietDurationMinutes(s, e) in 60..720
        if (validInput) {
            assertEquals(cap, stored.dailyCap)
            assertEquals(s, LimitEdits.minuteOf(stored.quietStart))
            assertEquals(e, LimitEdits.minuteOf(stored.quietEnd))
        } else {
            assertEquals(LimitsSettings(), stored)
        }
    }

    // Pause end properties
    // **Validates: Requirements 8.5, 8.13**
    @Test
    fun pauseUntilProperties() = propRandom { r ->
        val zone = ZONES.random(r)
        val now = r.instantMs()
        val minutes = r.nextInt(15, 241)
        assertEquals(now + minutes * 60_000L, LimitEdits.pauseUntil(now, zone, PauseChoice.Minutes(minutes)))
        val eod = LimitEdits.pauseUntil(now, zone, PauseChoice.EndOfDay)!!
        val today = Instant.ofEpochMilli(now).atZone(zone).toLocalDate()
        assertTrue(eod > now)
        assertEquals(today.plusDays(1), Instant.ofEpochMilli(eod).atZone(zone).toLocalDate())
        assertEquals(LocalTime.MIDNIGHT, Instant.ofEpochMilli(eod).atZone(zone).toLocalTime())
        assertEquals(today, Instant.ofEpochMilli(eod - 1).atZone(zone).toLocalDate())
    }
}
