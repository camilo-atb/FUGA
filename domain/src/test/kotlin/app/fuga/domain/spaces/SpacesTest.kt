package app.fuga.domain.spaces

import app.fuga.domain.intentions.Intention
import app.fuga.domain.intentions.IntentionBook
import app.fuga.domain.intentions.IntentionState
import app.fuga.domain.support.propRandom
import app.fuga.domain.validation.TextProblem
import org.junit.jupiter.api.Assertions.assertArrayEquals
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNotEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class SpacesTest {
    private val book = SpaceBook()
    private val empty = SpaceState()
    private val hashA = ByteArray(32) { 1 }
    private val hashB = ByteArray(32) { 2 }
    private val active = Intention(1, "Read", true)
    private val archived = Intention(2, "Walk", false)
    private val lookup: (Long) -> Intention? = { id -> listOf(active, archived).firstOrNull { it.id == id } }

    private fun reg(s: SpaceState, name: String, hash: ByteArray = hashA, intention: Long? = null) =
        book.register(s, name, hash, intention, lookup)

    @Test
    fun aNameOfExactly50VisibleCharactersIsAcceptedAnd51IsRefused() {
        assertEquals(SpaceWriteResult.Saved, reg(empty, "a".repeat(50)).result)
        val refused = reg(empty, "a".repeat(51))
        assertEquals(SpaceWriteResult.Rejected(SpaceRejection.InvalidName(TextProblem.TOO_LONG)), refused.result)
        assertEquals(empty, refused.state)
    }

    @Test
    fun emojiFlagsAndZwjSequencesCountAsOneCharacter() {
        val flag = "\uD83C\uDDEA\uD83C\uDDF8"
        val family = "\uD83D\uDC68\u200D\uD83D\uDC69\u200D\uD83D\uDC67"
        val fifty = (flag + family).repeat(25)
        assertEquals(SpaceWriteResult.Saved, reg(empty, fifty).result)
        assertEquals(SpaceWriteResult.Saved, reg(empty, "  $fifty  ").result)
        assertEquals(SpaceWriteResult.Rejected(SpaceRejection.InvalidName(TextProblem.TOO_LONG)), reg(empty, fifty + flag).result)
        assertEquals(50, SpaceRules().visibleNameLength(fifty))
    }

    @Test
    fun emptyAndWhitespaceOnlyNamesAreRefusedAndTheNameIsStoredTrimmed() {
        for (bad in listOf("", " ", "   \t\n")) {
            assertEquals(SpaceWriteResult.Rejected(SpaceRejection.InvalidName(TextProblem.EMPTY)), reg(empty, bad).result)
        }
        assertEquals("Desk", reg(empty, "  Desk ").state.spaces.single().name)
    }

    @Test
    fun aHashThatIsNotAnSha256DigestIsRefused() {
        assertEquals(SpaceWriteResult.Rejected(SpaceRejection.InvalidTokenHash), reg(empty, "x", ByteArray(16)).result)
    }

    @Test
    fun aDuplicateHashIsRefusedAndTheOtherHashIsAccepted() {
        val s = reg(empty, "One").state
        val dup = reg(s, "Two", hashA.copyOf())
        assertEquals(SpaceWriteResult.Rejected(SpaceRejection.DuplicateTag), dup.result)
        assertEquals(s, dup.state)
        assertEquals(2, reg(s, "Two", hashB).state.spaces.size)
    }

    @Test
    fun intentionMustExistBeActiveAndHaveNoOtherSpace() {
        assertEquals(SpaceWriteResult.Rejected(SpaceRejection.IntentionNotActive), reg(empty, "x", intention = 2).result)
        assertEquals(SpaceWriteResult.Rejected(SpaceRejection.IntentionNotFound), reg(empty, "x", intention = 99).result)
        val s = reg(empty, "One", hashA, 1).state
        assertEquals(SpaceWriteResult.Rejected(SpaceRejection.IntentionAlreadyLinked), reg(s, "Two", hashB, 1).result)
        assertEquals(SpaceWriteResult.Saved, reg(s, "Two", hashB).result)
    }

    @Test
    fun renameKeepsTheHashAndRelinkAndUnlinkWork() {
        var s = reg(empty, "One", hashA, 1).state
        val renamed = book.rename(s, 1, " Desk ")
        assertEquals("Desk", renamed.state.find(1)!!.name)
        assertArrayEquals(hashA, renamed.state.find(1)!!.tokenHash)
        assertEquals(SpaceWriteResult.Rejected(SpaceRejection.InvalidName(TextProblem.EMPTY)), book.rename(s, 1, " ").result)
        assertEquals(SpaceWriteResult.Rejected(SpaceRejection.NotFound), book.rename(s, 9, "x").result)
        s = book.setIntention(s, 1, null, lookup).state
        assertNull(s.find(1)!!.intentionId)
        assertEquals(1L, book.setIntention(s, 1, 1, lookup).state.find(1)!!.intentionId)
        assertEquals(SpaceWriteResult.Rejected(SpaceRejection.IntentionNotActive), book.setIntention(s, 1, 2, lookup).result)
    }

    @Test
    fun relinkingToTheIntentionItAlreadyHasIsAllowed() {
        val s = reg(empty, "One", hashA, 1).state
        assertEquals(SpaceWriteResult.Saved, book.setIntention(s, 1, 1, lookup).result)
    }

    @Test
    fun deleteRemovesTheHashAndIdsAreNotReused() {
        val s = reg(empty, "One").state
        val d = book.delete(s, 1)
        assertNull(d.state.findByHash(hashA))
        assertEquals(SpaceWriteResult.Rejected(SpaceRejection.NotFound), book.delete(d.state, 1).result)
        assertEquals(2L, reg(d.state, "Again").state.spaces.single().id)
    }

    @Test
    fun toStringDoesNotRevealTheNameOrTheHash() {
        val text = Space(1, "Secret place", 3, hashA).toString()
        assertTrue("Secret" !in text && "1, 1" !in text)
        assertNotEquals(Space(1, "a", null, hashA), Space(1, "a", null, hashB))
    }

    /**
     * **Validates: Requirements 5.6, 5.7, 9.3** (Property 24, Space part, and D22: an Intention has at most one Space).
     * Random operations on Intentions and Spaces: after every step no Space is linked to an archived or missing
     * Intention and no Intention has two Spaces; archiving or deleting an Intention clears the link and keeps the Space
     * (name and hash); reactivating restores nothing; a refused write changes nothing.
     */
    @Test
    fun property24SpaceAssociationsNeverPointToInactiveIntentionsAndAreOnePerIntention() = propRandom { r ->
        val intentions = app.fuga.domain.intentions.IntentionBook()
        var i = IntentionState()
        var s = SpaceState()
        val hashes = List(8) { n -> ByteArray(32) { (n + 1).toByte() } }
        val names = listOf("Desk", "Garden", " ", "", "a".repeat(51), "a".repeat(50), "\uD83C\uDDEA\uD83C\uDDF8")
        val lookup: (Long) -> Intention? = { id -> i.find(id) }
        fun pickIntention(): Long = if (i.items.isEmpty() || r.nextInt(10) == 0) 999L else i.items.random(r).id
        fun pickSpace(): Long = if (s.spaces.isEmpty() || r.nextInt(10) == 0) 999L else s.spaces.random(r).id

        repeat(60) {
            when (r.nextInt(9)) {
                0 -> i = intentions.create(i, "Intention ${r.nextInt(100)}").state
                1, 2 -> {
                    val id = pickIntention()
                    val next = if (r.nextBoolean()) intentions.archive(i, id) else intentions.delete(i, id)
                    if (next.state != i) {
                        val before = s
                        s = book.clearAssociationsTo(s, id)
                        assertEquals(before.spaces.map { it.id to it.name }, s.spaces.map { it.id to it.name })
                        assertEquals(before.spaces.map { it.tokenHash.toList() }, s.spaces.map { it.tokenHash.toList() })
                        assertTrue(s.linkedTo(id) == null)
                    }
                    i = next.state
                }
                3 -> {
                    val before = s
                    i = intentions.reactivate(i, pickIntention()).state
                    assertEquals(before, s) // reactivation restores nothing
                }
                4, 5 -> {
                    val t = book.register(s, names.random(r), hashes.random(r), if (r.nextBoolean()) null else pickIntention(), lookup)
                    if (t.result is SpaceWriteResult.Rejected) assertEquals(s, t.state)
                    if (t.result == SpaceWriteResult.Rejected(SpaceRejection.LimitReached(SpaceRules().maxSpaces))) {
                        assertEquals(SpaceRules().maxSpaces, s.spaces.size)
                    }
                    s = t.state
                }
                6 -> {
                    val intentionId = if (r.nextInt(4) == 0) null else pickIntention()
                    val id = pickSpace()
                    val t = book.setIntention(s, id, intentionId, lookup)
                    val target = intentionId?.let { lookup(it) }
                    if (s.find(id) == null || (intentionId != null && (target == null || !target.isActive))) {
                        assertTrue(t.result is SpaceWriteResult.Rejected)
                    }
                    if (t.result is SpaceWriteResult.Rejected) assertEquals(s, t.state)
                    s = t.state
                }
                7 -> {
                    val t = book.rename(s, pickSpace(), names.random(r))
                    if (t.result is SpaceWriteResult.Rejected) assertEquals(s, t.state)
                    s = t.state
                }
                else -> s = book.delete(s, pickSpace()).state
            }
            s.spaces.forEach { sp ->
                sp.intentionId?.let { id -> assertTrue(i.find(id)?.isActive == true, "a Space is linked to an inactive or missing Intention") }
            }
            val linked = s.spaces.mapNotNull { it.intentionId }
            assertEquals(linked.size, linked.toSet().size, "an Intention has two Spaces")
            assertEquals(s.spaces.size, s.spaces.map { it.tokenHash.toList() }.toSet().size, "two Spaces share a hash")
            assertTrue(s.spaces.size <= SpaceRules().maxSpaces, "more Spaces than the maximum")
        }
    }

    @Test
    fun theFifthSpaceIsAcceptedAndTheSixthIsRefusedWithLimitReached() {
        var s = empty
        repeat(5) { n -> s = reg(s, "S$n", ByteArray(32) { (n + 1).toByte() }).state }
        assertEquals(5, s.spaces.size)
        val sixth = reg(s, "S6", ByteArray(32) { 9 })
        assertEquals(SpaceWriteResult.Rejected(SpaceRejection.LimitReached(5)), sixth.result)
        assertEquals(s, sixth.state)
    }

    @Test
    fun afterADeleteOneMoreSpaceCanBeRegisteredAndOtherWritesIgnoreTheLimit() {
        var s = empty
        repeat(5) { n -> s = reg(s, "S$n", ByteArray(32) { (n + 1).toByte() }, null).state }
        assertEquals(SpaceWriteResult.Saved, book.rename(s, 1, "New").result)
        assertEquals(SpaceWriteResult.Saved, book.setIntention(s, 1, 1, lookup).result)
        s = book.delete(s, 1).state
        val again = reg(s, "Again", ByteArray(32) { 9 })
        assertEquals(SpaceWriteResult.Saved, again.result)
        assertEquals(5, again.state.spaces.size)
    }

    @Test
    fun theMaximumIsAnInjectedRuleValue() {
        val two = SpaceBook(SpaceRules(maxSpaces = 2))
        var s = two.register(empty, "A", hashA, null, lookup).state
        s = two.register(s, "B", hashB, null, lookup).state
        assertEquals(
            SpaceWriteResult.Rejected(SpaceRejection.LimitReached(2)),
            two.register(s, "C", ByteArray(32) { 3 }, null, lookup).result,
        )
        assertEquals(5, SpaceRules().maxSpaces)
        assertTrue(runCatching { SpaceRules(maxSpaces = 0) }.isFailure)
    }

    @Test
    fun aDeletedSpaceIsNotRestoredByReactivatingItsIntentionOrRegisteringAgain() {
        val intentions = IntentionBook()
        var i = intentions.create(IntentionState(), "Read").state
        val id = i.items.single().id
        val look: (Long) -> Intention? = { i.find(it) }
        var s = book.register(empty, "Desk", hashA, id, look).state
        s = book.delete(s, 1).state
        i = intentions.archive(i, id).state
        s = book.clearAssociationsTo(s, id)
        i = intentions.reactivate(i, id).state
        assertTrue(s.spaces.isEmpty())
        assertNull(s.findByHash(hashA))
        assertNull(s.linkedTo(id))
    }
}
