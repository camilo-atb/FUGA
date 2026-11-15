package app.fuga.domain.spaces

import app.fuga.domain.intentions.Intention
import app.fuga.domain.model.DomainDefaults
import app.fuga.domain.validation.SpaceNameValidator
import app.fuga.domain.validation.TextProblem
import app.fuga.domain.validation.TextValidation

/**
 * A Space (R9): a physical place with an NFC tag, optionally linked to an Intention (D22: an Intention has at most one
 * Space). [tokenHash] is the SHA-256 of the tag's random value; the value itself is never stored (9.1). NFC is not a
 * security mechanism (9.11). toString is redacted: Space names and hashes are never logged (13.7).
 */
class Space(
    val id: Long,
    val name: String,
    val intentionId: Long?,
    val tokenHash: ByteArray,
) {
    fun copy(name: String = this.name, intentionId: Long? = this.intentionId): Space = Space(id, name, intentionId, tokenHash)

    override fun equals(other: Any?): Boolean =
        other is Space && id == other.id && name == other.name && intentionId == other.intentionId &&
            tokenHash.contentEquals(other.tokenHash)

    override fun hashCode(): Int = 31 * (31 * (31 * id.hashCode() + name.hashCode()) + (intentionId?.hashCode() ?: 0)) + tokenHash.contentHashCode()

    override fun toString(): String = "Space(id=$id, linked=${intentionId != null})"
}

/** Why a Space write was refused. A refusal never changes the stored state (9.3). */
sealed interface SpaceRejection {
    /** Empty or only spaces, or longer than the maximum after trimming (D19-N2). */
    data class InvalidName(val problem: TextProblem) : SpaceRejection

    /** The hash is not a SHA-256 digest (32 bytes). */
    data object InvalidTokenHash : SpaceRejection

    /** The chosen Intention is archived (D22, 9.3). */
    data object IntentionNotActive : SpaceRejection

    /** The chosen Intention does not exist (any more). */
    data object IntentionNotFound : SpaceRejection

    /** Another Space is already linked to that Intention (D22). */
    data object IntentionAlreadyLinked : SpaceRejection

    /** A Space with the same token hash is already registered. */
    data object DuplicateTag : SpaceRejection

    /** The Space does not exist (for example it was deleted meanwhile). */
    data object NotFound : SpaceRejection

    /** [max] Spaces are already registered (owner decision 15 Nov 2026). Delete one to register another. */
    data class LimitReached(val max: Int) : SpaceRejection
}

/** Outcome of a Space write. */
sealed interface SpaceWriteResult {
    data object Saved : SpaceWriteResult
    data class Rejected(val reason: SpaceRejection) : SpaceWriteResult

    /** Storage failed. The previous state is kept. */
    data object Failed : SpaceWriteResult
}

/**
 * Rules every Space store applies inside its write (design "Repositories"). Pure.
 *
 * [maxSpaces] is the maximum number of registered Spaces: 5 by owner decision of 15 Nov 2026 (closes PoC-8). It is an
 * injected value; only registering is limited, rename, relink and delete are not.
 */
class SpaceRules(
    private val names: SpaceNameValidator = SpaceNameValidator(),
    val maxSpaces: Int = DomainDefaults.SPACES_MAX,
    /** Maximum visible characters of a name, shown by the counter. It must equal the maximum [names] applies. */
    val nameMaxGraphemes: Int = DomainDefaults.SPACE_NAME_MAX_GRAPHEMES,
) {
    init {
        require(maxSpaces >= 1) { "maxSpaces must be at least 1" }
    }

    /** [LimitReached][SpaceRejection.LimitReached] when [currentCount] Spaces already fill the maximum, else null. */
    fun checkLimit(currentCount: Int): SpaceRejection? =
        if (currentCount >= maxSpaces) SpaceRejection.LimitReached(maxSpaces) else null

    /** Name rule on the raw text. [TextValidation.Valid.text] is the trimmed text to store. */
    fun checkName(raw: String): TextValidation = names.validate(raw)

    /** Visible characters of [raw] after trimming, for the on-screen counter (same count as the validation). */
    fun visibleNameLength(raw: String): Int = names.visibleLength(raw)

    fun checkHash(hash: ByteArray): SpaceRejection? = if (hash.size == TOKEN_HASH_BYTES) null else SpaceRejection.InvalidTokenHash

    /**
     * Linking [selfId] (null for a new Space) to [intention]: it must exist, be active, and not be linked to another
     * Space ([linkedSpaceId] is the Space currently linked to it, if any). Null means "allowed".
     */
    fun checkLink(intention: Intention?, linkedSpaceId: Long?, selfId: Long?): SpaceRejection? = when {
        intention == null -> SpaceRejection.IntentionNotFound
        !intention.isActive -> SpaceRejection.IntentionNotActive
        linkedSpaceId != null && linkedSpaceId != selfId -> SpaceRejection.IntentionAlreadyLinked
        else -> null
    }

    companion object {
        /** SHA-256 digest length. */
        const val TOKEN_HASH_BYTES = 32
    }
}

/** Immutable list of Spaces in id order plus the last id handed out. Ids are never reused. */
data class SpaceState(val spaces: List<Space> = emptyList(), val lastId: Long = 0) {
    fun find(id: Long): Space? = spaces.firstOrNull { it.id == id }
    fun findByHash(hash: ByteArray): Space? = spaces.firstOrNull { it.tokenHash.contentEquals(hash) }
    fun linkedTo(intentionId: Long): Space? = spaces.firstOrNull { it.intentionId == intentionId }
}

data class SpaceTransition(val state: SpaceState, val result: SpaceWriteResult)

/**
 * Pure in-memory model of the Space store, built on [SpaceRules]. Reference for the Room store and base of test
 * fakes; not a data source of the app. [lookup] gives the current stored Intention with an id, or null.
 */
class SpaceBook(private val rules: SpaceRules = SpaceRules()) {

    fun register(s: SpaceState, rawName: String, tokenHash: ByteArray, intentionId: Long?, lookup: (Long) -> Intention?): SpaceTransition {
        val name = when (val v = rules.checkName(rawName)) {
            is TextValidation.Invalid -> return rejected(s, SpaceRejection.InvalidName(v.problem))
            is TextValidation.Valid -> v.text
        }
        rules.checkHash(tokenHash)?.let { return rejected(s, it) }
        rules.checkLimit(s.spaces.size)?.let { return rejected(s, it) }
        if (s.findByHash(tokenHash) != null) return rejected(s, SpaceRejection.DuplicateTag)
        if (intentionId != null) {
            rules.checkLink(lookup(intentionId), s.linkedTo(intentionId)?.id, selfId = null)?.let { return rejected(s, it) }
        }
        val id = s.lastId + 1
        return saved(SpaceState(s.spaces + Space(id, name, intentionId, tokenHash.copyOf()), id))
    }

    /** Renaming never touches the hash: the tag is not rewritten (9.23). */
    fun rename(s: SpaceState, id: Long, rawName: String): SpaceTransition {
        if (s.find(id) == null) return rejected(s, SpaceRejection.NotFound)
        val name = when (val v = rules.checkName(rawName)) {
            is TextValidation.Invalid -> return rejected(s, SpaceRejection.InvalidName(v.problem))
            is TextValidation.Valid -> v.text
        }
        return saved(s.copy(spaces = s.spaces.map { if (it.id == id) it.copy(name = name) else it }))
    }

    /** [intentionId] null removes the link (always allowed). */
    fun setIntention(s: SpaceState, id: Long, intentionId: Long?, lookup: (Long) -> Intention?): SpaceTransition {
        if (s.find(id) == null) return rejected(s, SpaceRejection.NotFound)
        if (intentionId != null) {
            rules.checkLink(lookup(intentionId), s.linkedTo(intentionId)?.id, selfId = id)?.let { return rejected(s, it) }
        }
        return saved(s.copy(spaces = s.spaces.map { if (it.id == id) it.copy(intentionId = intentionId) else it }))
    }

    /** Deleting removes the hash, so the tag then reads as unregistered (9.8, 9.23). */
    fun delete(s: SpaceState, id: Long): SpaceTransition {
        if (s.find(id) == null) return rejected(s, SpaceRejection.NotFound)
        return saved(s.copy(spaces = s.spaces.filterNot { it.id == id }))
    }

    /** Archive or delete of an Intention (5.6, 5.7): drop the link and keep the Space. */
    fun clearAssociationsTo(s: SpaceState, intentionId: Long): SpaceState =
        s.copy(spaces = s.spaces.map { if (it.intentionId == intentionId) it.copy(intentionId = null) else it })

    private fun saved(s: SpaceState) = SpaceTransition(s, SpaceWriteResult.Saved)
    private fun rejected(s: SpaceState, r: SpaceRejection) = SpaceTransition(s, SpaceWriteResult.Rejected(r))
}
