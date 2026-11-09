package com.fuga.app.data.repo

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import app.fuga.domain.intentions.IntentionBook
import app.fuga.domain.intentions.IntentionRejection
import app.fuga.domain.intentions.IntentionState
import app.fuga.domain.intentions.IntentionWriteResult
import app.fuga.domain.validation.TextProblem
import com.fuga.app.data.db.FugaDatabase
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import kotlin.random.Random

/**
 * Room tests of the Intention store (tasks 3.4, 3.7 Intention part, 6.6 Intention part) on Robolectric (JVM, no
 * device). They use the real generated DAO and SQLite. The device run of the same code is still pending.
 */
@RunWith(AndroidJUnit4::class)
class RoomIntentionRepositoryTest {
    private val context: Context = ApplicationProvider.getApplicationContext()
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private lateinit var db: FugaDatabase
    private lateinit var repo: RoomIntentionRepository

    private fun memoryDb() = Room.inMemoryDatabaseBuilder(context, FugaDatabase::class.java).build()

    @Before
    fun setUp() {
        db = memoryDb()
        repo = RoomIntentionRepository(db, scope)
    }

    @After
    fun tearDown() {
        scope.cancel()
        db.close()
    }

    private fun all() = runBlocking { repo.observeAll().first() }

    @Test
    fun createStoresTheTrimmedTextAsActive() = runBlocking {
        assertEquals(IntentionWriteResult.Saved, repo.create("  Read a chapter \n"))
        val stored = all().single()
        assertEquals("Read a chapter", stored.text)
        assertTrue(stored.isActive)
    }

    @Test
    fun invalidTextIsRefusedAndNothingIsStored() = runBlocking {
        assertEquals(IntentionWriteResult.Rejected(IntentionRejection.InvalidText(TextProblem.EMPTY)), repo.create("   "))
        assertEquals(IntentionWriteResult.Rejected(IntentionRejection.InvalidText(TextProblem.TOO_LONG)), repo.create("a".repeat(81)))
        assertEquals(IntentionWriteResult.Saved, repo.create("a".repeat(80)))
        assertEquals(1, all().size)
    }

    @Test
    fun theActiveMaximumIsEnforcedInsideTheTransaction() = runBlocking {
        // Ten concurrent creations: the count is read and written in one transaction, so exactly five succeed.
        val results = (1..10).map { n -> async(Dispatchers.IO) { repo.create("Intention $n") } }.awaitAll()
        assertEquals(5, results.count { it == IntentionWriteResult.Saved })
        assertEquals(5, results.count { it == IntentionWriteResult.Rejected(IntentionRejection.ActiveLimitOnCreate) })
        assertEquals(5, all().count { it.isActive })
    }

    @Test
    fun archiveAndReactivateRespectTheMaximum() = runBlocking {
        repeat(5) { repo.create("I$it") }
        val first = all().first().id
        assertEquals(IntentionWriteResult.Saved, repo.archive(first))
        assertEquals(4, all().count { it.isActive })
        repo.create("Another")
        assertEquals(IntentionWriteResult.Rejected(IntentionRejection.ActiveLimitOnReactivate), repo.reactivate(first))
        assertTrue(all().first { it.id == first }.isActive.not())
        repo.archive(all().last().id)
        assertEquals(IntentionWriteResult.Saved, repo.reactivate(first))
        assertTrue(all().first { it.id == first }.isActive)
    }

    @Test
    fun deletedIdsAreNeverReused() = runBlocking {
        repo.create("One")
        repo.create("Two")
        val two = all().last().id
        assertEquals(IntentionWriteResult.Saved, repo.delete(two))
        repo.create("Three")
        assertTrue(all().last().id > two)
        assertEquals(listOf("One", "Three"), all().map { it.text })
    }

    @Test
    fun missingIdsAreRefusedAsNotFound() = runBlocking {
        val nf = IntentionWriteResult.Rejected(IntentionRejection.NotFound)
        assertEquals(nf, repo.archive(99))
        assertEquals(nf, repo.reactivate(99))
        assertEquals(nf, repo.delete(99))
    }

    @Test
    fun associationsAreClearedOnArchiveAndDeleteButNeverRestoredOnReactivate() = runBlocking {
        val cleared = mutableListOf<Long>()
        val withCleaner = RoomIntentionRepository(db, scope, cleaners = listOf(IntentionAssociationCleaner { cleared += it }))
        withCleaner.create("Walk")
        withCleaner.create("Read")
        val (walk, read) = all().map { it.id }
        withCleaner.archive(walk)
        withCleaner.reactivate(walk)
        withCleaner.delete(read)
        assertEquals(listOf(walk, read), cleared)
    }

    @Test
    fun aFailingCleanerRollsBackTheWholeOperation() = runBlocking {
        val failing = RoomIntentionRepository(db, scope, cleaners = listOf(IntentionAssociationCleaner { error("simulated") }))
        failing.create("Walk")
        val id = all().single().id
        assertEquals(IntentionWriteResult.Failed, failing.archive(id))
        assertTrue(all().single().isActive)
        assertEquals(IntentionWriteResult.Failed, failing.delete(id))
        assertEquals(1, all().size)
    }

    @Test
    fun aClosedDatabaseReportsFailedInsteadOfCrashing() = runBlocking {
        db.close()
        assertEquals(IntentionWriteResult.Failed, repo.create("Walk"))
    }

    @Test
    fun activeCountFollowsTheTable() = runBlocking {
        withTimeout(5_000) { repo.activeCount.filterNotNull().first { it == 0 } }
        repo.create("Walk")
        repo.create("Read")
        withTimeout(5_000) { repo.activeCount.first { it == 2 } }
        repo.archive(all().first().id)
        withTimeout(5_000) { repo.activeCount.first { it == 1 } }
        Unit
    }

    @Test
    fun intentionsSurviveClosingAndReopeningTheDatabase() = runBlocking {
        val name = "persist-test.db"
        context.deleteDatabase(name)
        val first = FugaDatabase.build(context, name)
        val firstScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
        RoomIntentionRepository(first, firstScope).apply {
            create("Walk")
            create("Read")
            archive(1)
        }
        firstScope.cancel()
        first.close()

        val second = FugaDatabase.build(context, name)
        val secondScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
        val reopened = RoomIntentionRepository(second, secondScope).observeAll().first()
        assertEquals(listOf("Walk" to false, "Read" to true), reopened.map { it.text to it.isActive })
        secondScope.cancel()
        second.close()
        context.deleteDatabase(name)
        Unit
    }

    // Feature: fuga-mvp, Property 20: Maximum of active Intentions (Room store against the pure model)
    // **Validates: Requirements 5.4, 5.12, 5.13**
    @Test
    fun property20_roomStoreMatchesThePureModel() = runBlocking {
        val book = IntentionBook()
        repeat(100) { iteration ->
            val r = Random(iteration)
            val memory = memoryDb()
            val store = RoomIntentionRepository(memory, scope)
            var model = IntentionState()
            repeat(r.nextInt(5, 25)) {
                val id = if (model.items.isEmpty() || r.nextInt(6) == 0) r.nextLong(1, 40) else model.items.random(r).id
                val (expected, actual) = when (r.nextInt(5)) {
                    0, 1 -> {
                        val raw = if (r.nextInt(5) == 0) " ".repeat(r.nextInt(3)) else "x".repeat(r.nextInt(1, 90))
                        book.create(model, raw) to store.create(raw)
                    }
                    2 -> book.archive(model, id) to store.archive(id)
                    3 -> book.reactivate(model, id) to store.reactivate(id)
                    else -> book.delete(model, id) to store.delete(id)
                }
                model = expected.state
                assertEquals(expected.result, actual)
                val stored = store.observeAll().first()
                assertEquals(model.items, stored)
                assertTrue(stored.count { it.isActive } <= 5)
            }
            memory.close()
        }
    }
}
