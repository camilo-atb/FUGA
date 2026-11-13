package app.fuga.domain.intentions

import app.fuga.domain.support.propRandom
import app.fuga.domain.support.unicodeText
import app.fuga.domain.validation.TextProblem
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import kotlin.random.Random

class IntentionsTest {
    private val book = IntentionBook()
    private val empty = IntentionState()

    private fun IntentionState.withActive(n: Int): IntentionState {
        var s = this
        repeat(n) { s = book.create(s, "Intention $it").state }
        return s
    }

    @Test
    fun createStoresTheTrimmedTextAsActive() {
        val t = book.create(empty, "  Read a chapter \n")
        assertEquals(IntentionWriteResult.Saved, t.result)
        assertEquals(listOf(Intention(1, "Read a chapter", isActive = true)), t.state.items)
    }

    @Test
    fun emptyOrOnlySpacesIsRejectedAndKeepsTheState() {
        for (raw in listOf("", "   ", "\n\t ")) {
            val t = book.create(empty, raw)
            assertEquals(IntentionWriteResult.Rejected(IntentionRejection.InvalidText(TextProblem.EMPTY)), t.result)
            assertEquals(empty, t.state)
        }
    }

    @Test
    fun eightyIsAcceptedAndEightyOneIsRejected() {
        assertEquals(IntentionWriteResult.Saved, book.create(empty, "a".repeat(80)).result)
        assertEquals(IntentionWriteResult.Saved, book.create(empty, "  " + "a".repeat(80) + "  ").result)
        val t = book.create(empty, "a".repeat(81))
        assertEquals(IntentionWriteResult.Rejected(IntentionRejection.InvalidText(TextProblem.TOO_LONG)), t.result)
        assertEquals(empty, t.state)
    }

    @Test
    fun sixthActiveIsRejectedWithTheLimitReason() {
        val five = empty.withActive(5)
        val t = book.create(five, "One more")
        assertEquals(IntentionWriteResult.Rejected(IntentionRejection.ActiveLimitOnCreate), t.result)
        assertEquals(five, t.state)
    }

    @Test
    fun archivedIntentionsDoNotCountTowardsTheLimit() {
        val five = empty.withActive(5)
        val archived = book.archive(five, 1).state
        assertEquals(4, archived.activeCount)
        assertEquals(listOf(1L), archived.archived.map { it.id })
        assertEquals(IntentionWriteResult.Saved, book.create(archived, "New one").result)
    }

    @Test
    fun reactivateWorksBelowTheLimitAndIsRefusedAtTheLimit() {
        val s = book.archive(empty.withActive(5), 2).state
        val back = book.reactivate(s, 2)
        assertEquals(IntentionWriteResult.Saved, back.result)
        assertTrue(back.state.find(2)!!.isActive)

        val full = book.create(s, "Fifth again").state // 5 active, id 2 archived
        val refused = book.reactivate(full, 2)
        assertEquals(IntentionWriteResult.Rejected(IntentionRejection.ActiveLimitOnReactivate), refused.result)
        assertEquals(full, refused.state)
        assertFalse(refused.state.find(2)!!.isActive)
    }

    @Test
    fun deleteRemovesTheIntentionAndIdsAreNeverReused() {
        val s = empty.withActive(2)
        val deleted = book.delete(s, 2).state
        assertEquals(listOf(1L), deleted.items.map { it.id })
        val again = book.create(deleted, "Another").state
        assertEquals(listOf(1L, 3L), again.items.map { it.id })
    }

    @Test
    fun deleteWorksForArchivedIntentionsToo() {
        val s = book.archive(empty.withActive(1), 1).state
        assertTrue(book.delete(s, 1).state.items.isEmpty())
    }

    @Test
    fun missingIdIsRejectedAsNotFound() {
        val s = empty.withActive(1)
        val nf = IntentionWriteResult.Rejected(IntentionRejection.NotFound)
        assertEquals(nf, book.archive(s, 9).result)
        assertEquals(nf, book.reactivate(s, 9).result)
        assertEquals(nf, book.delete(s, 9).result)
    }

    @Test
    fun toStringNeverContainsTheText() {
        val i = Intention(7, "a private phrase", isActive = true)
        assertFalse(i.toString().contains("private"))
        assertEquals(i.text, i.toRef().text)
    }

    // Feature: fuga-mvp, Property 20: Maximum of active Intentions
    // **Validates: Requirements 5.4, 5.12, 5.13**
    @Test
    fun property20_activeCountNeverExceedsFiveAndRefusalsKeepState() = propRandom { r ->
        var s = IntentionState()
        repeat(r.nextInt(1, 60)) {
            val before = s
            val t = randomOperation(r, s)
            s = t.state
            assertTrue(s.activeCount <= 5, "active count ${s.activeCount}")
            if (t.result is IntentionWriteResult.Rejected) assertEquals(before, s)
            // Every stored text is trimmed and 1..80 visible characters (graphemes, D19-N1).
            s.items.forEach { i ->
                assertEquals(i.text.trim(), i.text)
                assertTrue(app.fuga.domain.text.Graphemes.count(i.text) in 1..80)
            }
            // Ids stay unique and increasing.
            assertEquals(s.items.map { it.id }.sorted(), s.items.map { it.id })
            assertEquals(s.items.size, s.items.map { it.id }.toSet().size)
        }
    }

    private fun randomOperation(r: Random, s: IntentionState): IntentionTransition {
        val id = if (s.items.isEmpty() || r.nextInt(6) == 0) r.nextLong(1, 100) else s.items.random(r).id
        return when (r.nextInt(4)) {
            0 -> book.create(s, r.unicodeText(0, 90))
            1 -> book.archive(s, id)
            2 -> book.reactivate(s, id)
            else -> if (r.nextInt(3) == 0) book.delete(s, id) else book.create(s, r.unicodeText(1, 20))
        }
    }
}
