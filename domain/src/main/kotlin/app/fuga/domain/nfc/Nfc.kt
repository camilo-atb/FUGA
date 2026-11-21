package app.fuga.domain.nfc

import app.fuga.domain.model.DomainDefaults
import app.fuga.domain.model.Hex
import java.security.MessageDigest
import java.security.SecureRandom

/** Source of random bytes. Production uses [SecureRandomBytes]; tests may pass a fixed source. */
fun interface RandomBytes {
    fun next(count: Int): ByteArray
}

class SecureRandomBytes(private val secure: SecureRandom = SecureRandom()) : RandomBytes {
    override fun next(count: Int): ByteArray = ByteArray(count).also { secure.nextBytes(it) }
}

sealed interface NdefParse {
    /** The payload bytes of a valid FUGA record ([payload] is the 16-byte value read from the tag). */
    class Valid(val payload: ByteArray) : NdefParse
    data object InvalidFormat : NdefParse
}

/**
 * NFC value codec (R9). It builds and parses the bytes of one NDEF short MIME record and hashes the value. It does not
 * use any NFC API. NFC is not a security mechanism (9.11): the hash only prevents a database copy from writing a valid
 * tag; it does not prevent cloning.
 *
 * The stored form is the SHA-256 of the 16-byte value ([hash], [hashHex]); the raw value is never stored or logged.
 * [mimeType] is a parameter (design: "for example application/vnd.fuga.space"; confirmed with PoC-8, H12).
 */
class NfcTokenCodec(
    private val random: RandomBytes = SecureRandomBytes(),
    val mimeType: String = DEFAULT_MIME_TYPE,
) {
    private val typeBytes: ByteArray = mimeType.toByteArray(Charsets.US_ASCII)

    init {
        require(typeBytes.isNotEmpty() && typeBytes.size <= 255) { "invalid MIME type length" }
        require(String(typeBytes, Charsets.US_ASCII) == mimeType) { "MIME type must be ASCII" }
    }

    /** A new random 16-byte value. */
    fun generate(): ByteArray = random.next(VALUE_LENGTH_BYTES)

    fun hash(value: ByteArray): ByteArray = MessageDigest.getInstance("SHA-256").digest(value)

    fun hashHex(value: ByteArray): String = Hex.encode(hash(value))

    /** Constant-time comparison of the hash of [value] with a stored hash. */
    fun matches(value: ByteArray, storedHash: ByteArray): Boolean = MessageDigest.isEqual(hash(value), storedHash)

    /** One NDEF record: MB=1, ME=1, SR=1, TNF=media-type (0x02), type, 16-byte payload. */
    fun buildRecord(value: ByteArray): ByteArray {
        require(value.size == VALUE_LENGTH_BYTES) { "the value must have $VALUE_LENGTH_BYTES bytes" }
        val out = ByteArray(3 + typeBytes.size + value.size)
        out[0] = HEADER_SHORT_MIME
        out[1] = typeBytes.size.toByte()
        out[2] = value.size.toByte()
        typeBytes.copyInto(out, 3)
        value.copyInto(out, 3 + typeBytes.size)
        return out
    }

    /** Validates structure, MIME type and payload length; anything else is [NdefParse.InvalidFormat] (9.5). */
    fun parseRecord(bytes: ByteArray): NdefParse {
        if (bytes.size < 3) return NdefParse.InvalidFormat
        if (bytes[0] != HEADER_SHORT_MIME) return NdefParse.InvalidFormat
        val typeLength = bytes[1].toInt() and 0xFF
        val payloadLength = bytes[2].toInt() and 0xFF
        if (typeLength != typeBytes.size || payloadLength != VALUE_LENGTH_BYTES) return NdefParse.InvalidFormat
        if (bytes.size != 3 + typeLength + payloadLength) return NdefParse.InvalidFormat
        if (!bytes.copyOfRange(3, 3 + typeLength).contentEquals(typeBytes)) return NdefParse.InvalidFormat
        return NdefParse.Valid(bytes.copyOfRange(3 + typeLength, bytes.size))
    }

    companion object {
        /** Fixed by the design (9.1): 16 bytes. */
        const val VALUE_LENGTH_BYTES = 16
        const val DEFAULT_MIME_TYPE = "application/vnd.fuga.space"
        private const val HEADER_SHORT_MIME: Byte = 0xD2.toByte()
    }
}

/** An accepted Invitation that may be linked to an Arrival. [acceptedAtMs] is when the acceptance response was recorded. */
data class LinkCandidate(
    val invitationId: Long,
    val chosenIntentionId: Long?,
    val acceptedAtMs: Long,
    val alreadyHasArrival: Boolean,
    /** The Invitation was a Demo_Mode one. */
    val demo: Boolean = false,
)

/**
 * Pure Arrival link rule (DD3, closed): an Arrival links to an accepted Invitation whose chosen Intention is the one
 * linked to that Space, accepted at most [windowMinutes] before the Arrival (both ends inclusive); the most recent
 * qualifying one wins; an Invitation that already has an Arrival is not linked again (the later Arrival stays
 * independent). A Demo Invitation links only to a Demo Arrival and a normal one only to a normal Arrival (the spec is
 * silent; the owner reviews this). An acceptance later than the Arrival (the wall clock went backwards) never links.
 * The window is a parameter (default 60). An Arrival proves proximity to the Space only (9.17).
 */
class ArrivalLinker(val windowMinutes: Int = DomainDefaults.ARRIVAL_LINK_WINDOW_MINUTES) {
    init {
        require(windowMinutes >= 0) { "windowMinutes must not be negative" }
    }

    /** Id of the Invitation to link, or null (the Arrival is then saved independently). */
    fun link(
        arrivalAtMs: Long,
        spaceIntentionId: Long?,
        candidates: List<LinkCandidate>,
        arrivalDemo: Boolean = false,
    ): Long? {
        if (spaceIntentionId == null) return null
        val windowMs = windowMinutes * 60_000L
        return candidates
            .filter { !it.alreadyHasArrival && it.chosenIntentionId == spaceIntentionId && it.demo == arrivalDemo }
            .filter { arrivalAtMs - it.acceptedAtMs in 0..windowMs }
            .maxWithOrNull(compareBy<LinkCandidate>({ it.acceptedAtMs }, { it.invitationId }))
            ?.invitationId
    }
}

/**
 * One touch is one Arrival. Two reads of the same Space less than [windowMs] apart (monotonic time) are the same touch:
 * the second is not recorded. Covers a repeated delivery of the same intent, onCreate plus onNewIntent and a tag held
 * in the field. Pure and thread-safe; the caller passes the monotonic time. Different Spaces never suppress each other.
 */
class ArrivalDebounce(val windowMs: Long = DomainDefaults.ARRIVAL_DEBOUNCE_MS) {
    init {
        require(windowMs >= 0) { "windowMs must not be negative" }
    }

    private val last = HashMap<Long, Long>()

    /** True when this read is a new touch (and remembers it); false when it repeats the last one. */
    @Synchronized
    fun admit(spaceId: Long, nowMs: Long): Boolean {
        val before = last[spaceId]
        // A time that went backwards is treated as a new touch: recording twice is better than losing a visit.
        if (before != null && nowMs - before in 0 until windowMs) return false
        last[spaceId] = nowMs
        return true
    }

    /** Forgets the last touch of [spaceId] (the write failed, so the next touch must be recorded). */
    @Synchronized
    fun release(spaceId: Long) {
        last.remove(spaceId)
    }
}
