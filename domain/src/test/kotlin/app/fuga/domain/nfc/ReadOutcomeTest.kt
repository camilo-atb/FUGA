package app.fuga.domain.nfc

import app.fuga.domain.spaces.Space
import app.fuga.domain.support.propRandom
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class ReadOutcomeTest {
    private val codec = NfcTokenCodec()
    private val tags = TagReadClassifier(codec)
    private val outcomes = ReadOutcomeClassifier(codec)

    private val stored = ByteArray(16) { 1 }
    private val other = ByteArray(16) { 2 }
    private val spaces = listOf(Space(7, "Desk", null, codec.hash(stored)))
    private val foreign = byteArrayOf(0xD1.toByte(), 0x01, 0x03, 0x54, 0x02, 0x65, 0x6E)

    /** Classification of one complete message, as the launch intent path does it. */
    private fun fromMessage(message: ByteArray?): ReadOutcome =
        outcomes.classify(tags.classify(message, FreshRead.Message(message)), spaces)

    @Test
    fun aStoredHashIsRecognized() {
        assertEquals(ReadOutcome.Recognized(7), fromMessage(codec.buildRecord(stored)))
    }

    @Test
    fun aValidFugaRecordWithoutAStoredHashIsUnregistered() {
        assertEquals(ReadOutcome.Unregistered, fromMessage(codec.buildRecord(other)))
        assertEquals(ReadOutcome.Unregistered, outcomes.classify(TagRead.Fuga(stored), emptyList()))
    }

    @Test
    fun aCompleteReadThatIsNotAFugaRecordIsInvalidFormat() {
        assertEquals(ReadOutcome.InvalidFormat, fromMessage(foreign))
        assertEquals(ReadOutcome.InvalidFormat, fromMessage(codec.buildRecord(stored).copyOf(10)))
        assertEquals(ReadOutcome.InvalidFormat, outcomes.classify(TagRead.Foreign, spaces))
    }

    @Test
    fun anEmptyIncompleteOrFailedReadIsIncompleteNeverInvalidFormat() {
        assertEquals(ReadOutcome.IncompleteRead, fromMessage(null))
        assertEquals(ReadOutcome.IncompleteRead, fromMessage(ByteArray(0)))
        assertEquals(ReadOutcome.IncompleteRead, outcomes.classify(TagRead.Incomplete, spaces))
        assertEquals(ReadOutcome.IncompleteRead, outcomes.classify(tags.classify(null, FreshRead.Failed), spaces))
    }

    @Test
    fun aDeletedSpaceTagReadsAsUnregistered() {
        assertEquals(ReadOutcome.Unregistered, outcomes.classify(TagRead.Fuga(stored), emptyList()))
    }

    // Feature: fuga-mvp, F3 read classification
    // **Validates: Requirements 9.5, 9.18, 9.23**
    @Test
    fun aStoredHashIsAlwaysRecognizedAndAnUnknownValidTokenAlwaysUnregistered() = propRandom { r ->
        val list = List(r.nextInt(0, 6)) { i -> Space(i + 1L, "S$i", null, codec.hash(ByteArray(16).also { b -> r.nextBytes(b) })) }
        // A stored hash: build the tag from a value whose hash is stored.
        val value = ByteArray(16).also { r.nextBytes(it) }
        val withValue = list + Space(100, "Tag", null, codec.hash(value))
        assertEquals(ReadOutcome.Recognized(100), outcomes.classify(TagRead.Fuga(value), withValue.shuffled(r)))
        val viaRecord = tags.classify(codec.buildRecord(value), FreshRead.Message(codec.buildRecord(value)))
        assertEquals(ReadOutcome.Recognized(100), outcomes.classify(viaRecord, withValue))
        // An unknown valid token (its hash is not in the list, with overwhelming probability, checked anyway).
        val unknown = ByteArray(16).also { r.nextBytes(it) }
        if (withValue.none { it.tokenHash.contentEquals(codec.hash(unknown)) }) {
            assertEquals(ReadOutcome.Unregistered, outcomes.classify(TagRead.Fuga(unknown), withValue))
            val viaUnknown = tags.classify(codec.buildRecord(unknown), FreshRead.Message(codec.buildRecord(unknown)))
            assertTrue(outcomes.classify(viaUnknown, withValue) == ReadOutcome.Unregistered)
        }
    }
}
