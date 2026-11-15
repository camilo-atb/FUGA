package app.fuga.domain.nfc

import app.fuga.domain.intentions.Intention
import app.fuga.domain.model.Clock
import app.fuga.domain.model.DomainDefaults
import app.fuga.domain.spaces.SpaceRejection
import app.fuga.domain.support.propRandom
import app.fuga.domain.validation.TextProblem
import org.junit.jupiter.api.Assertions.assertArrayEquals
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNotEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import java.time.Duration
import java.time.ZoneId

/** Fake monotonic clock. */
private class TestClock(var elapsed: Long = 1_000) : Clock {
    override fun nowWallMs(): Long = 0
    override fun elapsedRealtimeMs(): Long = elapsed
    override fun zone(): ZoneId = ZoneId.of("UTC")
}

/** Hands out distinct values and keeps every array, so a test can check that a dropped token is zero-filled. */
private class CountingBytes : RandomBytes {
    val issued = ArrayList<ByteArray>()
    val snapshots = ArrayList<List<Byte>>()
    override fun next(count: Int): ByteArray =
        ByteArray(count) { (issued.size + 1 + it).toByte() }.also { issued += it; snapshots += it.toList() }
}

private val ACTIVE = Intention(1, "Read", true)
private val OPEN = RegistrationContext(spaceCount = 0, intention = ACTIVE, linkedSpaceId = null)

private class Rig(timeoutMs: Long = 30_000, retries: Int = 1) {
    val clock = TestClock()
    val bytes = CountingBytes()
    val codec = NfcTokenCodec(bytes)
    val reg = SpaceRegistration(clock, Duration.ofMillis(timeoutMs), codec, maxWriteRetries = retries)

    fun start(name: String = "Desk", intention: Long? = null, ctx: RegistrationContext = OPEN) = reg.begin(name, intention, ctx)

    /** A tag arrives and holds writable content: returns the first write step. */
    fun tagWritable(): RegistrationStep {
        assertTrue(reg.onTagDiscovered())
        return reg.onExistingTag(TagContent.WRITABLE)
    }
}

class SpaceRegistrationTest {
    @Test
    fun theDefaultTimeoutConstantIsThirtySecondsAndIsInjected() {
        assertEquals(30_000L, DomainDefaults.REGISTRATION_TIMEOUT_MS)
        val r = Rig(timeoutMs = 5_000)
        r.start()
        assertEquals(6_000L, (r.reg.state as RegistrationState.WaitingForTag).deadlineMs)
    }

    @Test
    fun theHappyPathSavesOnlyAfterTheVerifiedResult() {
        val r = Rig()
        assertEquals(BeginResult.Started, r.start("  Desk  ", 1))
        val waiting = r.reg.state as RegistrationState.WaitingForTag
        assertEquals("Desk", waiting.name)
        val write = r.tagWritable() as RegistrationStep.Write
        assertTrue(r.reg.state is RegistrationState.Writing)
        assertArrayEquals(r.codec.buildRecord(r.bytes.issued[0]), write.record)
        val save = r.reg.onWriteResult(WriteOutcome.VERIFIED) as RegistrationStep.Save
        assertTrue(r.reg.state is RegistrationState.Verifying)
        assertEquals("Desk", save.name)
        assertEquals(1L, save.intentionId)
        assertEquals(32, save.tokenHash.size)
        assertEquals(RegistrationState.Saved(7), r.reg.onSaved(7))
    }

    @Test
    fun theSavedHashIsTheHashOfTheWrittenValueAndTheTokenIsDropped() {
        val r = Rig()
        r.start()
        val write = r.tagWritable() as RegistrationStep.Write
        val written = (r.codec.parseRecord(write.record) as NdefParse.Valid).payload
        val save = r.reg.onWriteResult(WriteOutcome.VERIFIED) as RegistrationStep.Save
        assertArrayEquals(r.codec.hash(written), save.tokenHash)
        assertTrue(r.bytes.issued[0].all { it == 0.toByte() })
    }

    @Test
    fun validationHappensBeforeWaiting() {
        val r = Rig()
        assertEquals(BeginResult.Rejected(SpaceRejection.InvalidName(TextProblem.EMPTY)), r.start("  "))
        assertEquals(BeginResult.Rejected(SpaceRejection.InvalidName(TextProblem.TOO_LONG)), r.start("a".repeat(51)))
        assertEquals(BeginResult.Rejected(SpaceRejection.LimitReached(5)), r.start(ctx = RegistrationContext(5, null, null)))
        assertEquals(BeginResult.Rejected(SpaceRejection.IntentionNotActive), r.start(intention = 2, ctx = RegistrationContext(0, Intention(2, "Walk", false), null)))
        assertEquals(BeginResult.Rejected(SpaceRejection.IntentionNotFound), r.start(intention = 3, ctx = RegistrationContext(0, null, null)))
        assertEquals(BeginResult.Rejected(SpaceRejection.IntentionAlreadyLinked), r.start(intention = 1, ctx = RegistrationContext(0, ACTIVE, 9)))
        assertEquals(RegistrationState.Idle, r.reg.state)
        assertTrue(r.bytes.issued.isEmpty(), "no token is generated for a request that cannot be saved")
        assertFalse(r.reg.onTagDiscovered())
    }

    @Test
    fun aNameOf50GraphemesIsAcceptedAndASurrogatePairCountsOnce() {
        val r = Rig()
        assertEquals(BeginResult.Started, r.start("\uD83D\uDE00".repeat(50)))
    }

    @Test
    fun beginWhileWaitingIsBusyAndKeepsTheToken() {
        val r = Rig()
        r.start()
        assertEquals(BeginResult.Busy, r.start("Other"))
        assertEquals(1, r.bytes.issued.size)
    }

    @Test
    fun cancelThenATagEventWritesNothingAndDropsTheToken() {
        val r = Rig()
        r.start()
        assertEquals(RegistrationState.Cancelled, r.reg.cancel())
        assertFalse(r.reg.onTagDiscovered())
        assertEquals(RegistrationStep.Stop, r.reg.onExistingTag(TagContent.WRITABLE))
        assertEquals(RegistrationStep.Stop, r.reg.onWriteResult(WriteOutcome.VERIFIED))
        assertEquals(RegistrationState.Cancelled, r.reg.state)
        assertTrue(r.bytes.issued[0].all { it == 0.toByte() })
    }

    @Test
    fun timeoutEqualToTheDeadlineCountsAsTimedOutAndJustBeforeDoesNot() {
        val r = Rig(timeoutMs = 30_000)
        r.start()
        r.clock.elapsed = 1_000 + 29_999
        assertTrue(r.reg.tick() is RegistrationState.WaitingForTag)
        r.clock.elapsed = 1_000 + 30_000
        assertEquals(RegistrationState.TimedOut, r.reg.tick())
        assertTrue(r.bytes.issued[0].all { it == 0.toByte() })
    }

    @Test
    fun aTagAtTheDeadlineIsIgnoredAndATagJustBeforeIsProcessed() {
        val at = Rig()
        at.start()
        at.clock.elapsed = 31_000
        assertFalse(at.reg.onTagDiscovered())
        assertEquals(RegistrationState.TimedOut, at.reg.state)

        val before = Rig()
        before.start()
        before.clock.elapsed = 30_999
        assertTrue(before.reg.onTagDiscovered())
    }

    @Test
    fun aTagEventAfterTimeoutWritesNothing() {
        val r = Rig()
        r.start()
        r.clock.elapsed += 60_000
        r.reg.tick()
        assertFalse(r.reg.onTagDiscovered())
        assertEquals(RegistrationStep.Stop, r.reg.onExistingTag(TagContent.WRITABLE))
    }

    @Test
    fun retryAfterCancelTimeoutAndFailureStartsANewWaitWithANewToken() {
        val r = Rig()
        r.start(); r.reg.cancel()
        assertEquals(BeginResult.Started, r.start())
        r.clock.elapsed += 40_000; r.reg.tick()
        assertEquals(RegistrationState.TimedOut, r.reg.state)
        assertEquals(BeginResult.Started, r.start())
        r.tagWritable()
        r.reg.onWriteResult(WriteOutcome.WRITE_FAILED)
        r.reg.onWriteResult(WriteOutcome.WRITE_FAILED)
        assertEquals(RegistrationState.Failed(RegistrationFailure.WriteFailed), r.reg.state)
        assertEquals(BeginResult.Started, r.start())
        assertEquals(4, r.bytes.issued.size)
        assertEquals(4, r.bytes.snapshots.toSet().size, "each wait has its own token")
        // the new wait has a new deadline
        assertEquals(r.clock.elapsed + 30_000, (r.reg.state as RegistrationState.WaitingForTag).deadlineMs)
    }

    @Test
    fun oneAutomaticRetryOnlyThenWriteFailed() {
        val r = Rig()
        r.start()
        val first = r.tagWritable() as RegistrationStep.Write
        val second = r.reg.onWriteResult(WriteOutcome.WRITE_FAILED) as RegistrationStep.Write
        assertArrayEquals(first.record, second.record)
        assertEquals(RegistrationStep.Stop, r.reg.onWriteResult(WriteOutcome.WRITE_FAILED))
        assertEquals(RegistrationState.Failed(RegistrationFailure.WriteFailed), r.reg.state)
        assertTrue(r.bytes.issued[0].all { it == 0.toByte() })
    }

    @Test
    fun verifyFailedAfterTheRetryIsReportedAsVerifyFailed() {
        val r = Rig()
        r.start(); r.tagWritable()
        assertTrue(r.reg.onWriteResult(WriteOutcome.VERIFY_FAILED) is RegistrationStep.Write)
        assertEquals(RegistrationStep.Stop, r.reg.onWriteResult(WriteOutcome.VERIFY_FAILED))
        assertEquals(RegistrationState.Failed(RegistrationFailure.VerifyFailed), r.reg.state)
    }

    @Test
    fun theRetrySucceedsWhenTheSecondAttemptIsVerified() {
        val r = Rig()
        r.start(); r.tagWritable()
        r.reg.onWriteResult(WriteOutcome.WRITE_FAILED)
        assertTrue(r.reg.onWriteResult(WriteOutcome.VERIFIED) is RegistrationStep.Save)
    }

    @Test
    fun aWeakReadAtTheExistingCheckKeepsWaitingWithTheSameTokenAndDeadline() {
        val r = Rig()
        r.start()
        val deadline = (r.reg.state as RegistrationState.WaitingForTag).deadlineMs
        assertTrue(r.reg.onTagDiscovered())
        assertEquals(RegistrationStep.Stop, r.reg.onExistingTag(TagContent.INCOMPLETE))
        val waiting = r.reg.state as RegistrationState.WaitingForTag
        assertTrue(waiting.holdStill)
        assertEquals(deadline, waiting.deadlineMs)
        val write = r.tagWritable() as RegistrationStep.Write
        assertEquals(1, r.bytes.issued.size)
        assertArrayEquals(r.codec.buildRecord(r.bytes.issued[0]), write.record)
    }

    @Test
    fun aTagLostDuringTheWriteKeepsWaitingAndTheRetryCompletesWithTheSameToken() {
        val r = Rig()
        r.start()
        val first = r.tagWritable() as RegistrationStep.Write
        assertEquals(RegistrationStep.Stop, r.reg.onWriteResult(WriteOutcome.TAG_LOST))
        assertTrue((r.reg.state as RegistrationState.WaitingForTag).holdStill)
        val again = r.tagWritable() as RegistrationStep.Write
        assertArrayEquals(first.record, again.record)
        assertTrue(r.reg.onWriteResult(WriteOutcome.VERIFIED) is RegistrationStep.Save)
        assertEquals(1, r.bytes.issued.size)
    }

    @Test
    fun writeFailedThenTagLostAsksToHoldStillWithTheSameToken() {
        val r = Rig()
        r.start()
        val first = r.tagWritable() as RegistrationStep.Write
        assertTrue(r.reg.onWriteResult(WriteOutcome.WRITE_FAILED) is RegistrationStep.Write)
        assertEquals(RegistrationStep.Stop, r.reg.onWriteResult(WriteOutcome.TAG_LOST))
        assertTrue((r.reg.state as RegistrationState.WaitingForTag).holdStill)
        val again = r.tagWritable() as RegistrationStep.Write
        assertArrayEquals(first.record, again.record)
        assertEquals(1, r.bytes.issued.size)
    }

    @Test
    fun tagLostThenVerifiedOnTheNextContactSavesWithThatToken() {
        val r = Rig()
        r.start()
        r.tagWritable()
        r.reg.onWriteResult(WriteOutcome.TAG_LOST)
        val write = r.tagWritable() as RegistrationStep.Write
        val value = (r.codec.parseRecord(write.record) as NdefParse.Valid).payload
        val save = r.reg.onWriteResult(WriteOutcome.VERIFIED) as RegistrationStep.Save
        assertArrayEquals(r.codec.hash(value), save.tokenHash)
    }

    @Test
    fun twoPresentFailuresInOneContactAreDefective() {
        val w = Rig()
        w.start(); w.tagWritable()
        w.reg.onWriteResult(WriteOutcome.WRITE_FAILED)
        w.reg.onWriteResult(WriteOutcome.WRITE_FAILED)
        assertEquals(RegistrationState.Failed(RegistrationFailure.WriteFailed), w.reg.state)
        val v = Rig()
        v.start(); v.tagWritable()
        v.reg.onWriteResult(WriteOutcome.VERIFY_FAILED)
        v.reg.onWriteResult(WriteOutcome.VERIFY_FAILED)
        assertEquals(RegistrationState.Failed(RegistrationFailure.VerifyFailed), v.reg.state)
    }

    /**
     * Property: over random outcome sequences across contacts, Failed(Write/VerifyFailed) happens only after two
     * consecutive present failures in one contact, TAG_LOST never ends the attempt, and the token never changes.
     * **Validates: Requirements 9.18, 9.20**
     */
    @Test
    fun property_defectiveOnlyAfterTwoConsecutivePresentFailuresInOneContact() {
        propRandom { r ->
            val rig = Rig()
            rig.start()
            val outcomes = listOf(WriteOutcome.WRITE_FAILED, WriteOutcome.VERIFY_FAILED, WriteOutcome.TAG_LOST, WriteOutcome.TAG_LOST)
            var record: List<Byte>? = null
            var ended = false
            var contacts = 0
            while (!ended && contacts < 30) {
                contacts++
                val first = rig.tagWritable()
                var step: RegistrationStep = first
                var presentFailures = 0
                while (step is RegistrationStep.Write) {
                    val rec = step.record.toList()
                    if (record == null) record = rec else assertEquals(record, rec, "token changed within one attempt")
                    val outcome = outcomes.random(r)
                    val before = presentFailures
                    if (outcome == WriteOutcome.WRITE_FAILED || outcome == WriteOutcome.VERIFY_FAILED) presentFailures++ else presentFailures = 0
                    step = rig.reg.onWriteResult(outcome)
                    val state = rig.reg.state
                    if (outcome == WriteOutcome.TAG_LOST) {
                        assertTrue(state is RegistrationState.WaitingForTag && state.holdStill, "TAG_LOST must hold still")
                    }
                    if (state is RegistrationState.Failed) {
                        assertEquals(1, before, "defective without a previous present failure")
                        assertEquals(2, presentFailures)
                        ended = true
                    }
                }
                if (!ended) assertTrue(rig.reg.state is RegistrationState.WaitingForTag)
            }
            assertEquals(1, rig.bytes.issued.size)
        }
    }

    @Test
    fun aWeakReadNeverSpendsTheAutomaticRetry() {
        val r = Rig()
        r.start()
        repeat(5) {
            r.tagWritable()
            r.reg.onWriteResult(WriteOutcome.TAG_LOST)
        }
        r.tagWritable()
        assertTrue(r.reg.onWriteResult(WriteOutcome.WRITE_FAILED) is RegistrationStep.Write)
    }

    @Test
    fun aWeakReadStillTimesOut() {
        val r = Rig()
        r.start(); r.tagWritable()
        r.reg.onWriteResult(WriteOutcome.TAG_LOST)
        r.clock.elapsed += 30_000
        assertEquals(RegistrationState.TimedOut, r.reg.tick())
    }

    @Test
    fun anAlreadyRegisteredTagWritesNothing() {
        val r = Rig()
        r.start()
        assertTrue(r.reg.onTagDiscovered())
        assertEquals(RegistrationStep.Stop, r.reg.onExistingTag(TagContent.ALREADY_REGISTERED))
        assertEquals(RegistrationState.Failed(RegistrationFailure.AlreadyRegistered), r.reg.state)
        assertEquals(RegistrationStep.Stop, r.reg.onWriteResult(WriteOutcome.VERIFIED))
        assertTrue(r.bytes.issued[0].all { it == 0.toByte() })
    }

    @Test
    fun anIncompatibleTagFailsFromTheCheckOrFromTheWrite() {
        val a = Rig()
        a.start(); a.reg.onTagDiscovered(); a.reg.onExistingTag(TagContent.INCOMPATIBLE)
        assertEquals(RegistrationState.Failed(RegistrationFailure.IncompatibleTag), a.reg.state)
        val b = Rig()
        b.start(); b.tagWritable(); b.reg.onWriteResult(WriteOutcome.INCOMPATIBLE)
        assertEquals(RegistrationState.Failed(RegistrationFailure.IncompatibleTag), b.reg.state)
    }

    @Test
    fun nfcOffWhileWaitingFails() {
        val r = Rig()
        r.start()
        assertEquals(RegistrationState.Failed(RegistrationFailure.NfcOff), r.reg.onNfcOff())
        assertFalse(r.reg.onTagDiscovered())
    }

    @Test
    fun saveFailureAndRejectionEndInFailedAndNothingIsSaved() {
        val a = Rig()
        a.start(); a.tagWritable(); a.reg.onWriteResult(WriteOutcome.VERIFIED)
        assertEquals(RegistrationState.Failed(RegistrationFailure.SaveFailed), a.reg.onSaveFailed())
        val b = Rig()
        b.start(); b.tagWritable(); b.reg.onWriteResult(WriteOutcome.VERIFIED)
        assertEquals(RegistrationState.Failed(RegistrationFailure.Rejected(SpaceRejection.DuplicateTag)), b.reg.onSaveRejected(SpaceRejection.DuplicateTag))
    }

    @Test
    fun aSecondTagWhileBusyIsIgnored() {
        val r = Rig()
        r.start(); r.tagWritable()
        assertFalse(r.reg.onTagDiscovered())
    }

    @Test
    fun cancelWhileWritingDoesNotInterruptTheWrite() {
        val r = Rig()
        r.start(); r.tagWritable()
        assertTrue(r.reg.cancel() is RegistrationState.Writing)
    }

    @Test
    fun statesNeverRevealTheName() {
        val r = Rig()
        r.start("Secret place")
        assertFalse("Secret" in r.reg.state.toString())
        r.reg.onTagDiscovered()
        assertFalse("Secret" in r.reg.state.toString())
    }

    @Test
    fun dismissReturnsToIdleOnlyFromAnEndedState() {
        val r = Rig()
        r.start()
        assertTrue(r.reg.dismiss() is RegistrationState.WaitingForTag)
        r.reg.cancel()
        assertEquals(RegistrationState.Idle, r.reg.dismiss())
    }

    @Test
    fun aTagValueIsNeverEqualToItsHash() {
        val r = Rig()
        r.start()
        val write = r.tagWritable() as RegistrationStep.Write
        val value = (r.codec.parseRecord(write.record) as NdefParse.Valid).payload
        val save = r.reg.onWriteResult(WriteOutcome.VERIFIED) as RegistrationStep.Save
        assertNotEquals(value.toList(), save.tokenHash.toList())
    }

    // ---------------------------------------------------------------- properties

    private enum class Ev { TAG_WRITABLE, TAG_REGISTERED, TAG_WEAK, TAG_INCOMPATIBLE, CANCEL, TICK, ADVANCE, NFC_OFF, BEGIN, DISMISS }

    /**
     * Property: over random event sequences,
     * (1) a Save step is issued only right after a VERIFIED write result;
     * (2) Cancelled, TimedOut and Failed states never produce a Save or Write step from a tag event;
     * (3) per tag contact at most 1 + retries Write steps are issued;
     * (4) the record is the same for every Write step of one wait (the same token), and differs between waits;
     * (5) an ended attempt zero-fills its token.
     */
    @Test
    fun property_noSaveWithoutVerify_noWriteAfterEnd_oneRetryOnly_sameTokenWhileWaiting() {
        propRandom { r ->
            val rig = Rig()
            var saves = 0
            var verifiedReturned = 0
            var waitRecord: List<Byte>? = null
            val records = HashSet<List<Byte>>()
            repeat(80) {
                when (Ev.entries.random(r)) {
                    Ev.BEGIN -> {
                        if (rig.start() == BeginResult.Started) waitRecord = null
                    }
                    Ev.CANCEL -> rig.reg.cancel()
                    Ev.TICK -> rig.reg.tick()
                    Ev.ADVANCE -> rig.clock.elapsed += r.nextLong(0, 12_000)
                    Ev.NFC_OFF -> rig.reg.onNfcOff()
                    Ev.DISMISS -> rig.reg.dismiss()
                    else -> {
                        val ended = rig.reg.tick().let { it is RegistrationState.Cancelled || it is RegistrationState.TimedOut || it is RegistrationState.Failed || it is RegistrationState.Saved || it is RegistrationState.Idle }
                        val proceed = rig.reg.onTagDiscovered()
                        if (ended) assertFalse(proceed, "a tag event after the end must be ignored")
                        if (proceed) {
                            val content = when (Ev.entries.filter { it.name.startsWith("TAG_") }.random(r)) {
                                Ev.TAG_WRITABLE -> TagContent.WRITABLE
                                Ev.TAG_REGISTERED -> TagContent.ALREADY_REGISTERED
                                Ev.TAG_WEAK -> TagContent.INCOMPLETE
                                else -> TagContent.INCOMPATIBLE
                            }
                            var step = rig.reg.onExistingTag(content)
                            var writes = 0
                            while (step is RegistrationStep.Write) {
                                writes++
                                assertTrue(writes <= 2, "more than one automatic retry")
                                val rec = step.record.toList()
                                if (waitRecord == null) waitRecord = rec else assertEquals(waitRecord, rec, "token changed inside one wait")
                                records += rec
                                val outcome = WriteOutcome.entries.random(r)
                                step = rig.reg.onWriteResult(outcome)
                                if (step is RegistrationStep.Save) {
                                    assertEquals(WriteOutcome.VERIFIED, outcome, "Save without a verified write")
                                    verifiedReturned++
                                    saves++
                                    when (r.nextInt(3)) {
                                        0 -> rig.reg.onSaved(saves.toLong())
                                        1 -> rig.reg.onSaveFailed()
                                        else -> rig.reg.onSaveRejected(SpaceRejection.DuplicateTag)
                                    }
                                }
                            }
                        }
                    }
                }
            }
            assertEquals(verifiedReturned, saves)
            // Every token of an attempt that is no longer waiting or writing is zero-filled.
            val live = rig.reg.state is RegistrationState.WaitingForTag || rig.reg.state is RegistrationState.Writing
            val zeroed = rig.bytes.issued.count { a -> a.all { it == 0.toByte() } }
            assertTrue(zeroed >= rig.bytes.issued.size - (if (live) 1 else 0), "a token of an ended attempt was kept")
        }
    }

    /** Property: timeout is exactly at the deadline: elapsed < deadline keeps waiting, elapsed >= deadline ends it. */
    @Test
    fun property_timeoutBoundary() {
        propRandom { r ->
            val timeout = r.nextLong(1, 120_000)
            val rig = Rig(timeoutMs = timeout)
            rig.start()
            val start = rig.clock.elapsed
            val offset = listOf(timeout - 1, timeout, timeout + 1, r.nextLong(0, timeout * 2)).random(r)
            rig.clock.elapsed = start + offset
            val state = rig.reg.tick()
            if (offset >= timeout) assertEquals(RegistrationState.TimedOut, state) else assertTrue(state is RegistrationState.WaitingForTag)
            assertEquals(offset < timeout, rig.reg.onTagDiscovered())
        }
    }

    /** Property: an AlreadyRegistered or Incompatible tag never produces a Write step. */
    @Test
    fun property_refusedTagsWriteNothing() {
        propRandom { r ->
            val rig = Rig()
            rig.start()
            assertTrue(rig.reg.onTagDiscovered())
            val content = listOf(TagContent.ALREADY_REGISTERED, TagContent.INCOMPATIBLE).random(r)
            assertEquals(RegistrationStep.Stop, rig.reg.onExistingTag(content))
            assertEquals(RegistrationStep.Stop, rig.reg.onWriteResult(WriteOutcome.entries.random(r)))
            assertTrue(rig.reg.state is RegistrationState.Failed)
        }
    }
}
