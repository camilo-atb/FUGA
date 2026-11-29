package app.fuga.domain.invitation

import app.fuga.domain.engine.InsightEngine
import app.fuga.domain.limits.LimitsBook
import app.fuga.domain.limits.LimitsPolicy
import app.fuga.domain.model.LimitProfiles
import app.fuga.domain.model.Decision
import app.fuga.domain.model.DecisionInput
import app.fuga.domain.model.Hex
import app.fuga.domain.model.IntentionRef
import app.fuga.domain.model.InvitationContent
import app.fuga.domain.model.Language
import app.fuga.domain.model.LimitsSettings
import app.fuga.domain.model.LimitsState
import app.fuga.domain.model.SessionFacts
import app.fuga.domain.model.SkipReason
import app.fuga.domain.model.VerifiableFacts
import java.security.MessageDigest
import java.time.ZoneId

/**
 * Identity of one Session (DD2, 4.5): a SHA-256 digest of the Observed_App id and the Session start. The app id is never
 * stored or shown in clear through this key (13.5). Same inputs, same key, so the key survives a process restart.
 */
object SessionKeys {
    fun of(appId: String, startedAtMs: Long): String {
        val md = MessageDigest.getInstance("SHA-256")
        val app = appId.toByteArray(Charsets.UTF_8)
        // Length prefix: no ambiguity between ("ab", 1) and ("a", b1...).
        md.update(app.size.toString().toByteArray(Charsets.UTF_8))
        md.update(':'.code.toByte())
        md.update(app)
        md.update(startedAtMs.toString().toByteArray(Charsets.UTF_8))
        return Hex.encode(md.digest())
    }
}

/**
 * What the pending InvitationRecord needs from a decision (10.1 fields plus the technical key). [localDay] is the ISO
 * local date computed with the zone in effect at the decision and never recomputed (8.12, CL8). The Intention is a
 * reference, never a copy of its text (10.2). toString is redacted: it holds an app id.
 */
data class InvitationDraft(
    val sessionKey: String,
    val decidedAtMs: Long,
    val localDay: String,
    val appId: String,
    val sessionDurationSeconds: Long,
    val offeredIntentionId: Long,
    val demo: Boolean,
    /** Timestamp of the Session start event (wall clock), so the publication delay can be computed offline. Null when unknown. */
    val sessionStartedAtMs: Long? = null,
) {
    override fun toString(): String =
        "InvitationDraft(decidedAtMs=$decidedAtMs, localDay=$localDay, durationSeconds=$sessionDurationSeconds, " +
            "offeredIntentionId=$offeredIntentionId, demo=$demo)"
}

/** Everything the planner reads. The caller supplies the instant and the zone: the planner reads no clock. */
data class EvaluationRequest(
    val sessionKey: String,
    val appId: String,
    val appDisplayName: String,
    val durationSeconds: Long,
    val thresholdSeconds: Long,
    val alreadyInvited: Boolean,
    val intentions: List<IntentionRef>,
    val preferredIntentionId: Long?,
    val limits: LimitsState,
    val settings: LimitsSettings,
    val nowMs: Long,
    val zone: ZoneId,
    val language: Language,
    val demo: Boolean,
    val sessionStartedAtMs: Long? = null,
    /** True while a Rato is active (D32-N4): the planner returns a Skip before the limits, also in Demo_Mode. */
    val ratoActive: Boolean = false,
) {
    override fun toString(): String = "EvaluationRequest(durationSeconds=$durationSeconds, thresholdSeconds=$thresholdSeconds, demo=$demo)"
}

/** Outcome of a planned evaluation. A [Skip] carries no effect: nothing to write and no counter changes (6.12, 10.17). */
sealed interface Plan {
    data class Skip(val reason: SkipReason, val facts: VerifiableFacts) : Plan

    /** [draft] is the pending record, [limitsAfter] the LimitState to store in the SAME transaction (DD5). */
    data class Invite(
        val content: InvitationContent,
        val facts: VerifiableFacts,
        val draft: InvitationDraft,
        val limitsAfter: LimitsState,
    ) : Plan
}

/**
 * While a Rato is active (D32-N4): NOT_PROLONGED and NO_ACTIVE_INTENTION keep their reasons, otherwise RATO_ACTIVE, always before
 * the limits. A Skip carries no effect, so no counter, Pause or record changes; the Session is not marked as invited.
 */
private fun ratoSkip(r: EvaluationRequest): Plan.Skip {
    val reached = r.durationSeconds >= r.thresholdSeconds
    val facts = VerifiableFacts(
        appId = r.appId,
        appDisplayName = r.appDisplayName,
        durationSeconds = r.durationSeconds,
        durationMinutes = r.durationSeconds / 60,
        thresholdMinutes = r.thresholdSeconds / 60,
        reachedThreshold = reached,
    )
    val reason = when {
        !reached -> SkipReason.NOT_PROLONGED
        r.intentions.none { it.active } -> SkipReason.NO_ACTIVE_INTENTION
        else -> SkipReason.RATO_ACTIVE
    }
    return Plan.Skip(reason, facts)
}

/**
 * Pure core of the InvitationCoordinator (design "InvitationCoordinator"): decision -> effects, as data. It asks the
 * [InsightEngine] (which applies the limits first) and, only for an Invite, computes the pending record and the
 * advanced LimitState with [LimitsPolicy.onDecision]. It performs no I/O and reads no clock; the app-side coordinator
 * stores the result in one transaction and only then publishes.
 */
class InvitationPlanner(private val engine: InsightEngine, private val limits: LimitsPolicy = LimitsPolicy()) {

    /**
     * Plans with the limits of the mode of the request: the Demo profile and the Demo state when `r.demo` is true, the normal
     * settings and the normal state otherwise. [r]'s own `limits` and `settings` are replaced; the other mode is never read.
     * For an Invite, `limitsAfter` is the new state of THAT mode only: the caller stores it in that mode's row.
     */
    fun plan(r: EvaluationRequest, book: LimitsBook, profiles: LimitProfiles): Plan =
        plan(r.copy(limits = book.of(r.demo), settings = profiles.settingsFor(r.demo)))

    fun plan(r: EvaluationRequest): Plan {
        if (r.ratoActive) return ratoSkip(r)
        val input = DecisionInput(
            session = SessionFacts(r.sessionKey, r.appId, r.appDisplayName, r.durationSeconds, r.alreadyInvited),
            thresholdSeconds = r.thresholdSeconds,
            intentions = r.intentions,
            preferredIntentionId = r.preferredIntentionId,
            limits = r.limits,
            settings = r.settings,
            nowMs = r.nowMs,
            zone = r.zone,
            language = r.language,
            demo = r.demo,
        )
        return when (val d = engine.decide(input)) {
            is Decision.Skip -> Plan.Skip(d.reason, d.facts)
            is Decision.Invite -> Plan.Invite(
                content = d.content,
                facts = d.facts,
                draft = InvitationDraft(
                    sessionKey = r.sessionKey,
                    decidedAtMs = r.nowMs,
                    localDay = limits.dateKey(r.nowMs, r.zone),
                    appId = r.appId,
                    sessionDurationSeconds = r.durationSeconds,
                    offeredIntentionId = d.content.offeredIntentionId,
                    demo = r.demo,
                    sessionStartedAtMs = r.sessionStartedAtMs,
                ),
                limitsAfter = limits.onDecision(r.limits, d.content.offeredIntentionId, r.nowMs, r.zone),
            )
        }
    }
}
