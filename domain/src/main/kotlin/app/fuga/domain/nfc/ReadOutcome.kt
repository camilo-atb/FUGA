package app.fuga.domain.nfc

import app.fuga.domain.spaces.Space

/**
 * What a tag read means for the Person (R9: 9.5, 9.18). Exactly one outcome per read. F3 only classifies and shows it;
 * recording an Arrival comes later. A Recognized tag proves nothing beyond "this tag belongs to that Space".
 */
sealed interface ReadOutcome {
    /** A valid FUGA record whose SHA-256 matches a stored Space. */
    data class Recognized(val spaceId: Long) : ReadOutcome

    /** A valid FUGA record whose hash is not stored (for example the tag of a deleted Space). */
    data object Unregistered : ReadOutcome

    /** A complete read whose content is not a FUGA record. */
    data object InvalidFormat : ReadOutcome

    /** An empty, cut or failed read. Never reported as invalid format (9.18). */
    data object IncompleteRead : ReadOutcome
}

/**
 * Pure mapping of a classified read ([TagRead], see [TagReadClassifier]) and the stored Spaces to a [ReadOutcome].
 * No NFC API, no storage, no logging. The value read is only hashed here; the caller drops it afterwards.
 */
class ReadOutcomeClassifier(private val codec: NfcTokenCodec = NfcTokenCodec()) {

    fun classify(read: TagRead, stored: List<Space>): ReadOutcome = when (read) {
        TagRead.Blank, TagRead.Incomplete -> ReadOutcome.IncompleteRead
        TagRead.Foreign -> ReadOutcome.InvalidFormat
        is TagRead.Fuga -> {
            val hash = codec.hash(read.value)
            stored.firstOrNull { it.tokenHash.contentEquals(hash) }
                ?.let { ReadOutcome.Recognized(it.id) }
                ?: ReadOutcome.Unregistered
        }
    }
}
