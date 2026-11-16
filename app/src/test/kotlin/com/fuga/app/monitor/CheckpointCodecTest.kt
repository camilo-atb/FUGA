package com.fuga.app.monitor

import app.fuga.domain.model.UsageSignal
import app.fuga.domain.session.EventKey
import app.fuga.domain.session.OpenSession
import app.fuga.domain.session.TrackerState
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertThrows
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import kotlin.random.Random

class CheckpointCodecTest {
    @Test
    fun trackerStateRoundTripsForRandomStates() {
        val rnd = Random(4)
        repeat(200) {
            val sessions = (0 until rnd.nextInt(0, 5)).associate { i ->
                val id = "app.id$i.${rnd.nextInt(100)}"
                val start = rnd.nextLong(0, 1_000_000_000_000)
                id to OpenSession(id, start, start + rnd.nextLong(0, 100_000), rnd.nextBoolean())
            }
            val state = TrackerState(sessions, if (rnd.nextBoolean()) rnd.nextLong(0, 1_000_000_000_000) else null)
            assertEquals(state, CheckpointCodec.decodeTracker(CheckpointCodec.encodeTracker(state)))
        }
    }

    @Test
    fun keysRoundTripAndAreDigestsOnly() {
        val keys = setOf(UsageSignal.foreground(5, "pkg.secret", "Cls"), UsageSignal.screenOff()).map { EventKey.of(it) }.toSet()
        val text = CheckpointCodec.encodeKeys(keys)
        assertEquals(keys, CheckpointCodec.decodeKeys(text))
        assertTrue(!text.contains("pkg") && !text.contains("Cls"))
        assertEquals(emptySet<EventKey>(), CheckpointCodec.decodeKeys(""))
        assertEquals("", CheckpointCodec.encodeKeys(emptySet()))
    }

    @Test
    fun badTextIsRejectedAndAnAppIdWithControlCharactersCannotBeWritten() {
        assertThrows(IllegalArgumentException::class.java) { CheckpointCodec.decodeTracker("garbage") }
        assertThrows(IllegalArgumentException::class.java) { CheckpointCodec.decodeTracker("L\t1\nS\tonly\ttwo") }
        val bad = TrackerState(mapOf("a\tb" to OpenSession("a\tb", 1, 1, false)), null)
        assertThrows(IllegalArgumentException::class.java) { CheckpointCodec.encodeTracker(bad) }
    }

    private fun UsageSignal.Companion.screenOff() = screenNonInteractive(9)
}
