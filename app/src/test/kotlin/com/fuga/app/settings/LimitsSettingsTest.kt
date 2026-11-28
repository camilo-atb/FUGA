package com.fuga.app.settings

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import app.fuga.domain.limits.PauseChoice
import app.fuga.domain.model.LimitsSettings
import app.fuga.domain.model.SettingsProblem
import com.fuga.app.data.db.DemoLimitStateEntity
import com.fuga.app.data.db.FugaDatabase
import com.fuga.app.data.db.InvitationRecordEntity
import com.fuga.app.data.db.LimitStateEntity
import com.fuga.app.data.repo.RoomPauseRepository
import com.fuga.app.data.settings.LimitsStorage
import com.fuga.app.data.settings.SettingsStore
import com.fuga.app.data.settings.fugaDataStore
import com.fuga.app.monitor.FakeClock
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import java.time.Instant
import java.time.LocalTime

/** Task 8.7: the three DataStore keys, the controller, restore defaults and the Person-chosen Pause, on real stores. */
@RunWith(AndroidJUnit4::class)
class LimitsSettingsTest {
    private val context: Context = ApplicationProvider.getApplicationContext()
    private val settings = SettingsStore(context)
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Unconfined)
    private lateinit var db: FugaDatabase

    private val normalRow = LimitStateEntity(1, 2, "2026-06-01", 2, "2026-06-01", 5_000_000_000_000L, 7)
    private val demoRow = DemoLimitStateEntity(1, 4, "2026-06-01", 1, "2026-06-01", 888, 2)

    @Before
    fun setUp() {
        runBlocking { settings.clearAll() }
        db = Room.inMemoryDatabaseBuilder(context, FugaDatabase::class.java).allowMainThreadQueries().build()
    }

    @After
    fun tearDown() = db.close()

    private fun controller(storage: LimitsStorage = settings, initial: LimitsSettings = LimitsSettings()) =
        LimitsSettingsController(storage, initial, scope)

    // --- persistence ---

    @Test
    fun missingKeysGiveTheDefaults() = runBlocking {
        assertEquals(LimitsSettings(), settings.limits.first())
        assertEquals(LimitsSettings(), settings.readInitial().limits)
    }

    @Test
    fun theThreeKeysRoundTrip() = runBlocking {
        settings.setLimits(2, 13 * 60, 14 * 60 + 30)
        val expected = LimitsSettings(dailyCap = 2, quietStart = LocalTime.of(13, 0), quietEnd = LocalTime.of(14, 30))
        assertEquals(expected, settings.limits.first())
        assertEquals(expected, settings.readInitial().limits)
    }

    @Test
    fun anInvalidStoredSetGivesTheDefaultsAsAWholeAndIsNotClamped() = runBlocking {
        for ((cap, s, e) in listOf(Triple(9, 1320, 480), Triple(0, 1320, 480), Triple(3, 600, 600), Triple(3, 600, 659), Triple(3, 480, 1320), Triple(3, 1440, 480))) {
            settings.setLimits(cap, s, e)
            assertEquals("$cap $s $e", LimitsSettings(), settings.limits.first())
        }
    }

    @Test
    fun aWronglyTypedStoredValueGivesTheDefaults() = runBlocking {
        settings.setLimits(2, 780, 840)
        context.fugaDataStore.edit { it[stringPreferencesKey("limits_daily_cap")] = "two" }
        assertEquals(LimitsSettings(), settings.limits.first())
        assertEquals(LimitsSettings(), settings.readInitial().limits)
    }

    @Test
    fun theDemoProfileIsNotAffectedByTheStoredNormalValues() = runBlocking {
        settings.setLimits(1, 13 * 60, 14 * 60)
        val profiles = app.fuga.domain.model.LimitProfiles(normalSource = { runBlocking { settings.limits.first() } }, demo = app.fuga.domain.model.DemoLimitsProfile())
        assertEquals(1, profiles.settingsFor(false).dailyCap)
        assertEquals(6, profiles.settingsFor(true).dailyCap)
        assertEquals(LocalTime.of(4, 0), profiles.settingsFor(true).quietStart)
        assertEquals(LocalTime.of(5, 0), profiles.settingsFor(true).quietEnd)
    }

    // --- controller ---

    @Test
    fun savingAValidCapAndWindowPersistsAndUpdatesTheSnapshot() = runBlocking {
        val c = controller()
        assertTrue(c.saveCap(5).isEmpty())
        c.lastWrite!!.join()
        assertTrue(c.saveQuiet(23 * 60 + 30, 30).isEmpty()) // crosses midnight, 60 minutes
        c.lastWrite!!.join()
        assertEquals(LimitsSettings(5, LocalTime.of(23, 30), LocalTime.of(0, 30)), c.saved)
        assertEquals(c.saved, settings.limits.first())
    }

    @Test
    fun aRefusedWindowIsExplainedAndTheSavedValueIsKept() = runBlocking {
        val c = controller()
        assertEquals(listOf(SettingsProblem.QUIET_START_EQUALS_END), c.saveQuiet(600, 600))
        assertEquals(listOf(SettingsProblem.QUIET_LENGTH_OUT_OF_RANGE), c.saveQuiet(8 * 60, 22 * 60)) // 14 h
        assertEquals(listOf(SettingsProblem.QUIET_LENGTH_OUT_OF_RANGE), c.saveQuiet(600, 659)) // 59 min
        assertEquals(listOf(SettingsProblem.QUIET_LENGTH_OUT_OF_RANGE), c.saveQuiet(600, 600 + 721))
        assertEquals(LimitsSettings(), c.saved)
        assertEquals(LimitsSettings(), settings.limits.first())
        assertEquals(listOf(SettingsProblem.CAP_OUT_OF_RANGE), c.saveCap(7))
        assertEquals(listOf(SettingsProblem.CAP_OUT_OF_RANGE), c.saveCap(0))
        assertEquals(listOf(SettingsProblem.CAP_OUT_OF_RANGE), c.state.value.capProblems)
        assertEquals(3, c.saved.dailyCap)
        assertTrue(c.saveCap(4).isEmpty())
        assertTrue(c.state.value.capProblems.isEmpty())
    }

    @Test
    fun aFailedWriteKeepsThePreviousValuesAndInforms() = runBlocking {
        val failing = object : LimitsStorage {
            override val limits: Flow<LimitsSettings> = flowOf(LimitsSettings())
            override suspend fun setLimits(dailyCap: Int, quietStartMin: Int, quietEndMin: Int) = error("disk full")
            override suspend fun restoreLimitDefaults() = error("disk full")
        }
        val c = controller(failing, LimitsSettings(dailyCap = 2))
        c.saveCap(5)
        assertEquals(2, c.saved.dailyCap)
        assertTrue(c.state.value.saveFailed)
        c.requestRestore()
        c.confirmRestore()!!.join()
        assertEquals(2, c.saved.dailyCap)
        assertTrue(c.state.value.saveFailed)
        assertFalse(c.state.value.confirmingRestore)
    }

    // --- restore defaults ---

    @Test
    fun restoreNeedsTheConfirmationAndCancelChangesNothing() = runBlocking {
        settings.setLimits(1, 13 * 60, 14 * 60)
        val c = controller(initial = settings.limits.first())
        assertNull(c.confirmRestore()) // no request yet
        c.requestRestore()
        assertTrue(c.state.value.confirmingRestore)
        c.cancelRestore()
        assertFalse(c.state.value.confirmingRestore)
        assertNull(c.confirmRestore())
        assertEquals(1, c.saved.dailyCap)
        assertEquals(1, settings.limits.first().dailyCap)
    }

    @Test
    fun restoreWritesTheDefaultsAndLeavesCountersPauseDemoAndHistoryUntouched() = runBlocking {
        val record = InvitationRecordEntity(
            sessionKey = "k", decidedAtMs = 1, localDay = "2026-06-01", packageName = "p", sessionDurationSeconds = 1,
            sessionStartedAtMs = 1, offeredIntentionId = 1, chosenIntentionId = null, response = "accepted", demo = false,
            publishedAtMs = null, respondedAtMs = 2, notificationId = null,
        )
        db.invitations().insertIfAbsent(record)
        db.limitState().upsert(normalRow)
        db.demoLimitState().upsert(demoRow)
        settings.setLimits(1, 13 * 60, 14 * 60)
        val c = controller(initial = settings.limits.first())
        c.requestRestore()
        c.confirmRestore()!!.join()
        assertEquals(LimitsSettings(), c.saved)
        assertEquals(LimitsSettings(), settings.limits.first())
        assertEquals(3, settings.readInitial().limits.dailyCap)
        assertEquals(normalRow, db.limitState().load()) // daily count, rejections and the active Pause are kept
        assertEquals(demoRow, db.demoLimitState().load())
        assertEquals(1, db.invitations().count())
        assertTrue(c.state.value.restoreDone)
    }

    // --- Person-chosen Pause ---

    private val noon = Instant.parse("2026-06-01T12:00:00Z").toEpochMilli()
    private val clock = FakeClock(wall = noon)

    @Test
    fun startingAPauseWritesOnlyTheNormalRowAndCancelClearsOnlyThatField() = runBlocking {
        val start = LimitStateEntity(1, 2, "2026-06-01", 1, "2026-06-01", null, 7)
        db.limitState().upsert(start)
        db.demoLimitState().upsert(demoRow)
        val pauses = PauseController(RoomPauseRepository(db), clock, scope).also { it.start() }
        pauses.begin(PauseChoice.Minutes(30)).join()
        withTimeout(5_000) { pauses.state.first { it.activeUntilMs != null } }
        assertEquals(start.copy(pausedUntilMs = noon + 30 * 60_000L), db.limitState().load())
        assertEquals(demoRow, db.demoLimitState().load())
        assertEquals(noon + 30 * 60_000L, pauses.activeUntil())
        pauses.cancel().join()
        withTimeout(5_000) { pauses.state.first { it.activeUntilMs == null } }
        assertEquals(start, db.limitState().load())
        assertEquals(demoRow, db.demoLimitState().load())
        assertNull(pauses.activeUntil())
    }

    @Test
    fun aPauseWithoutARowCreatesTheNormalRowOnlyAndEndOfDayIsTheNextMidnight() = runBlocking {
        val pauses = PauseController(RoomPauseRepository(db), clock, scope).also { it.start() }
        pauses.begin(PauseChoice.EndOfDay).join()
        assertEquals(Instant.parse("2026-06-02T00:00:00Z").toEpochMilli(), db.limitState().load()!!.pausedUntilMs)
        assertNull(db.demoLimitState().load())
    }

    @Test
    fun aLongerPauseIsNeverShortenedAndAnOutOfRangeLengthWritesNothing() = runBlocking {
        val long = noon + 200 * 60_000L
        db.limitState().upsert(normalRow.copy(pausedUntilMs = long))
        val pauses = PauseController(RoomPauseRepository(db), clock, scope)
        pauses.begin(PauseChoice.Minutes(15)).join()
        assertEquals(long, db.limitState().load()!!.pausedUntilMs)
        db.limitState().upsert(normalRow.copy(pausedUntilMs = null))
        pauses.begin(PauseChoice.Minutes(14)).join()
        assertNull(db.limitState().load()!!.pausedUntilMs)
        assertTrue(pauses.state.value.failed)
    }

    @Test
    fun anExpiredPauseIsNotActive() = runBlocking {
        db.limitState().upsert(normalRow.copy(pausedUntilMs = noon - 1))
        val pauses = PauseController(RoomPauseRepository(db), clock, scope).also { it.start() }
        withTimeout(5_000) { pauses.state.first { it.activeUntilMs != null } }
        assertNull(pauses.activeUntil())
        assertEquals(noon - 1, pauses.state.value.activeUntilMs)
    }
}
