package app.fuga.domain.nfc

import app.fuga.domain.intentions.Intention
import app.fuga.domain.model.Clock
import app.fuga.domain.spaces.SpaceRejection
import app.fuga.domain.spaces.SpaceRules
import app.fuga.domain.validation.TextValidation
import java.time.Duration

/** Why a registration ended in [RegistrationState.Failed]. Nothing is saved in any of them (9.20). */
sealed interface RegistrationFailure {
    /** The write was refused or interrupted twice (the first try plus the one automatic retry). */
    data object WriteFailed : RegistrationFailure

    /** The write went through but the read-back did not match, also after the one automatic retry. */
    data object VerifyFailed : RegistrationFailure

    /** No NDEF support, read-only, or too small. */
    data object IncompatibleTag : RegistrationFailure

    /** The tag already holds a FUGA value whose hash is a stored Space. Nothing is written (9.23). */
    data object AlreadyRegistered : RegistrationFailure

    data object NfcOff : RegistrationFailure
    data object SaveFailed : RegistrationFailure

    /** The store refused the Space after the tag was verified (for example the limit was reached meanwhile). */
    data class Rejected(val reason: SpaceRejection) : RegistrationFailure
}

/**
 * Registration states (design "Registration state machine"). Names are redacted in [toString] (13.7). The token never
 * appears in a state. [WaitingForTag.holdStill] is the transient weak-read signal: the tag left or was read
 * incompletely; the same token is still pending (9.19).
 */
sealed interface RegistrationState {
    data object Idle : RegistrationState

    class WaitingForTag(val name: String, val intentionId: Long?, val deadlineMs: Long, val holdStill: Boolean = false) : RegistrationState {
        override fun equals(other: Any?): Boolean = other is WaitingForTag && name == other.name &&
            intentionId == other.intentionId && deadlineMs == other.deadlineMs && holdStill == other.holdStill

        override fun hashCode(): Int = ((name.hashCode() * 31 + (intentionId?.hashCode() ?: 0)) * 31 + deadlineMs.hashCode()) * 31 + holdStill.hashCode()
        override fun toString(): String = "WaitingForTag(deadlineMs=$deadlineMs, holdStill=$holdStill)"
    }

    /** A tag is in contact: the existing content is checked, then the record is written and read back. */
    class Writing(val name: String, val intentionId: Long?) : RegistrationState {
        override fun toString(): String = "Writing"
    }

    /** The adapter verified the read-back; the Space is being stored. The token is already dropped. */
    class Verifying(val name: String, val intentionId: Long?) : RegistrationState {
        override fun toString(): String = "Verifying"
    }

    data class Saved(val spaceId: Long) : RegistrationState
    data class Failed(val reason: RegistrationFailure) : RegistrationState
    data object Cancelled : RegistrationState
    data object TimedOut : RegistrationState
}

/** What the store looks like when a registration is requested. */
class RegistrationContext(
    val spaceCount: Int,
    /** The chosen Intention as stored, or null if none was chosen or it does not exist. */
    val intention: Intention?,
    /** The Space currently linked to the chosen Intention, if any. */
    val linkedSpaceId: Long?,
)

sealed interface BeginResult {
    data object Started : BeginResult
    data class Rejected(val reason: SpaceRejection) : BeginResult

    /** A registration is already waiting or running. */
    data object Busy : BeginResult
}

/** What the tag held before FUGA touches it, as classified by the platform adapter and the store. */
enum class TagContent {
    /** Blank, empty NDEF message, a foreign record, or a FUGA value whose hash is not stored (a deleted Space, 9.23). */
    WRITABLE,

    /** A FUGA value whose hash matches a stored Space. */
    ALREADY_REGISTERED,

    /** The read failed or was cut (weak read). Not "invalid format". */
    INCOMPLETE,

    /** No NDEF and not formattable, or unusable. */
    INCOMPATIBLE,
}

/** Result of one write-and-read-back attempt on the tag. [VERIFIED] means the read-back equals the written bytes. */
enum class WriteOutcome { VERIFIED, WRITE_FAILED, VERIFY_FAILED, INCOMPATIBLE, TAG_LOST }

/** What to do next after a tag step. */
sealed interface RegistrationStep {
    /** Write (or write again) this NDEF record, then report [SpaceRegistration.onWriteResult]. */
    class Write(val record: ByteArray) : RegistrationStep {
        override fun toString(): String = "Write"
    }

    /** The tag is verified: store the Space with this hash, then report [SpaceRegistration.onSaved] or a failure. */
    class Save(val name: String, val tokenHash: ByteArray, val intentionId: Long?) : RegistrationStep {
        override fun toString(): String = "Save"
    }

    /** Nothing more to do with this tag; read [SpaceRegistration.state]. */
    data object Stop : RegistrationStep
}

/**
 * Space registration state machine (R9: 9.1, 9.10, 9.19, 9.20, 9.23). Pure: time comes from the injected [clock]
 * (monotonic [Clock.elapsedRealtimeMs]) and the wait is the injected [timeout]. It does no NFC and no storage; the
 * caller feeds it events and performs the steps it returns.
 *
 * Rules:
 * - [begin] validates name, Intention and the Space limit before waiting, so nothing is written to a tag for a request
 *   that cannot be saved. It then creates one random token that lives only in memory and is zero-filled when the
 *   attempt ends in any way.
 * - Only [RegistrationState.WaitingForTag] reacts to a tag. After Cancelled, TimedOut, Failed or Saved a tag event is
 *   ignored and nothing is written.
 * - A weak read keeps the machine waiting with the same token. A failed write or read-back is retried [maxWriteRetries]
 *   times (1) per tag contact; then the registration fails.
 * - The only way to [RegistrationStep.Save] is [onWriteResult] with [WriteOutcome.VERIFIED].
 *
 * Thread-safe: every public method is synchronized, so a tag event and the timer cannot interleave.
 */
class SpaceRegistration(
    private val clock: Clock,
    val timeout: Duration,
    private val codec: NfcTokenCodec = NfcTokenCodec(),
    private val rules: SpaceRules = SpaceRules(),
    private val maxWriteRetries: Int = 1,
) {
    init {
        require(!timeout.isNegative && !timeout.isZero) { "timeout must be positive" }
        require(maxWriteRetries >= 0) { "maxWriteRetries must not be negative" }
    }

    private var current: RegistrationState = RegistrationState.Idle
    private var token: ByteArray? = null
    private var retriesUsed = 0
    private var pendingDeadline: Long = 0

    val state: RegistrationState
        @Synchronized get() = current

    /** SHA-256 of a value read from a tag, for the "already registered" lookup. */
    fun hashOf(value: ByteArray): ByteArray = codec.hash(value)

    /**
     * Starts waiting for a tag. Allowed from Idle and from every ended state (Saved, Failed, Cancelled, TimedOut), so
     * a retry and "try another tag" both call it and get a NEW token. Returns [BeginResult.Busy] while waiting.
     */
    @Synchronized
    fun begin(rawName: String, intentionId: Long?, context: RegistrationContext): BeginResult {
        when (current) {
            is RegistrationState.WaitingForTag, is RegistrationState.Writing, is RegistrationState.Verifying -> return BeginResult.Busy
            else -> Unit
        }
        val name = when (val v = rules.checkName(rawName)) {
            is TextValidation.Invalid -> return BeginResult.Rejected(SpaceRejection.InvalidName(v.problem))
            is TextValidation.Valid -> v.text
        }
        rules.checkLimit(context.spaceCount)?.let { return BeginResult.Rejected(it) }
        if (intentionId != null) {
            rules.checkLink(context.intention, context.linkedSpaceId, selfId = null)?.let { return BeginResult.Rejected(it) }
        }
        dropToken()
        token = codec.generate()
        retriesUsed = 0
        current = RegistrationState.WaitingForTag(name, intentionId, clock.elapsedRealtimeMs() + timeout.toMillis())
        return BeginResult.Started
    }

    /** Ends the wait if the deadline has passed (equal counts as passed). Returns the state. */
    @Synchronized
    fun tick(): RegistrationState {
        expireIfDue()
        return current
    }

    /** The Person cancelled. Effective only while waiting; a write in progress is not interrupted. */
    @Synchronized
    fun cancel(): RegistrationState {
        expireIfDue()
        if (current is RegistrationState.WaitingForTag) end(RegistrationState.Cancelled)
        return current
    }

    /** NFC was turned off. Ends a wait; a running write reports its own result. */
    @Synchronized
    fun onNfcOff(): RegistrationState {
        if (current is RegistrationState.WaitingForTag) end(RegistrationState.Failed(RegistrationFailure.NfcOff))
        return current
    }

    /** Back to Idle after the outcome was shown. Ignored while waiting or running. */
    @Synchronized
    fun dismiss(): RegistrationState {
        when (current) {
            is RegistrationState.WaitingForTag, is RegistrationState.Writing, is RegistrationState.Verifying -> Unit
            else -> current = RegistrationState.Idle
        }
        return current
    }

    /**
     * A tag came into contact. True means "process it" (the state is now Writing). False means ignore it: not waiting,
     * already busy, cancelled, timed out or ended.
     */
    @Synchronized
    fun onTagDiscovered(): Boolean {
        expireIfDue()
        val waiting = current as? RegistrationState.WaitingForTag ?: return false
        retriesUsed = 0
        pendingDeadline = waiting.deadlineMs
        current = RegistrationState.Writing(waiting.name, waiting.intentionId)
        return true
    }

    /** What the tag held, reported after [onTagDiscovered] returned true. */
    @Synchronized
    fun onExistingTag(content: TagContent): RegistrationStep {
        val writing = current as? RegistrationState.Writing ?: return RegistrationStep.Stop
        return when (content) {
            TagContent.WRITABLE -> RegistrationStep.Write(codec.buildRecord(token!!))
            TagContent.ALREADY_REGISTERED -> stop(RegistrationState.Failed(RegistrationFailure.AlreadyRegistered))
            TagContent.INCOMPATIBLE -> stop(RegistrationState.Failed(RegistrationFailure.IncompatibleTag))
            TagContent.INCOMPLETE -> stopWaiting(writing)
        }
    }

    /** Result of one write-and-read-back attempt. */
    @Synchronized
    fun onWriteResult(outcome: WriteOutcome): RegistrationStep {
        val writing = current as? RegistrationState.Writing ?: return RegistrationStep.Stop
        return when (outcome) {
            WriteOutcome.VERIFIED -> {
                val hash = codec.hash(token!!)
                dropToken()
                current = RegistrationState.Verifying(writing.name, writing.intentionId)
                RegistrationStep.Save(writing.name, hash, writing.intentionId)
            }
            WriteOutcome.TAG_LOST -> stopWaiting(writing)
            WriteOutcome.INCOMPATIBLE -> stop(RegistrationState.Failed(RegistrationFailure.IncompatibleTag))
            WriteOutcome.WRITE_FAILED, WriteOutcome.VERIFY_FAILED -> {
                if (retriesUsed < maxWriteRetries) {
                    retriesUsed++
                    RegistrationStep.Write(codec.buildRecord(token!!))
                } else {
                    val reason = if (outcome == WriteOutcome.VERIFY_FAILED) RegistrationFailure.VerifyFailed else RegistrationFailure.WriteFailed
                    stop(RegistrationState.Failed(reason))
                }
            }
        }
    }

    @Synchronized
    fun onSaved(spaceId: Long): RegistrationState {
        if (current is RegistrationState.Verifying) end(RegistrationState.Saved(spaceId))
        return current
    }

    /** The store refused the verified Space. */
    @Synchronized
    fun onSaveRejected(reason: SpaceRejection): RegistrationState = endAfterSave(RegistrationFailure.Rejected(reason))

    /** Storage failed, or could not be read to check for a registered tag. */
    @Synchronized
    fun onSaveFailed(): RegistrationState = endAfterSave(RegistrationFailure.SaveFailed)

    private fun endAfterSave(reason: RegistrationFailure): RegistrationState {
        if (current is RegistrationState.Verifying || current is RegistrationState.Writing) end(RegistrationState.Failed(reason))
        return current
    }

    private fun expireIfDue() {
        val waiting = current as? RegistrationState.WaitingForTag ?: return
        if (clock.elapsedRealtimeMs() >= waiting.deadlineMs) end(RegistrationState.TimedOut)
    }

    /** Back to waiting with the SAME token and deadline: the tag was read or written only partly (9.19). */
    private fun stopWaiting(writing: RegistrationState.Writing): RegistrationStep {
        val deadline = pendingDeadline
        current = RegistrationState.WaitingForTag(writing.name, writing.intentionId, deadline, holdStill = true)
        return RegistrationStep.Stop
    }

    private fun stop(next: RegistrationState): RegistrationStep {
        end(next)
        return RegistrationStep.Stop
    }

    private fun end(next: RegistrationState) {
        dropToken()
        current = next
    }

    private fun dropToken() {
        token?.fill(0)
        token = null
    }
}
