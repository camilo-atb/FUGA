package app.fuga.domain.nfc

import app.fuga.domain.model.Clock
import app.fuga.domain.support.propRandom
import org.junit.jupiter.api.Assertions.assertArrayEquals
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import java.time.Duration
import java.time.ZoneId

class TagReadClassifierTest {
    private val codec = NfcTokenCodec()
    private val classifier = TagReadClassifier(codec)

    private val a = ByteArray(16) { 1 }
    private val b = ByteArray(16) { 2 }
    private val fugaA = codec.buildRecord(a)
    private val fugaB = codec.buildRecord(b)
    private val foreign = byteArrayOf(0xD1.toByte(), 0x01, 0x03, 0x54, 0x02, 0x65, 0x6E) // a text record
    private val emptyRecord = byteArrayOf(0x10, 0x00, 0x00)

    private fun msg(bytes: ByteArray?) = FreshRead.Message(bytes)

    private fun assertFuga(expected: ByteArray, read: TagRead) {
        assertTrue(read is TagRead.Fuga, read.toString())
        assertArrayEquals(expected, (read as TagRead.Fuga).value)
    }

    @Test
    fun bothSourcesEmptyOrNullAreBlank() {
        assertEquals(TagRead.Blank, classifier.classify(null, msg(null)))
        assertEquals(TagRead.Blank, classifier.classify(ByteArray(0), msg(ByteArray(0))))
        assertEquals(TagRead.Blank, classifier.classify(emptyRecord, msg(null)))
        assertEquals(TagRead.Blank, classifier.classify(null, msg(emptyRecord)))
    }

    @Test
    fun anEmptyFreshReadWithAnyNonEmptyCachedMessageIsIncomplete() {
        assertEquals(TagRead.Incomplete, classifier.classify(foreign, msg(null)))
        assertEquals(TagRead.Incomplete, classifier.classify(foreign, msg(emptyRecord)))
        assertEquals(TagRead.Incomplete, classifier.classify(byteArrayOf(1, 2, 3), msg(ByteArray(0))))
    }

    @Test
    fun aCachedFugaRecordWithAnEmptyOrFailedFreshReadIsTheFugaValue() {
        assertFuga(a, classifier.classify(fugaA, msg(null)))
        assertFuga(a, classifier.classify(fugaA, msg(emptyRecord)))
        assertFuga(a, classifier.classify(fugaA, FreshRead.Failed))
        assertFuga(a, classifier.classify(fugaA, FreshRead.Malformed))
        assertFuga(a, classifier.classify(fugaA, msg(foreign)))
    }

    @Test
    fun aFailedFreshReadWithoutAFugaCachedRecordIsIncomplete() {
        assertEquals(TagRead.Incomplete, classifier.classify(null, FreshRead.Failed))
        assertEquals(TagRead.Incomplete, classifier.classify(foreign, FreshRead.Failed))
    }

    @Test
    fun aFreshFugaRecordIsUsedWhateverTheCachedMessageHolds() {
        assertFuga(a, classifier.classify(null, msg(fugaA)))
        assertFuga(a, classifier.classify(foreign, msg(fugaA)))
        assertFuga(a, classifier.classify(fugaA, msg(fugaA)))
    }

    @Test
    fun twoDifferentFugaRecordsAreIncomplete() {
        assertEquals(TagRead.Incomplete, classifier.classify(fugaA, msg(fugaB)))
        assertEquals(TagRead.Incomplete, classifier.classify(fugaB, msg(fugaA)))
    }

    @Test
    fun foreignContentIsForeignAndWritable() {
        assertEquals(TagRead.Foreign, classifier.classify(foreign, msg(foreign)))
        assertEquals(TagRead.Foreign, classifier.classify(null, msg(foreign)))
        assertEquals(TagRead.Foreign, classifier.classify(null, FreshRead.Malformed))
        assertEquals(TagRead.Foreign, classifier.classify(foreign, FreshRead.Malformed))
        // wrong-length FUGA type is not a FUGA record
        val wrong = fugaA.copyOf(fugaA.size - 1)
        assertEquals(TagRead.Foreign, classifier.classify(wrong, msg(wrong)))
    }

    @Test
    fun theClassifierDoesNotReadTheMessageOfAnEmptyFreshAsFuga() {
        assertEquals(TagRead.Blank, classifier.classify(emptyRecord, msg(emptyRecord)))
    }

    private class TestClock : Clock {
        override fun nowWallMs(): Long = 0
        override fun elapsedRealtimeMs(): Long = 1_000
        override fun zone(): ZoneId = ZoneId.of("UTC")
    }

    /**
     * Property: whenever any source holds a valid FUGA record whose hash is registered, and the other source does not
     * hold a different FUGA record, the outcome is AlreadyRegistered and no write step is produced.
     */
    @Test
    fun property_aRegisteredFugaRecordInAnySourceIsAlreadyRegisteredAndNothingIsWritten() {
        propRandom { r ->
            val value = ByteArray(16).also { r.nextBytes(it) }
            val record = codec.buildRecord(value)
            val registeredHash = codec.hash(value)
            val others: List<() -> ByteArray?> = listOf(
                { null },
                { ByteArray(0) },
                { byteArrayOf(0x10, 0x00, 0x00) },
                { foreign },
                { record.copyOf() },
            )
            val inCached = r.nextBoolean()
            val other = others.random(r)()
            val (cached, fresh) = when {
                inCached -> record.copyOf() to when (r.nextInt(3)) {
                    0 -> FreshRead.Failed
                    1 -> FreshRead.Malformed
                    else -> FreshRead.Message(other)
                }
                else -> other to FreshRead.Message(record.copyOf())
            }
            val read = classifier.classify(cached, fresh)
            assertTrue(read is TagRead.Fuga)
            val registered = codec.hash((read as TagRead.Fuga).value).contentEquals(registeredHash)
            assertTrue(registered)

            val reg = SpaceRegistration(TestClock(), Duration.ofSeconds(30), codec)
            val context = RegistrationContext(0, null, null)
            assertEquals(BeginResult.Started, reg.begin("Desk", null, context))
            assertTrue(reg.onTagDiscovered())
            val step = reg.onExistingTag(if (registered) TagContent.ALREADY_REGISTERED else TagContent.WRITABLE)
            assertEquals(RegistrationStep.Stop, step)
            assertEquals(RegistrationState.Failed(RegistrationFailure.AlreadyRegistered), reg.state)
            assertEquals(RegistrationStep.Stop, reg.onWriteResult(WriteOutcome.VERIFIED))
        }
    }

    /** Property: a non-empty cached message is never classified Blank, whatever the fresh read gave. */
    @Test
    fun property_aNonEmptyCachedMessageIsNeverBlank() {
        propRandom { r ->
            val cached = ByteArray(r.nextInt(1, 40)).also { r.nextBytes(it) }
            if (cached.contentEquals(emptyRecord)) return@propRandom
            val fresh = when (r.nextInt(4)) {
                0 -> FreshRead.Failed
                1 -> FreshRead.Malformed
                2 -> msg(null)
                else -> msg(ByteArray(0))
            }
            assertTrue(classifier.classify(cached, fresh) != TagRead.Blank)
        }
    }
}
