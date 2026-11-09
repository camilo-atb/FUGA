package app.fuga.domain.intentions

import app.fuga.domain.model.IntentionRef
import app.fuga.domain.validation.IntentionValidator
import app.fuga.domain.validation.TextProblem
import app.fuga.domain.validation.TextValidation

/**
 * An Intention (R5, glossary): a phrase of 1 to 80 code points (D19), stored trimmed, either active or archived.
 * It has no date, subtasks, completion checkbox or reminders (5.11). toString is redacted: Intention text is never
 * logged (5.8).
 */
data class Intention(val id: Long, val text: String, val isActive: Boolean) {
    fun toRef(): IntentionRef = IntentionRef(id, text, isActive)

    override fun toString(): String = "Intention(id=$id, active=$isActive)"
}

/** Why a write was refused. A refusal never changes the stored state (5.2, 5.3, 5.4, 5.13). */
sealed interface IntentionRejection {
    /** Empty or only spaces (5.2), or longer than the maximum after trimming (5.3). */
    data class InvalidText(val problem: TextProblem) : IntentionRejection

    /** Creating one more would exceed the active maximum (5.4). */
    data object ActiveLimitOnCreate : IntentionRejection

    /** Reactivating would exceed the active maximum (5.13). */
    data object ActiveLimitOnReactivate : IntentionRejection

    /** The Intention no longer exists (for example it was deleted elsewhere). */
    data object NotFound : IntentionRejection
}

/** Outcome of a create, archive, reactivate or delete. */
sealed interface IntentionWriteResult {
    data object Saved : IntentionWriteResult
    data class Rejected(val reason: IntentionRejection) : IntentionWriteResult

    /** Storage failed. The previous state is kept (5.9). */
    data object Failed : IntentionWriteResult
}

/**
 * The rules every Intention store applies inside its write (design "Repositories": validator and active maximum
 * inside the write transaction). Pure: the store reads the current facts, asks, then writes only on acceptance.
 */
class IntentionRules(private val validator: IntentionValidator = IntentionValidator()) {

    sealed interface CreateDecision {
        /** [text] is the trimmed text to store. */
        data class Accept(val text: String) : CreateDecision
        data class Reject(val reason: IntentionRejection) : CreateDecision
    }

    /** Text first (5.2, 5.3), then the active maximum (5.4). */
    fun checkCreate(raw: String, activeCount: Int): CreateDecision =
        when (val v = validator.validate(raw)) {
            is TextValidation.Invalid -> CreateDecision.Reject(IntentionRejection.InvalidText(v.problem))
            is TextValidation.Valid ->
                if (validator.canActivate(activeCount)) CreateDecision.Accept(v.text)
                else CreateDecision.Reject(IntentionRejection.ActiveLimitOnCreate)
        }

    /** Null means "allowed". Reactivating an Intention that is already active is allowed and changes nothing. */
    fun checkReactivate(target: Intention?, activeCount: Int): IntentionRejection? = when {
        target == null -> IntentionRejection.NotFound
        target.isActive -> null
        !validator.canActivate(activeCount) -> IntentionRejection.ActiveLimitOnReactivate
        else -> null
    }

    /** Archive and delete only need the Intention to exist. Archiving an archived one changes nothing. */
    fun checkExists(target: Intention?): IntentionRejection? = if (target == null) IntentionRejection.NotFound else null
}

/** Immutable list of Intentions plus the last id handed out. Ids are never reused, even after a delete. */
data class IntentionState(val items: List<Intention> = emptyList(), val lastId: Long = 0) {
    val active: List<Intention> get() = items.filter { it.isActive }
    val archived: List<Intention> get() = items.filterNot { it.isActive }
    val activeCount: Int get() = items.count { it.isActive }
    fun find(id: Long): Intention? = items.firstOrNull { it.id == id }
}

data class IntentionTransition(val state: IntentionState, val result: IntentionWriteResult)

/**
 * Pure in-memory model of the Intention store, built on [IntentionRules]. It is the reference the Room store is
 * compared with in tests (Property 20) and the base of the test fakes. It is not a data source of the app.
 */
class IntentionBook(private val rules: IntentionRules = IntentionRules()) {

    fun create(s: IntentionState, raw: String): IntentionTransition =
        when (val d = rules.checkCreate(raw, s.activeCount)) {
            is IntentionRules.CreateDecision.Reject -> rejected(s, d.reason)
            is IntentionRules.CreateDecision.Accept -> {
                val id = s.lastId + 1
                saved(IntentionState(s.items + Intention(id, d.text, isActive = true), id))
            }
        }

    fun archive(s: IntentionState, id: Long): IntentionTransition {
        rules.checkExists(s.find(id))?.let { return rejected(s, it) }
        return saved(s.copy(items = s.items.map { if (it.id == id) it.copy(isActive = false) else it }))
    }

    fun reactivate(s: IntentionState, id: Long): IntentionTransition {
        rules.checkReactivate(s.find(id), s.activeCount)?.let { return rejected(s, it) }
        return saved(s.copy(items = s.items.map { if (it.id == id) it.copy(isActive = true) else it }))
    }

    fun delete(s: IntentionState, id: Long): IntentionTransition {
        rules.checkExists(s.find(id))?.let { return rejected(s, it) }
        return saved(s.copy(items = s.items.filterNot { it.id == id }))
    }

    private fun saved(s: IntentionState) = IntentionTransition(s, IntentionWriteResult.Saved)
    private fun rejected(s: IntentionState, r: IntentionRejection) = IntentionTransition(s, IntentionWriteResult.Rejected(r))
}
