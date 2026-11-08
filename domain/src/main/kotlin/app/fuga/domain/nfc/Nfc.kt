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
)

/**
 * Pure Arrival link rule (DD3, closed): an Arrival links to an accepted Invitation whose chosen Intention is the one
 * linked to that Space, accepted at most [windowMinutes] before the Arrival; the most recent qualifying one wins; an
 * Invitation that already has an Arrival is not linked again. The window is a parameter (default 60).
 * An Arrival proves proximity to the Space only (9.17).
 */
class ArrivalLinker(val windowMinutes: Int = DomainDefaults.ARRIVAL_LINK_WINDOW_MINUTES) {
    init {
        require(windowMinutes >= 0) { "windowMinutes must not be negative" }
    }

    /** Id of the Invitation to link, or null (the Arrival is then saved independently). */
    fun link(arrivalAtMs: Long, spaceIntentionId: Long?, candidates: List<LinkCandidate>): Long? {
        if (spaceIntentionId == null) return null
        val windowMs = windowMinutes * 60_000L
        return candidates
            .filter { !it.alreadyHasArrival && it.chosenIntentionId == spaceIntentionId }
            .filter { arrivalAtMs - it.acceptedAtMs in 0..windowMs }
            .maxWithOrNull(compareBy<LinkCandidate>({ it.acceptedAtMs }, { it.invitationId }))
            ?.invitationId
    }
}
