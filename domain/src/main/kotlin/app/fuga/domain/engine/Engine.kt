package app.fuga.domain.engine

import app.fuga.domain.limits.LimitsPolicy
import app.fuga.domain.model.Decision
import app.fuga.domain.model.DecisionInput
import app.fuga.domain.model.IntentionRef
import app.fuga.domain.model.InvitationAction
import app.fuga.domain.model.InvitationContent
import app.fuga.domain.model.Language
import app.fuga.domain.model.SelectionSource
import app.fuga.domain.model.SkipReason
import app.fuga.domain.model.VerifiableFacts
import app.fuga.domain.templates.TemplateCatalog
import app.fuga.domain.templates.TemplateRenderer

/** Decides when an Invitation may exist (R6). Total, deterministic, no clock, no `Random`, no default `Locale`. */
interface InsightEngine {
    fun decide(input: DecisionInput): Decision
}

/**
 * Composes the text only (R16). It never decides when to invite, which Intention is offered or what is blocked.
 * Future providers would implement only this composition; it is not called when a limit blocks (6.3).
 */
interface InsightProvider {
    fun compose(facts: VerifiableFacts, selected: IntentionRef, source: SelectionSource, language: Language): InvitationContent
}

/** The only provider (AI providers are FUTURE). Uses local Templates. Never decides. */
class RuleBasedInsightProvider(private val renderer: TemplateRenderer) : InsightProvider {

    override fun compose(facts: VerifiableFacts, selected: IntentionRef, source: SelectionSource, language: Language): InvitationContent {
        val templateId = when (source) {
            SelectionSource.PREFERRED -> TemplateCatalog.ID_LINKED
            SelectionSource.ROTATION -> TemplateCatalog.ID_ROTATION
        }
        val rendered = renderer.render(templateId, language, facts.appDisplayName, facts.durationMinutes, selected.text)
        return InvitationContent(
            templateId = rendered.templateId,
            body = rendered.body,
            offeredIntentionId = selected.id,
            selectionSource = source,
            actions = listOf(InvitationAction.VIEW_OPTIONS, InvitationAction.LATER, InvitationAction.NOT_NOW),
        )
    }
}

/** Intention chosen for an Invitation, with the reason it was chosen. */
data class Selection(val intention: IntentionRef, val source: SelectionSource) {
    override fun toString(): String = "Selection(id=${intention.id}, source=$source)"
}

/**
 * Intention selection (6.4, 6.5, 8.9, D22). Deterministic: active Intentions ordered by id, no randomness.
 *
 * 1. The preferred Intention, if active, is the first candidate (source PREFERRED).
 * 2. 8.9 is a selection rule, not a block: if more than one is active and the candidate equals the last offered
 *    one, it is dropped. With one active Intention, that one is offered.
 * 3. Rotation: first active id greater than the last offered one, else the first active (source ROTATION).
 */
object IntentionSelector {
    fun select(intentions: List<IntentionRef>, preferredId: Long?, lastOfferedId: Long?): Selection? {
        val active = intentions.filter { it.active }.sortedBy { it.id }.distinctBy { it.id }
        if (active.isEmpty()) return null
        val preferred = preferredId?.let { id -> active.firstOrNull { it.id == id } }
        if (preferred != null && (active.size == 1 || preferred.id != lastOfferedId)) {
            return Selection(preferred, SelectionSource.PREFERRED)
        }
        if (active.size == 1) return Selection(active.first(), SelectionSource.ROTATION)
        val next = if (lastOfferedId == null) null else active.firstOrNull { it.id > lastOfferedId }
        return Selection(next ?: active.first(), SelectionSource.ROTATION)
    }
}

/** Options shown after "View options": at most [max] (D19, 3) active Intentions, the offered one first, then by id. */
object InvitationOptions {
    fun select(intentions: List<IntentionRef>, offeredId: Long?, max: Int): List<IntentionRef> {
        require(max >= 1) { "max must be at least 1" }
        val active = intentions.filter { it.active }.sortedBy { it.id }.distinctBy { it.id }
        val offered = active.firstOrNull { it.id == offeredId }
        return (listOfNotNull(offered) + active.filter { it !== offered }).take(max)
    }
}

/**
 * Default engine. Evaluation order (design.md, "Evaluation order"): classification, the five limits in order,
 * the Intention precondition (D16), selection, composition. One evaluation per Session is the caller's duty (DD2).
 */
class DefaultInsightEngine(
    private val limits: LimitsPolicy,
    private val provider: InsightProvider,
) : InsightEngine {

    override fun decide(input: DecisionInput): Decision {
        val s = input.session
        val reached = s.durationSeconds >= input.thresholdSeconds
        val facts = VerifiableFacts(
            appId = s.appId,
            appDisplayName = s.appDisplayName,
            durationSeconds = s.durationSeconds,
            durationMinutes = s.durationSeconds / 60,
            thresholdMinutes = input.thresholdSeconds / 60,
            reachedThreshold = reached,
        )
        if (!reached) return Decision.Skip(SkipReason.NOT_PROLONGED, facts)

        limits.firstBlock(input.limits, input.settings, input.nowMs, input.zone, s.alreadyInvited)
            ?.let { return Decision.Skip(it, facts) }

        val selection = IntentionSelector.select(input.intentions, input.preferredIntentionId, input.limits.lastOfferedIntentionId)
            ?: return Decision.Skip(SkipReason.NO_ACTIVE_INTENTION, facts)

        return Decision.Invite(provider.compose(facts, selection.intention, selection.source, input.language), facts)
    }
}
