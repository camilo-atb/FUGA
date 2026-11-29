package com.fuga.app.invitations

import app.fuga.domain.invitation.EvaluationRequest
import app.fuga.domain.invitation.InvitationPlanner
import app.fuga.domain.invitation.Plan
import app.fuga.domain.invitation.SessionKeys
import app.fuga.domain.model.Clock
import app.fuga.domain.model.IntentionRef
import app.fuga.domain.model.Language
import app.fuga.domain.model.LimitsSettings
import app.fuga.domain.model.SkipReason
import app.fuga.domain.model.UserResponse
import app.fuga.domain.observedapps.ObservedApp
import app.fuga.domain.session.SessionSnapshot
import app.fuga.domain.validation.ThresholdValidator
import com.fuga.app.data.repo.DecisionCommit
import com.fuga.app.data.repo.InvitationRepository
import com.fuga.app.data.repo.LimitStateRepository
import com.fuga.app.monitor.SessionEvaluator
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

/** What the coordinator reads about the Person's configuration. Values are snapshots taken at evaluation time. */
interface EvaluationSources {
    /** The Observed_App with its Threshold, preferred Intention and label, or null if it is not (or no longer) observed. */
    suspend fun observedApp(appId: String): ObservedApp?

    /** Every Intention (active or not), text already trimmed. */
    suspend fun intentions(): List<IntentionRef>

    /**
     * The limits in effect for a decision made with Demo_Mode [demo]: the Person's settings (D18 defaults) or the Demo
     * profile. Never disabled. [demo] is the value the coordinator read once for this evaluation.
     */
    fun limitsSettings(demo: Boolean): LimitsSettings

    /** Demo_Mode state at this instant (11.1). */
    fun demoMode(): Boolean

    /** Language of the Template (EN/ES, default EN). */
    fun language(): Language
}

/** How an Invitation ended its publication step. */
enum class Delivery { PUBLISHED, NOT_DELIVERED, PENDING }

/** Result of one [InvitationCoordinator.onSessionEvaluated] call. Used by tests and the loop; nothing is persisted from it. */
sealed interface CoordinatorResult {
    /** The Session was already evaluated in this process (or has a record). Nothing happened. */
    data object AlreadyEvaluated : CoordinatorResult

    /** The Session has not reached the Threshold yet. Nothing is consumed (6.1, DD2). */
    data object NotProlonged : CoordinatorResult

    /** The app is not observed any more. Nothing happened. */
    data object UnknownApp : CoordinatorResult

    /** A limit or the Intention precondition blocked it. Nothing was written and no counter changed (6.12, 10.17). */
    data class Skipped(val reason: SkipReason) : CoordinatorResult

    /** The decision was committed (record + limit state) and then published or closed. */
    data class Invited(val recordId: Long, val delivery: Delivery) : CoordinatorResult

    /** The provider failed: no Invitation, no record, no counter change (16.6). */
    data object ProviderFailed : CoordinatorResult

    /** A read or the decision transaction failed. Nothing was published; the Session may be evaluated again (DD5). */
    data object StoreFailed : CoordinatorResult
}

/**
 * The only point that turns a decision into effects (design "InvitationCoordinator", DD5): decide, record in ONE
 * transaction, publish.
 *
 * Exactly one evaluation per Session (4.5, DD2). The Session key is a digest of the app id and the Session start.
 * (1) An in-memory set of evaluated keys stops repeated polling of an open Session. (2) The UNIQUE `session_key` index
 * of the record makes a second Invitation impossible even after a restart; `alreadyInvited` is read from it, so a
 * restarted process evaluates once more, the engine answers Skip(ALREADY_INVITED_IN_SESSION) and nothing is written.
 *
 * A Skip marks the Session evaluated and writes nothing. A failed read or write marks nothing, so the next tick retries.
 * The decision is recorded before it is published: if the process dies in between, one Invitation is lost and none is
 * duplicated (DD5). A failed publication leaves the record pending (never retried).
 *
 * Nothing here is logged: ids, texts and package names stay out of every message.
 *
 * Provider budget: [RuleBasedInsightProvider][app.fuga.domain.engine.RuleBasedInsightProvider] is local and
 * non-suspending, so a coroutine time-out cannot interrupt it; an exception is handled as "provider failed". The 500 ms
 * budget of 16.6 is therefore not a parameter here (see the B2a report).
 */
class InvitationCoordinator(
    private val planner: InvitationPlanner,
    private val invitations: InvitationRepository,
    private val limitStates: LimitStateRepository,
    private val sources: EvaluationSources,
    private val publisher: InvitationPublisher,
    private val clock: Clock,
    private val thresholds: ThresholdValidator = ThresholdValidator(),
    private val maxRemembered: Int = 256,
    /** True while a Rato is active (D32-N4). The container passes the read of the Rato store; the default keeps every older caller valid. */
    private val ratoActive: suspend () -> Boolean = { false },
) : SessionEvaluator {
    private val mutex = Mutex()

    // Insertion-ordered and bounded: the oldest key is dropped first. The unique index still protects an old Session.
    private val evaluated = LinkedHashSet<String>()

    override suspend fun evaluate(session: SessionSnapshot) {
        onSessionEvaluated(session)
    }

    suspend fun onSessionEvaluated(session: SessionSnapshot): CoordinatorResult {
        val key = SessionKeys.of(session.appId, session.startedAtMs)
        return mutex.withLock {
            if (key in evaluated) return@withLock CoordinatorResult.AlreadyEvaluated
            try {
                evaluateLocked(session, key)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                CoordinatorResult.StoreFailed
            }
        }
    }

    private suspend fun evaluateLocked(session: SessionSnapshot, key: String): CoordinatorResult {
        val app = sources.observedApp(session.appId) ?: return CoordinatorResult.UnknownApp
        val demo = sources.demoMode()
        val thresholdSeconds = try {
            thresholds.effectiveThresholdSeconds(app.thresholdMinutes, demo)
        } catch (e: IllegalArgumentException) {
            return CoordinatorResult.ProviderFailed
        }
        // A Session below its Threshold consumes nothing: the engine would answer NOT_PROLONGED with no effects (6.1).
        if (session.durationSeconds < thresholdSeconds) return CoordinatorResult.NotProlonged

        val nowMs = clock.nowWallMs()
        val request = EvaluationRequest(
            sessionKey = key,
            appId = session.appId,
            appDisplayName = app.displayName,
            durationSeconds = session.durationSeconds,
            thresholdSeconds = thresholdSeconds,
            alreadyInvited = invitations.hasSession(key),
            intentions = sources.intentions(),
            preferredIntentionId = app.preferredIntentionId,
            // Only the state of the mode in effect is read (the Demo row in Demo_Mode, the normal row otherwise).
            limits = limitStates.load(demo),
            settings = sources.limitsSettings(demo),
            nowMs = nowMs,
            zone = clock.zone(),
            language = sources.language(),
            demo = demo,
            sessionStartedAtMs = session.startedAtMs,
            ratoActive = ratoActive(),
        )
        val plan = try {
            planner.plan(request)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            remember(key) // a deterministic failure would repeat on every tick
            return CoordinatorResult.ProviderFailed
        }

        return when (plan) {
            is Plan.Skip -> {
                // A Skip for an active Rato does not mark the Session evaluated: once the Rato ends, a Session that is still
                // prolonged can be evaluated (and invite once). Nothing was written, so re-reading it each tick costs one read.
                if (plan.reason != SkipReason.RATO_ACTIVE) remember(key)
                CoordinatorResult.Skipped(plan.reason)
            }
            is Plan.Invite -> {
                val commit = invitations.commitDecision(plan.draft, plan.limitsAfter) // throws on a storage error
                remember(key)
                when (commit) {
                    DecisionCommit.Duplicate -> CoordinatorResult.Skipped(SkipReason.ALREADY_INVITED_IN_SESSION)
                    is DecisionCommit.Committed -> CoordinatorResult.Invited(commit.id, publishAndClose(commit.id, plan))
                }
            }
        }
    }

    private suspend fun publishAndClose(id: Long, plan: Plan.Invite): Delivery {
        val result = try {
            publisher.publish(id, plan.content)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            PublishResult.Failed
        }
        return try {
            when (result) {
                is PublishResult.Published -> {
                    invitations.markPublished(id, result.notificationId, clock.nowWallMs())
                    Delivery.PUBLISHED
                }
                PublishResult.NotDeliverable -> {
                    // 7.12: not a Rejection, no substitute alert. The counters were advanced at the decision and stay.
                    invitations.finalizeWithoutChoice(id, UserResponse.NOT_DELIVERED, clock.nowWallMs())
                    Delivery.NOT_DELIVERED
                }
                PublishResult.Failed -> Delivery.PENDING
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Delivery.PENDING
        }
    }

    private fun remember(key: String) {
        evaluated.add(key)
        while (evaluated.size > maxRemembered) evaluated.remove(evaluated.first())
    }
}
