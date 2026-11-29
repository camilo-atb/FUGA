package app.fuga.domain.model

import java.time.LocalTime
import java.time.ZoneId

/** Facts about one Session handed to the engine (design.md, Domain Contract). The engine never displays [appId]. */
data class SessionFacts(
    val sessionKey: String,
    val appId: String,
    val appDisplayName: String,
    val durationSeconds: Long,
    val alreadyInvited: Boolean,
) {
    init {
        require(durationSeconds >= 0) { "durationSeconds must not be negative" }
    }

    override fun toString(): String = "SessionFacts(durationSeconds=$durationSeconds, alreadyInvited=$alreadyInvited)"
}

/** Intention as the engine sees it. [text] is already trimmed. toString is redacted (Intention text is never logged). */
data class IntentionRef(val id: Long, val text: String, val active: Boolean) {
    override fun toString(): String = "IntentionRef(id=$id, active=$active)"
}

/** Projection of the LimitState row. Date keys are ISO local dates (`yyyy-MM-dd`) that the counters refer to. */
data class LimitsState(
    val dailyCount: Int = 0,
    val dailyDateKey: String? = null,
    val consecutiveRejections: Int = 0,
    val rejectionsDateKey: String? = null,
    val pausedUntilMs: Long? = null,
    val lastOfferedIntentionId: Long? = null,
) {
    init {
        require(dailyCount >= 0 && consecutiveRejections >= 0) { "counters must not be negative" }
    }
}

/**
 * Person-chosen limit settings (D18). Defaults are the approved D18 values.
 *
 * The class itself accepts any value so that [validate] can reject proposals without building them first.
 * Validated values come from [validate]. The engine is fail-closed for values that never pass validation:
 * a cap below 1 blocks everything and `quietStart == quietEnd` counts as quiet all day. No value disables a limit.
 * "Later" (fixed 60 minutes) and the 3-Rejection rule are not settings (see [app.fuga.domain.model.LimitRules]).
 */
data class LimitsSettings(
    val dailyCap: Int = DomainDefaults.DAILY_CAP,
    val quietStart: LocalTime = DomainDefaults.QUIET_START,
    val quietEnd: LocalTime = DomainDefaults.QUIET_END,
    val pauseMinutes: Int = DomainDefaults.PAUSE_MINUTES,
) {
    companion object {
        /**
         * Accepts or rejects a proposal; never clamps (8.10, 8.11). The same function validates the Demo_Mode
         * limits profile (11.7). Interval length is measured from start to end, wrapping over midnight.
         */
        fun validate(proposed: LimitsSettings, ranges: LimitRanges = LimitRanges()): SettingsValidation {
            val problems = ArrayList<SettingsProblem>(2)
            if (proposed.dailyCap !in ranges.capMin..ranges.capMax) problems += SettingsProblem.CAP_OUT_OF_RANGE
            if (proposed.quietStart == proposed.quietEnd) {
                problems += SettingsProblem.QUIET_START_EQUALS_END
            } else {
                val lengthSeconds = app.fuga.domain.limits.QuietHours.lengthSeconds(proposed.quietStart, proposed.quietEnd)
                if (lengthSeconds < ranges.quietMinMinutes * 60L || lengthSeconds > ranges.quietMaxMinutes * 60L) {
                    problems += SettingsProblem.QUIET_LENGTH_OUT_OF_RANGE
                }
            }
            if (proposed.pauseMinutes !in ranges.pauseMinMinutes..ranges.pauseMaxMinutes) problems += SettingsProblem.PAUSE_OUT_OF_RANGE
            return if (problems.isEmpty()) SettingsValidation.Accepted(proposed) else SettingsValidation.Rejected(problems)
        }
    }
}

enum class SettingsProblem { CAP_OUT_OF_RANGE, QUIET_START_EQUALS_END, QUIET_LENGTH_OUT_OF_RANGE, PAUSE_OUT_OF_RANGE }

sealed interface SettingsValidation {
    data class Accepted(val settings: LimitsSettings) : SettingsValidation
    data class Rejected(val problems: List<SettingsProblem>) : SettingsValidation
}

/**
 * Everything [app.fuga.domain.engine.InsightEngine.decide] reads.
 *
 * @property thresholdSeconds effective Threshold in seconds (Person or Demo), chosen by the caller.
 * @property preferredIntentionId association of the Observed_App (D22).
 * @property demo only marks the caller's context; it changes no rule.
 */
data class DecisionInput(
    val session: SessionFacts,
    val thresholdSeconds: Long,
    val intentions: List<IntentionRef>,
    val preferredIntentionId: Long?,
    val limits: LimitsState,
    val settings: LimitsSettings,
    val nowMs: Long,
    val zone: ZoneId,
    val language: Language,
    val demo: Boolean,
) {
    init {
        require(thresholdSeconds > 0) { "thresholdSeconds must be positive" }
    }
}

/** Verifiable facts (6.2). Minutes are whole minutes, rounded down. */
data class VerifiableFacts(
    val appId: String,
    val appDisplayName: String,
    val durationSeconds: Long,
    val durationMinutes: Long,
    val thresholdMinutes: Long,
    val reachedThreshold: Boolean,
) {
    override fun toString(): String =
        "VerifiableFacts(durationMinutes=$durationMinutes, thresholdMinutes=$thresholdMinutes, reachedThreshold=$reachedThreshold)"
}

enum class SkipReason {
    NOT_PROLONGED, PAUSE_ACTIVE, QUIET_HOURS, DAILY_CAP,
    REJECTION_SPACING, ALREADY_INVITED_IN_SESSION, NO_ACTIVE_INTENTION,
    /** A Rato is active (D32-N4). Not a limit: it changes no counter and persists nothing (10.17). */
    RATO_ACTIVE,
}

enum class SelectionSource { PREFERRED, ROTATION }

enum class InvitationAction { VIEW_OPTIONS, LATER, NOT_NOW }

enum class UserResponse { ACCEPTED, NOT_NOW, LATER, IGNORED, NOT_DELIVERED, CLOSED_NO_INTENTION }

/** [body] contains the Intention text and is never logged. */
data class InvitationContent(
    val templateId: String,
    val body: String,
    val offeredIntentionId: Long,
    val selectionSource: SelectionSource,
    val actions: List<InvitationAction>,
) {
    override fun toString(): String =
        "InvitationContent(templateId=$templateId, offeredIntentionId=$offeredIntentionId, selectionSource=$selectionSource, actions=$actions)"
}

sealed interface Decision {
    data class Invite(val content: InvitationContent, val facts: VerifiableFacts) : Decision
    data class Skip(val reason: SkipReason, val facts: VerifiableFacts) : Decision
}
