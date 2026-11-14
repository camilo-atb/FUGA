package com.fuga.app.data.repo

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import app.fuga.domain.intentions.IntentionWriteResult
import app.fuga.domain.observedapps.ObservedAppRejection
import app.fuga.domain.observedapps.ObservedAppRules
import app.fuga.domain.observedapps.ObservedAppWriteResult
import com.fuga.app.data.db.FugaDatabase
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Room tests of the Observed_App store (tasks 3.4, 6.6 app part) on Robolectric (JVM, no device): real generated DAO and
 * SQLite with foreign keys on. Device run of the same code: see docs/validation/increment-e-device.md.
 */
@RunWith(AndroidJUnit4::class)
class RoomObservedAppRepositoryTest {
    private val context: Context = ApplicationProvider.getApplicationContext()
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private lateinit var db: FugaDatabase
    private lateinit var apps: RoomObservedAppRepository
    private lateinit var intentions: RoomIntentionRepository
    private val rules = ObservedAppRules()

    @Before
    fun setUp() {
        db = Room.inMemoryDatabaseBuilder(context, FugaDatabase::class.java).build()
        apps = RoomObservedAppRepository(db, scope, rules)
        intentions = RoomIntentionRepository(db, scope, cleaners = listOf(observedAppAssociationCleaner(db)))
    }

    @After
    fun tearDown() {
        scope.cancel()
        db.close()
    }

    private fun stored() = runBlocking { apps.observeAll().first() }
    private suspend fun newIntention(text: String = "Read"): Long {
        intentions.create(text)
        return intentions.observeAll().first().last().id
    }

    @Test
    fun selectStoresTheDefaultThresholdWithoutIntentionAndDeselectRemovesIt() = runBlocking {
        assertEquals(ObservedAppWriteResult.Saved, apps.select("a.one", "One"))
        val a = stored().single()
        assertEquals(rules.defaultThresholdMinutes, a.thresholdMinutes)
        assertNull(a.preferredIntentionId)
        assertEquals(ObservedAppWriteResult.Saved, apps.deselect("a.one"))
        assertTrue(stored().isEmpty())
    }

    @Test
    fun selectingTwiceKeepsOneRowAndTheChosenThreshold() = runBlocking {
        apps.select("a.one", "One")
        apps.setThreshold("a.one", 30)
        apps.select("a.one", "One")
        assertEquals(listOf(30), stored().map { it.thresholdMinutes })
    }

    @Test
    fun thresholdBoundsAreAcceptedAndOutsideIsRefusedKeepingThePreviousValue() = runBlocking {
        apps.select("a.one", "One")
        assertEquals(ObservedAppWriteResult.Saved, apps.setThreshold("a.one", rules.minMinutes))
        assertEquals(ObservedAppWriteResult.Saved, apps.setThreshold("a.one", rules.maxMinutes))
        assertEquals(ObservedAppWriteResult.Saved, apps.setThreshold("a.one", 20))
        for (bad in listOf(rules.minMinutes - 1, rules.maxMinutes + 1, 0, -1)) {
            assertEquals(
                ObservedAppWriteResult.Rejected(ObservedAppRejection.ThresholdOutOfRange(rules.minMinutes, rules.maxMinutes)),
                apps.setThreshold("a.one", bad),
            )
            assertEquals(20, stored().single().thresholdMinutes)
        }
    }

    @Test
    fun thresholdOfAnUnselectedAppIsRefused() = runBlocking {
        assertEquals(ObservedAppWriteResult.Rejected(ObservedAppRejection.AppNotSelected), apps.setThreshold("a.none", 20))
        assertTrue(stored().isEmpty())
    }

    @Test
    fun preferredIntentionMustBeActiveAndCanBeRemoved() = runBlocking {
        apps.select("a.one", "One")
        val active = newIntention("Active")
        val archived = newIntention("Archived")
        intentions.archive(archived)
        assertEquals(ObservedAppWriteResult.Saved, apps.setPreferredIntention("a.one", active))
        assertEquals(active, stored().single().preferredIntentionId)
        assertEquals(
            ObservedAppWriteResult.Rejected(ObservedAppRejection.IntentionNotActive),
            apps.setPreferredIntention("a.one", archived),
        )
        assertEquals(ObservedAppWriteResult.Rejected(ObservedAppRejection.IntentionNotFound), apps.setPreferredIntention("a.one", 999))
        assertEquals(active, stored().single().preferredIntentionId) // refusals keep the state
        assertEquals(ObservedAppWriteResult.Saved, apps.setPreferredIntention("a.one", null))
        assertNull(stored().single().preferredIntentionId)
    }

    @Test
    fun archivingTheIntentionClearsTheAssociationAndKeepsTheThresholdAndReactivationRestoresNothing() = runBlocking {
        apps.select("a.one", "One")
        apps.select("a.two", "Two")
        val id = newIntention()
        apps.setPreferredIntention("a.one", id)
        apps.setPreferredIntention("a.two", id)
        apps.setThreshold("a.one", 45)
        assertEquals(IntentionWriteResult.Saved, intentions.archive(id))
        assertTrue(stored().all { it.preferredIntentionId == null })
        assertEquals(45, stored().first { it.packageName == "a.one" }.thresholdMinutes)
        intentions.reactivate(id)
        assertTrue(stored().all { it.preferredIntentionId == null })
    }

    @Test
    fun deletingTheIntentionClearsTheAssociation() = runBlocking {
        apps.select("a.one", "One")
        val id = newIntention()
        apps.setPreferredIntention("a.one", id)
        assertEquals(IntentionWriteResult.Saved, intentions.delete(id))
        assertNull(stored().single().preferredIntentionId)
    }

    @Test
    fun theForeignKeySetsNullEvenWithoutTheCleaner() = runBlocking {
        apps.select("a.one", "One")
        val id = newIntention()
        apps.setPreferredIntention("a.one", id)
        db.intentions().delete(id) // straight to the DAO: only the schema acts
        assertNull(stored().single().preferredIntentionId)
        assertEquals(1, stored().size)
    }

    @Test
    fun aFailingCleanerRollsTheIntentionWriteBack() = runBlocking {
        apps.select("a.one", "One")
        val id = newIntention()
        apps.setPreferredIntention("a.one", id)
        val broken = RoomIntentionRepository(db, scope, cleaners = listOf(IntentionAssociationCleaner { error("boom") }))
        assertEquals(IntentionWriteResult.Failed, broken.archive(id))
        assertTrue(intentions.observeAll().first().single().isActive)
        assertEquals(id, stored().single().preferredIntentionId)
    }

    @Test
    fun countFollowsTheSelection() = runBlocking {
        apps.select("a.one", "One")
        apps.select("a.two", "Two")
        apps.deselect("a.one")
        val deadline = System.currentTimeMillis() + 5_000
        while (apps.count.value != 1 && System.currentTimeMillis() < deadline) Thread.sleep(20)
        assertEquals(1, apps.count.value)
    }

    @Test
    fun aStorageFailureIsReportedAndKeepsTheStoredSelection() = runBlocking {
        apps.select("a.one", "One")
        val before = stored()
        // Close the database under the repository: every write now fails, nothing can be changed.
        val other = Room.inMemoryDatabaseBuilder(context, FugaDatabase::class.java).build()
        other.close()
        val broken = RoomObservedAppRepository(other, scope, rules)
        assertEquals(ObservedAppWriteResult.Failed, broken.select("a.two", "Two"))
        assertEquals(before, stored())
    }
}
