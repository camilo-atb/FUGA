package app.fuga.domain.nfc

import app.fuga.domain.support.propRandom
import org.junit.jupiter.api.Assertions.assertArrayEquals
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNotEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import java.security.MessageDigest

class NfcTest {
    private val codec = NfcTokenCodec()

    // Feature: fuga-mvp, Property 16: NFC token: hash round trip and uniqueness
    // **Validates: Requirements 9.1, 9.2, 9.4**
    @Test
    fun property16_hashRoundTripAndUniqueness() = propRandom { r ->
        val value = codec.generate()
        assertEquals(16, value.size)
        val stored = MessageDigest.getInstance("SHA-256").digest(value) // reference SHA-256
        assertArrayEquals(stored, codec.hash(value))
        assertFalse(stored.contentEquals(value))
        val parsed = codec.parseRecord(codec.buildRecord(value)) as NdefParse.Valid
        assertTrue(codec.matches(parsed.payload, stored))
        val other = value.copyOf()
        val i = r.nextInt(16)
        other[i] = (other[i].toInt() xor (1 + r.nextInt(255))).toByte() // always a different payload
        assertFalse(codec.matches(other, stored))
        val many = List(50) { codec.hashHex(codec.generate()) }
        assertEquals(many.size, many.toSet().size)
    }

    @Test
    fun recordLayoutIsAShortMimeRecord() {
        val value = ByteArray(16) { it.toByte() }
        val rec = codec.buildRecord(value)
        val type = codec.mimeType.toByteArray(Charsets.US_ASCII)
        assertEquals(0xD2.toByte(), rec[0]) // MB, ME, SR, TNF = media type
        assertEquals(type.size.toByte(), rec[1])
        assertEquals(16.toByte(), rec[2])
        assertArrayEquals(type, rec.copyOfRange(3, 3 + type.size))
        assertArrayEquals(value, rec.copyOfRange(3 + type.size, rec.size))
    }

    @Test
    fun invalidStructuresAreRejected() {
        val rec = codec.buildRecord(ByteArray(16))
        assertEquals(NdefParse.InvalidFormat, codec.parseRecord(ByteArray(0)))
        assertEquals(NdefParse.InvalidFormat, codec.parseRecord(rec.copyOf(rec.size - 1))) // truncated
        assertEquals(NdefParse.InvalidFormat, codec.parseRecord(rec + byteArrayOf(0))) // trailing bytes
        assertEquals(NdefParse.InvalidFormat, codec.parseRecord(rec.copyOf().also { it[0] = 0xD1.toByte() })) // wrong TNF/flags
        assertEquals(NdefParse.InvalidFormat, codec.parseRecord(rec.copyOf().also { it[5] = 'X'.code.toByte() })) // wrong MIME type
        assertEquals(NdefParse.InvalidFormat, NfcTokenCodec(mimeType = "text/plain").parseRecord(rec)) // other type
        assertEquals(NdefParse.InvalidFormat, codec.parseRecord(codec.buildRecord(ByteArray(16)).copyOf().also { it[2] = 15 })) // wrong length
    }

    @Test
    fun deterministicSourceGivesDeterministicRecord() {
        val fixed = NfcTokenCodec(random = RandomBytes { n -> ByteArray(n) { 7 } })
        assertArrayEquals(ByteArray(16) { 7 }, fixed.generate())
        assertNotEquals(codec.hashHex(ByteArray(16)), codec.hashHex(ByteArray(16) { 1 }))
        assertEquals(64, codec.hashHex(ByteArray(16)).length)
    }

    @Test
    fun valueOfWrongLengthCannotBeBuilt() {
        val ex = runCatching { codec.buildRecord(ByteArray(15)) }.exceptionOrNull()
        assertTrue(ex is IllegalArgumentException)
    }

    @Test
    fun arrivalLinksToTheMostRecentQualifyingAcceptedInvitation() {
        val linker = ArrivalLinker(windowMinutes = 60)
        val t = 10_000_000L
        val c = listOf(
            LinkCandidate(1, 5, t - 59 * 60_000L, false),
            LinkCandidate(2, 5, t - 30 * 60_000L, false), // most recent qualifying
            LinkCandidate(3, 6, t - 1_000L, false), // other Intention
            LinkCandidate(4, 5, t - 1_000L, true), // already has an Arrival
            LinkCandidate(5, 5, t + 1_000L, false), // accepted after the Arrival
        )
        assertEquals(2L, linker.link(t, 5, c))
        assertEquals(1L, linker.link(t, 5, c.take(1)))
        assertEquals(null, linker.link(t, null, c)) // Space without Intention
    }

    @Test
    fun arrivalWindowIsInclusiveAndAParameter() {
        val t = 10_000_000L
        val onEdge = listOf(LinkCandidate(1, 5, t - 60 * 60_000L, false))
        val past = listOf(LinkCandidate(1, 5, t - 60 * 60_000L - 1, false))
        assertEquals(1L, ArrivalLinker(60).link(t, 5, onEdge))
        assertEquals(null, ArrivalLinker(60).link(t, 5, past))
        assertEquals(1L, ArrivalLinker(90).link(t, 5, past))
    }
}
