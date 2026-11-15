package app.fuga.domain.nfc

/** Where in one attempt an I/O failure happened. */
enum class IoPhase { WRITE, READBACK }

/**
 * Presence-based classification of a failed tag attempt (9.18, 9.20). A tag that left the field mid-I/O is a weak
 * contact ([WriteOutcome.TAG_LOST], "hold still"), never a defective tag. A tag is defective only if it is still
 * reachable and refuses the write ([WriteOutcome.WRITE_FAILED]) or the verification ([WriteOutcome.VERIFY_FAILED]).
 *
 * Table:
 * - connect failed                                   -> TAG_LOST
 * - connected, no I/O failure                        -> null (no failure to classify)
 * - connected, I/O failed, reconnect failed          -> TAG_LOST
 * - connected, I/O failed, reconnect ok, WRITE       -> WRITE_FAILED
 * - connected, I/O failed, reconnect ok, READBACK    -> VERIFY_FAILED
 */
object PresenceClassifier {
    fun classify(
        connectSucceeded: Boolean,
        ioFailedAfterConnect: Boolean,
        phase: IoPhase,
        reconnectSucceeded: Boolean,
    ): WriteOutcome? = when {
        !connectSucceeded -> WriteOutcome.TAG_LOST
        !ioFailedAfterConnect -> null
        !reconnectSucceeded -> WriteOutcome.TAG_LOST
        phase == IoPhase.WRITE -> WriteOutcome.WRITE_FAILED
        else -> WriteOutcome.VERIFY_FAILED
    }
}
