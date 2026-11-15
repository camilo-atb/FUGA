package com.fuga.app.data.repo

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import app.fuga.domain.intentions.IntentionWriteResult
import app.fuga.domain.spaces.Space
import app.fuga.domain.spaces.SpaceRejection
import app.fuga.domain.spaces.SpaceWriteResult
import app.fuga.domain.validation.TextProblem
import com.fuga.app.data.db.FugaDatabase
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Room tests of the Space store (tasks 3.2 to 3.4, 6.7 app part) on Robolectric (JVM, no device): real generated DAO and
 * SQLite with foreign keys on. No tag is involved: the hashes are fixed test bytes.
 */
@RunWith(AndroidJUnit4::class)
class RoomSpaceRepositoryTest {
    private val context: Context = ApplicationProvider.getApplicationContext()
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private lateinit var db: FugaDatabase
    private lateinit var spaces: RoomSpaceRepository
    private lateinit var intentions: RoomIntentionRepository

    private val hashA = ByteArray(32) { 1 }
    private val hashB = ByteArray(32) { 2 }

    @Before
    fun setUp() {
        db = Room.inMemoryDatabaseBuilder(context, FugaDatabase::class.java).build()
        spaces = RoomSpaceRepository(db)
        intentions = RoomIntentionRepository(
            db,
            scope,
            cleaners = listOf(observedAppAssociationCleaner(db), spaceAssociationCleaner(db)),
        )
    }

    @After
    fun tearDown() {
        scope.cancel()
        db.close()
    }

    private fun stored(): List<Space> = runBlocking { spaces.observeAll().first() }

    private suspend fun newIntention(text: String = "Read"): Long {
        intentions.create(text)
        return intentions.observeAll().first().last().id
    }

    private fun invalid(problem: TextProblem) = SpaceWriteResult.Rejected(SpaceRejection.InvalidName(problem))

    @Test
    fun registerStoresTheTrimmedNameTheHashAndTheLink() = runBlocking {
        val intention = newIntention()
        assertEquals(SpaceWriteResult.Saved, spaces.register("  Desk ", hashA, intention))
        val s = stored().single()
        assertEquals("Desk", s.name)
        assertEquals(intention, s.intentionId)
        assertArrayEquals(hashA, s.tokenHash)
        assertEquals(32, s.tokenHash.size)
        assertEquals(s, spaces.findByHash(hashA.copyOf()))
    }

    @Test
    fun registerWithoutAnIntentionIsAllowed() = runBlocking {
        assertEquals(SpaceWriteResult.Saved, spaces.register("Desk", hashA, null))
        assertNull(stored().single().intentionId)
    }

    @Test
    fun aNameOf50GraphemesIsAcceptedAndEmptyBlankOr51AreRefusedSavingNothing() = runBlocking {
        val fifty = "\uD83C\uDDEA\uD83C\uDDF8".repeat(50) // 50 flags: 100 code points, 50 visible characters
        assertEquals(SpaceWriteResult.Saved, spaces.register(fifty, hashA, null))
        val before = stored()
        assertEquals(invalid(TextProblem.EMPTY), spaces.register("", hashB, null))
        assertEquals(invalid(TextProblem.EMPTY), spaces.register("   ", hashB, null))
        assertEquals(invalid(TextProblem.TOO_LONG), spaces.register("a".repeat(51), hashB, null))
        assertEquals(before, stored())
        assertNull(spaces.findByHash(hashB))
    }

    @Test
    fun aHashThatIsNot32BytesIsRefused() = runBlocking {
        assertEquals(SpaceWriteResult.Rejected(SpaceRejection.InvalidTokenHash), spaces.register("Desk", ByteArray(16), null))
        assertTrue(stored().isEmpty())
    }

    @Test
    fun anArchivedOrMissingIntentionIsRefused() = runBlocking {
        val archived = newIntention("Archived")
        intentions.archive(archived)
        assertEquals(SpaceWriteResult.Rejected(SpaceRejection.IntentionNotActive), spaces.register("Desk", hashA, archived))
        assertEquals(SpaceWriteResult.Rejected(SpaceRejection.IntentionNotFound), spaces.register("Desk", hashA, 999))
        assertTrue(stored().isEmpty())
    }

    @Test
    fun aSecondSpaceForTheSameIntentionIsRefused() = runBlocking {
        val intention = newIntention()
        spaces.register("One", hashA, intention)
        assertEquals(SpaceWriteResult.Rejected(SpaceRejection.IntentionAlreadyLinked), spaces.register("Two", hashB, intention))
        assertEquals(listOf("One"), stored().map { it.name })
        assertEquals(SpaceWriteResult.Saved, spaces.register("Two", hashB, null)) // without a link it is fine
    }

    private fun hashN(n: Int) = ByteArray(32) { (n + 10).toByte() }

    @Test
    fun theSixthSpaceIsRefusedWithLimitReachedAndNothingIsWritten() = runBlocking {
        repeat(5) { n -> assertEquals(SpaceWriteResult.Saved, spaces.register("S$n", hashN(n), null)) }
        assertEquals(SpaceWriteResult.Rejected(SpaceRejection.LimitReached(5)), spaces.register("S6", hashN(9), null))
        assertEquals(5, stored().size)
        assertNull(spaces.findByHash(hashN(9)))
        // Rename and unlink are not affected by the limit.
        val id = stored().first().id
        assertEquals(SpaceWriteResult.Saved, spaces.rename(id, "Renamed"))
        assertEquals(SpaceWriteResult.Saved, spaces.setIntention(id, null))
    }

    @Test
    fun afterDeletingOneSpaceAnotherCanBeRegisteredAndADeletedSpaceIsNotRestored() = runBlocking {
        val intention = newIntention()
        spaces.register("S0", hashN(0), intention)
        repeat(4) { n -> spaces.register("S${n + 1}", hashN(n + 1), null) }
        val first = stored().first().id
        assertEquals(SpaceWriteResult.Saved, spaces.delete(first))
        assertEquals(SpaceWriteResult.Saved, spaces.register("New", hashN(9), null))
        assertEquals(5, stored().size)
        // Archiving and reactivating the Intention, or registering the same tag, brings nothing back by itself.
        intentions.archive(intention)
        intentions.reactivate(intention)
        assertTrue(stored().none { it.name == "S0" })
        assertNull(spaces.findByHash(hashN(0)))
        assertEquals(SpaceWriteResult.Rejected(SpaceRejection.LimitReached(5)), spaces.register("S0", hashN(0), intention))
        assertEquals(5, stored().size)
    }

    @Test
    fun theMaximumIsInjected() = runBlocking {
        val two = RoomSpaceRepository(db, app.fuga.domain.spaces.SpaceRules(maxSpaces = 2))
        two.register("A", hashA, null)
        two.register("B", hashB, null)
        assertEquals(SpaceWriteResult.Rejected(SpaceRejection.LimitReached(2)), two.register("C", hashN(5), null))
        assertEquals(2, stored().size)
    }

    @Test
    fun aDuplicateHashIsRefusedAndKeepsTheFirstSpace() = runBlocking {
        spaces.register("One", hashA, null)
        assertEquals(SpaceWriteResult.Rejected(SpaceRejection.DuplicateTag), spaces.register("Two", hashA.copyOf(), null))
        assertEquals(listOf("One"), stored().map { it.name })
    }

    @Test
    fun renameKeepsTheHashAndTheLinkAndRefusesInvalidNames() = runBlocking {
        val intention = newIntention()
        spaces.register("Desk", hashA, intention)
        val id = stored().single().id
        assertEquals(SpaceWriteResult.Saved, spaces.rename(id, " Chair "))
        val s = stored().single()
        assertEquals("Chair", s.name)
        assertArrayEquals(hashA, s.tokenHash)
        assertEquals(intention, s.intentionId)
        assertEquals(invalid(TextProblem.EMPTY), spaces.rename(id, " "))
        assertEquals(invalid(TextProblem.TOO_LONG), spaces.rename(id, "a".repeat(51)))
        assertEquals("Chair", stored().single().name)
        assertEquals(SpaceWriteResult.Rejected(SpaceRejection.NotFound), spaces.rename(999, "x"))
    }

    @Test
    fun relinkAndUnlinkWorkAndRespectTheRules() = runBlocking {
        val first = newIntention("First")
        val second = newIntention("Second")
        val archived = newIntention("Archived")
        intentions.archive(archived)
        spaces.register("One", hashA, first)
        spaces.register("Two", hashB, null)
        val one = stored()[0].id
        val two = stored()[1].id
        assertEquals(SpaceWriteResult.Saved, spaces.setIntention(one, second))
        assertEquals(second, stored()[0].intentionId)
        // The first Intention is free again; the second now belongs to "One".
        assertEquals(SpaceWriteResult.Saved, spaces.setIntention(two, first))
        assertEquals(SpaceWriteResult.Rejected(SpaceRejection.IntentionAlreadyLinked), spaces.setIntention(two, second))
        assertEquals(SpaceWriteResult.Rejected(SpaceRejection.IntentionNotActive), spaces.setIntention(two, archived))
        assertEquals(SpaceWriteResult.Rejected(SpaceRejection.IntentionNotFound), spaces.setIntention(two, 999))
        assertEquals(first, stored()[1].intentionId) // refusals keep the state
        assertEquals(SpaceWriteResult.Saved, spaces.setIntention(two, first)) // same Intention again is allowed
        assertEquals(SpaceWriteResult.Saved, spaces.setIntention(two, null))
        assertNull(stored()[1].intentionId)
        assertEquals(SpaceWriteResult.Rejected(SpaceRejection.NotFound), spaces.setIntention(999, null))
    }

    @Test
    fun deleteRemovesTheRowAndTheHashSoTheTagReadsAsUnregistered() = runBlocking {
        spaces.register("Desk", hashA, null)
        assertNotNull(spaces.findByHash(hashA))
        val id = stored().single().id
        assertEquals(SpaceWriteResult.Saved, spaces.delete(id))
        assertTrue(stored().isEmpty())
        assertNull(spaces.findByHash(hashA))
        assertEquals(SpaceWriteResult.Rejected(SpaceRejection.NotFound), spaces.delete(id))
        // The same tag can be registered again as a new Space.
        assertEquals(SpaceWriteResult.Saved, spaces.register("Desk again", hashA, null))
    }

    @Test
    fun archivingTheIntentionClearsTheLinkKeepsTheSpaceAndReactivationRestoresNothing() = runBlocking {
        val id = newIntention()
        spaces.register("Desk", hashA, id)
        assertEquals(IntentionWriteResult.Saved, intentions.archive(id))
        val s = stored().single()
        assertNull(s.intentionId)
        assertEquals("Desk", s.name)
        assertArrayEquals(hashA, s.tokenHash)
        intentions.reactivate(id)
        assertNull(stored().single().intentionId)
    }

    @Test
    fun deletingTheIntentionClearsTheLinkAndKeepsTheSpace() = runBlocking {
        val id = newIntention()
        spaces.register("Desk", hashA, id)
        assertEquals(IntentionWriteResult.Saved, intentions.delete(id))
        assertNull(stored().single().intentionId)
        assertEquals("Desk", stored().single().name)
    }

    @Test
    fun theForeignKeySetsNullEvenWithoutTheCleaner() = runBlocking {
        val id = newIntention()
        spaces.register("Desk", hashA, id)
        db.intentions().delete(id) // straight to the DAO: only the schema acts
        assertNull(stored().single().intentionId)
        assertEquals(1, stored().size)
    }

    @Test
    fun theDatabaseItselfRefusesTwoSpacesForOneIntentionAndTwoEqualHashes() = runBlocking {
        val id = newIntention()
        db.spaces().insert(com.fuga.app.data.db.SpaceEntity(name = "One", tokenHash = hashA, intentionId = id))
        val sameIntention = runCatching { db.spaces().insert(com.fuga.app.data.db.SpaceEntity(name = "Two", tokenHash = hashB, intentionId = id)) }
        val sameHash = runCatching { db.spaces().insert(com.fuga.app.data.db.SpaceEntity(name = "Three", tokenHash = hashA, intentionId = null)) }
        assertTrue(sameIntention.isFailure)
        assertTrue(sameHash.isFailure)
        // Many Spaces without an Intention are fine.
        db.spaces().insert(com.fuga.app.data.db.SpaceEntity(name = "Four", tokenHash = hashB, intentionId = null))
        db.spaces().insert(com.fuga.app.data.db.SpaceEntity(name = "Five", tokenHash = ByteArray(32) { 3 }, intentionId = null))
        assertEquals(3, stored().size)
    }

    @Test
    fun aRegisteredSpaceStoresExactly32BytesOfHashAndNoOtherTokenLikeColumn() = runBlocking {
        spaces.register("Desk", hashA, null)
        val columns = mutableMapOf<String, String>()
        db.openHelper.readableDatabase.query("PRAGMA table_info(space)").use { c ->
            while (c.moveToNext()) columns[c.getString(c.getColumnIndexOrThrow("name"))] = c.getString(c.getColumnIndexOrThrow("type"))
        }
        // Only the hash is a BLOB; there is no column for the token, the tag id or any raw value.
        assertEquals(setOf("id", "name", "token_hash", "intention_id"), columns.keys)
        assertEquals(listOf("token_hash"), columns.filterValues { it.equals("BLOB", ignoreCase = true) }.keys.toList())
        db.openHelper.readableDatabase.query("SELECT length(token_hash), typeof(token_hash) FROM space").use { c ->
            assertTrue(c.moveToFirst())
            assertEquals(32, c.getInt(0))
            assertEquals("blob", c.getString(1))
            assertEquals(1, c.count)
        }
        // A hash of the wrong size is refused and nothing is stored.
        assertEquals(SpaceWriteResult.Rejected(SpaceRejection.InvalidTokenHash), spaces.register("Other", ByteArray(16) { 4 }, null))
        assertEquals(1, stored().size)
    }

    @Test
    fun aFailingCleanerRollsTheIntentionWriteBack() = runBlocking {
        val id = newIntention()
        spaces.register("Desk", hashA, id)
        val broken = RoomIntentionRepository(db, scope, cleaners = listOf(IntentionAssociationCleaner { error("boom") }))
        assertEquals(IntentionWriteResult.Failed, broken.archive(id))
        assertTrue(intentions.observeAll().first().single().isActive)
        assertEquals(id, stored().single().intentionId)
    }

    @Test
    fun aStorageFailureIsReportedAndKeepsTheStoredSpaces() = runBlocking {
        spaces.register("Desk", hashA, null)
        val before = stored()
        // A closed database under the repository: every write now fails, nothing can be changed.
        val other = Room.inMemoryDatabaseBuilder(context, FugaDatabase::class.java).build()
        other.close()
        val broken = RoomSpaceRepository(other)
        assertEquals(SpaceWriteResult.Failed, broken.register("Other", hashB, null))
        assertEquals(SpaceWriteResult.Failed, broken.rename(1, "x"))
        assertEquals(SpaceWriteResult.Failed, broken.setIntention(1, null))
        assertEquals(SpaceWriteResult.Failed, broken.delete(1))
        assertEquals(before, stored())
    }
}
