package app.fuga.domain.nfc

/** What the fresh read in the connection produced. */
sealed interface FreshRead {
    /** A message was read; [message] is its bytes, or null when the tag reported no message. */
    class Message(val message: ByteArray?) : FreshRead {
        override fun toString(): String = "Message"
    }

    /** The read threw an I/O or security error (the tag left, weak coupling). */
    data object Failed : FreshRead

    /** The tag answered with bytes that are not a well-formed NDEF message. */
    data object Malformed : FreshRead
}

/** Classification of what a tag held, before the stored hashes are consulted. */
sealed interface TagRead {
    /** Both sources are empty (or the tag is unformatted). Writable. */
    data object Blank : TagRead

    /** Content that is not a FUGA record. Writable. */
    data object Foreign : TagRead

    /** A valid FUGA record; the caller checks whether its hash is stored. */
    class Fuga(val value: ByteArray) : TagRead {
        override fun toString(): String = "Fuga"
    }

    /** A weak read: something is on the tag, or the read failed, and it cannot be told what. Nothing is written (9.19). */
    data object Incomplete : TagRead
}

/**
 * Pure classification of a tag's existing content from two sources: the message the system read at discovery
 * ([cached], `Ndef.cachedNdefMessage`) and the fresh read in the connection ([fresh]). A weak read can leave one of
 * them empty while the other still shows what is on a registered tag, so an empty source never overrides a non-empty
 * one. No timing rule here (the weak-read boundary is [PENDING: PoC-8 follow-up]).
 *
 * | cached                | fresh                    | result                                  |
 * |-----------------------|--------------------------|-----------------------------------------|
 * | empty                 | empty                    | Blank                                   |
 * | any non-empty         | empty                    | valid FUGA in cached: Fuga, else Incomplete |
 * | any                   | read failed              | valid FUGA in cached: Fuga, else Incomplete |
 * | empty / foreign       | valid FUGA               | Fuga(fresh)                             |
 * | valid FUGA            | foreign                  | Fuga(cached)                            |
 * | valid FUGA a          | valid FUGA a             | Fuga(a)                                 |
 * | valid FUGA a          | valid FUGA b (a != b)    | Incomplete                              |
 * | empty / foreign       | foreign                  | Foreign                                 |
 * | valid FUGA            | malformed                | Fuga(cached)                            |
 * | otherwise             | malformed                | Foreign                                 |
 */
class TagReadClassifier(private val codec: NfcTokenCodec = NfcTokenCodec()) {

    fun classify(cached: ByteArray?, fresh: FreshRead): TagRead {
        val cachedEmpty = isEmpty(cached)
        val cachedFuga = if (cachedEmpty) null else fugaValue(cached!!)
        return when (fresh) {
            FreshRead.Failed -> cachedFuga?.let { TagRead.Fuga(it) } ?: TagRead.Incomplete
            FreshRead.Malformed -> cachedFuga?.let { TagRead.Fuga(it) } ?: TagRead.Foreign
            is FreshRead.Message -> {
                val freshEmpty = isEmpty(fresh.message)
                val freshFuga = if (freshEmpty) null else fugaValue(fresh.message!!)
                when {
                    freshFuga != null && cachedFuga != null ->
                        if (freshFuga.contentEquals(cachedFuga)) TagRead.Fuga(freshFuga) else TagRead.Incomplete
                    freshFuga != null -> TagRead.Fuga(freshFuga)
                    cachedFuga != null -> TagRead.Fuga(cachedFuga)
                    freshEmpty && cachedEmpty -> TagRead.Blank
                    freshEmpty -> TagRead.Incomplete
                    else -> TagRead.Foreign
                }
            }
        }
    }

    private fun fugaValue(message: ByteArray): ByteArray? = (codec.parseRecord(message) as? NdefParse.Valid)?.payload

    private companion object {
        /** An NDEF message made of one empty record (TNF_EMPTY). */
        val EMPTY_RECORD = byteArrayOf(0x10, 0x00, 0x00)

        fun isEmpty(message: ByteArray?): Boolean = message == null || message.isEmpty() || message.contentEquals(EMPTY_RECORD)
    }
}
