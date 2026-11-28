package app.fuga.domain.limits

import app.fuga.domain.model.LimitRules
import app.fuga.domain.model.LimitsSettings
import app.fuga.domain.model.LimitsState
import app.fuga.domain.model.SkipReason
import app.fuga.domain.model.UserResponse
import java.time.Duration
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId

/** Quiet-hours arithmetic (D18). `start` is included, `end` is excluded. */
object QuietHours {
    /** `start < end`: `start <= t < end`. `start > end` (crosses midnight): `t >= start || t < end`. `start == end` is invalid: fail closed (all day). */
    fun contains(start: LocalTime, end: LocalTime, t: LocalTime): Boolean = when {
        start == end -> true
        start < end -> t >= start && t < end
        else -> t >= start || t < end
    }

    /** Length of the interval in seconds, wrapping over midnight. 0 when start == end (invalid). */
    fun lengthSeconds(start: LocalTime, end: LocalTime): Long {
        val s = start.toSecondOfDay().toLong()
        val e = end.toSecondOfDay().toLong()
        return if (e >= s) e - s else Duration.ofDays(1).seconds - (s - e)
    }
}

enum class PauseKind { PERSON_CHOSEN, END_OF_DAY }

/**
 * Pure limits logic (design.md, "Effects of the result"). It holds no state and reads no clock: instants and zones
 * are parameters. Fixed rules (Later = 60 minutes, 3 Rejections) come from [LimitRules], not from literals.
 *
 * Date keys are ISO local dates computed with the zone in effect at the moment of the call. A Pause is an instant.
 */
class LimitsPolicy(private val rules: LimitRules = LimitRules()) {

    fun localDate(nowMs: Long, zone: ZoneId): LocalDate = Instant.ofEpochMilli(nowMs).atZone(zone).toLocalDate()

    fun dateKey(nowMs: Long, zone: ZoneId): String = localDate(nowMs, zone).toString()

    fun localTime(nowMs: Long, zone: ZoneId): LocalTime = Instant.ofEpochMilli(nowMs).atZone(zone).toLocalTime()

    /** Normalizes [state]: stale daily count, stale Rejection counter and a past Pause become empty. */
    fun effective(state: LimitsState, nowMs: Long, zone: ZoneId): LimitsState {
        val today = dateKey(nowMs, zone)
        return state.copy(
            dailyCount = if (state.dailyDateKey == today) state.dailyCount else 0,
            consecutiveRejections = if (state.rejectionsDateKey == today) state.consecutiveRejections else 0,
            pausedUntilMs = state.pausedUntilMs?.takeIf { nowMs < it },
        )
    }

    fun isQuietHours(settings: LimitsSettings, nowMs: Long, zone: ZoneId): Boolean =
        QuietHours.contains(settings.quietStart, settings.quietEnd, localTime(nowMs, zone))

    /**
     * First limit that blocks, in the fixed order Pause, quiet hours, daily cap, Rejection spacing, one per Session
     * (8.1); null if none blocks. Fail closed: a cap below 1 blocks.
     */
    fun firstBlock(
        state: LimitsState,
        settings: LimitsSettings,
        nowMs: Long,
        zone: ZoneId,
        sessionAlreadyInvited: Boolean,
    ): SkipReason? {
        val eff = effective(state, nowMs, zone)
        return when {
            eff.pausedUntilMs != null -> SkipReason.PAUSE_ACTIVE
            isQuietHours(settings, nowMs, zone) -> SkipReason.QUIET_HOURS
            eff.dailyCount >= settings.dailyCap -> SkipReason.DAILY_CAP
            eff.consecutiveRejections >= rules.rejectionsBeforeSpacing -> SkipReason.REJECTION_SPACING
            sessionAlreadyInvited -> SkipReason.ALREADY_INVITED_IN_SESSION
            else -> null
        }
    }

    /** An Invitation was decided: daily count + 1 on the local date of [nowMs], remember the offered Intention. */
    fun onDecision(state: LimitsState, offeredIntentionId: Long, nowMs: Long, zone: ZoneId): LimitsState {
        val eff = effective(state, nowMs, zone)
        return state.copy(
            dailyCount = eff.dailyCount + 1,
            dailyDateKey = dateKey(nowMs, zone),
            lastOfferedIntentionId = offeredIntentionId,
        )
    }

    /**
     * Applies a response (7.9 to 7.12, 8.7, 8.8). NOT_NOW and IGNORED add a date-stamped Rejection; ACCEPTED resets
     * the counter; LATER sets `pausedUntil = max(existing, now + laterPause)` and changes no counter;
     * NOT_DELIVERED and CLOSED_NO_INTENTION change nothing.
     *
     * [settings] is accepted for signature stability with the design; the Later pause is fixed and does not use it.
     */
    @Suppress("UNUSED_PARAMETER")
    fun onResponse(state: LimitsState, response: UserResponse, nowMs: Long, zone: ZoneId, settings: LimitsSettings): LimitsState {
        val today = dateKey(nowMs, zone)
        return when (response) {
            UserResponse.NOT_NOW, UserResponse.IGNORED -> {
                val eff = effective(state, nowMs, zone)
                state.copy(consecutiveRejections = eff.consecutiveRejections + 1, rejectionsDateKey = today)
            }
            UserResponse.ACCEPTED -> state.copy(consecutiveRejections = 0, rejectionsDateKey = today)
            UserResponse.LATER -> {
                val existing = effective(state, nowMs, zone).pausedUntilMs
                val end = nowMs + Duration.ofMinutes(rules.laterPauseMinutes.toLong()).toMillis()
                state.copy(pausedUntilMs = maxOf(existing ?: Long.MIN_VALUE, end))
            }
            UserResponse.NOT_DELIVERED, UserResponse.CLOSED_NO_INTENTION -> state
        }
    }

    /** Person-chosen Pause. A longer Pause is never shortened (8.5). */
    fun pause(state: LimitsState, kind: PauseKind, nowMs: Long, zone: ZoneId, settings: LimitsSettings): LimitsState {
        val end = when (kind) {
            PauseKind.PERSON_CHOSEN -> nowMs + Duration.ofMinutes(settings.pauseMinutes.toLong()).toMillis()
            PauseKind.END_OF_DAY -> localDate(nowMs, zone).plusDays(1).atStartOfDay(zone).toInstant().toEpochMilli()
        }
        val existing = effective(state, nowMs, zone).pausedUntilMs
        return state.copy(pausedUntilMs = maxOf(existing ?: Long.MIN_VALUE, end))
    }

    /**
     * Settings-screen Pause (8.13): the later of the existing effective Pause and [LimitEdits.pauseUntil]. An out-of-range
     * choice changes nothing. A longer Pause is never shortened (8.5).
     */
    fun startPause(state: LimitsState, choice: PauseChoice, nowMs: Long, zone: ZoneId, ranges: app.fuga.domain.model.LimitRanges = app.fuga.domain.model.LimitRanges()): LimitsState {
        val end = LimitEdits.pauseUntil(nowMs, zone, choice, ranges) ?: return state
        val existing = effective(state, nowMs, zone).pausedUntilMs
        return state.copy(pausedUntilMs = maxOf(existing ?: Long.MIN_VALUE, end))
    }

    fun cancelPause(state: LimitsState): LimitsState = state.copy(pausedUntilMs = null)
}
