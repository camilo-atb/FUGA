package app.fuga.domain.nfc

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

class PresenceClassifierTest {
    private fun c(connect: Boolean, io: Boolean, phase: IoPhase, re: Boolean) = PresenceClassifier.classify(connect, io, phase, re)

    @Test
    fun connectFailureIsAlwaysTagLost() {
        for (phase in IoPhase.entries) for (io in listOf(false, true)) for (re in listOf(false, true)) {
            assertEquals(WriteOutcome.TAG_LOST, c(false, io, phase, re))
        }
    }

    @Test
    fun noIoFailureAfterConnectIsNotAFailure() {
        for (phase in IoPhase.entries) for (re in listOf(false, true)) assertEquals(null, c(true, false, phase, re))
    }

    @Test
    fun ioFailureWithTheTagGoneIsTagLost() {
        for (phase in IoPhase.entries) assertEquals(WriteOutcome.TAG_LOST, c(true, true, phase, false))
    }

    @Test
    fun ioFailureWithTheTagPresentIsDefectiveByPhase() {
        assertEquals(WriteOutcome.WRITE_FAILED, c(true, true, IoPhase.WRITE, true))
        assertEquals(WriteOutcome.VERIFY_FAILED, c(true, true, IoPhase.READBACK, true))
    }
}
