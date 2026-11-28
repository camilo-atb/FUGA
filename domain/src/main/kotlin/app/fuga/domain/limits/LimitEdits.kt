package app.fuga.domain.limits

import app.fuga.domain.model.LimitRanges
import app.fuga.domain.model.LimitsSettings
import app.fuga.domain.model.SettingsValidation
import java.time.Duration
import java.time.Instant
import java.time.LocalTime
import java.time.ZoneId

/** What the Person picks for a Person-chosen Pause (8.5, 8.13). */
sealed interface PauseChoice {
    /** A length in whole minutes; valid only inside the Pause range (15 to 240). */
    data class Minutes(val minutes: Int) : PauseChoice

    /** Until the next local midnight 00:00:00 (not configurable). */
    data object EndOfDay : PauseChoice
}

/**
 * Pure helpers for the Limits settings screen (task 8.7). They add no second rule set: every proposal goes through
 * [LimitsSettings.validate], and no value is ever clamped (8.10, 8.11). Quiet edges are stored as minutes since local
 * midnight (0 to 1439).
 */
object LimitEdits {
    private const val MINUTES_PER_DAY = 1440

    /** The time of day for [minuteOfDay], or null when it is outside 0 to 1439. */
    fun timeOf(minuteOfDay: Int): LocalTime? =
        if (minuteOfDay in 0 until MINUTES_PER_DAY) LocalTime.of(minuteOfDay / 60, minuteOfDay % 60) else null

    fun minuteOf(time: LocalTime): Int = time.hour * 60 + time.minute

    /** Length of the quiet window in minutes, wrapping over midnight; 0 when start equals end (invalid). */
    fun quietDurationMinutes(startMin: Int, endMin: Int): Int =
        if (endMin >= startMin) endMin - startMin else MINUTES_PER_DAY - (startMin - endMin)

    /** Validates a proposed cap and quiet window. The Pause length is not part of the edit and keeps the default. */
    fun validate(dailyCap: Int, quietStart: LocalTime, quietEnd: LocalTime, ranges: LimitRanges = LimitRanges()): SettingsValidation =
        LimitsSettings.validate(LimitsSettings(dailyCap = dailyCap, quietStart = quietStart, quietEnd = quietEnd), ranges)

    /**
     * Builds the stored normal settings. A missing value, a minute outside 0 to 1439, or a set that fails [validate]
     * gives the D18 defaults as a whole set, never a clamped value (design "DataStore keys").
     */
    fun fromStored(dailyCap: Int?, startMin: Int?, endMin: Int?, ranges: LimitRanges = LimitRanges()): LimitsSettings {
        if (dailyCap == null || startMin == null || endMin == null) return LimitsSettings()
        val start = timeOf(startMin) ?: return LimitsSettings()
        val end = timeOf(endMin) ?: return LimitsSettings()
        return when (val result = validate(dailyCap, start, end, ranges)) {
            is SettingsValidation.Accepted -> result.settings
            is SettingsValidation.Rejected -> LimitsSettings()
        }
    }

    /**
     * End instant of a Person-chosen Pause started at [nowMs]: null when the minutes are outside the Pause range.
     * [PauseChoice.EndOfDay] is the first instant of the next local day in [zone] (correct across DST changes).
     */
    fun pauseUntil(nowMs: Long, zone: ZoneId, choice: PauseChoice, ranges: LimitRanges = LimitRanges()): Long? = when (choice) {
        is PauseChoice.Minutes ->
            if (choice.minutes in ranges.pauseMinMinutes..ranges.pauseMaxMinutes) {
                nowMs + Duration.ofMinutes(choice.minutes.toLong()).toMillis()
            } else {
                null
            }
        PauseChoice.EndOfDay ->
            Instant.ofEpochMilli(nowMs).atZone(zone).toLocalDate().plusDays(1).atStartOfDay(zone).toInstant().toEpochMilli()
    }
}
