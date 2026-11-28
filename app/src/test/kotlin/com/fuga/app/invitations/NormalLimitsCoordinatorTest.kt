package com.fuga.app.invitations

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import app.fuga.domain.engine.DefaultInsightEngine
import app.fuga.domain.engine.RuleBasedInsightProvider
import app.fuga.domain.invitation.InvitationPlanner
import app.fuga.domain.limits.LimitsPolicy
import app.fuga.domain.model.DemoLimitsProfile
import app.fuga.domain.model.LimitProfiles
import app.fuga.domain.model.LimitsSettings
import app.fuga.domain.model.SkipReason
import app.fuga.domain.session.SessionSnapshot
import app.fuga.domain.templates.ClasspathTemplateSource
import app.fuga.domain.templates.TemplateCatalog
import app.fuga.domain.templates.TemplateRenderer
import com.fuga.app.data.db.FugaDatabase
import com.fuga.app.data.repo.RoomInvitationRepository
import com.fuga.app.data.repo.RoomLimitStateRepository
import com.fuga.app.monitor.FakeClock
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import java.time.Instant
import java.time.LocalTime

/** Task 8.7: the planner uses the stored NORMAL settings for normal decisions, and the Demo profile whatever is stored. */
@RunWith(AndroidJUnit4::class)
class NormalLimitsCoordinatorTest {
    private val context: Context = ApplicationProvider.getApplicationContext()
    private lateinit var db: FugaDatabase
    private lateinit var invitations: RoomInvitationRepository
    private lateinit var limitStates: RoomLimitStateRepository
    private val noon = Instant.parse("2026-06-01T12:00:00Z").toEpochMilli()
    private val clock = FakeClock(wall = noon)

    // The same shape the container uses: the normal settings are read through a function, one snapshot per decision.
    private var stored = LimitsSettings()
    private val sources = FakeSources(profiles = LimitProfiles(normalSource = { stored }, demo = DemoLimitsProfile()))
    private val publisher = FakePublisher()

    @Before
    fun setUp() {
        db = Room.inMemoryDatabaseBuilder(context, FugaDatabase::class.java).build()
        invitations = RoomInvitationRepository(db)
        limitStates = RoomLimitStateRepository(db)
    }

    @After
    fun tearDown() = db.close()

    private fun coordinator() = InvitationCoordinator(
        InvitationPlanner(DefaultInsightEngine(LimitsPolicy(), RuleBasedInsightProvider(TemplateRenderer(TemplateCatalog(ClasspathTemplateSource()))))),
        invitations, limitStates, sources, publisher, clock,
    )

    private fun session(start: Long, seconds: Long) = SessionSnapshot("app.a", start, seconds * 1_000, inTolerance = false)

    @Test
    fun aStoredCapOfOneBlocksTheSecondInvitationOfTheDay() = runBlocking {
        stored = LimitsSettings(dailyCap = 1)
        val c = coordinator()
        assertTrue(c.onSessionEvaluated(session(1_000, 900)) is CoordinatorResult.Invited)
        assertEquals(CoordinatorResult.Skipped(SkipReason.DAILY_CAP), c.onSessionEvaluated(session(2_000, 900)))
        stored = LimitsSettings(dailyCap = 2) // a changed setting applies from the next decision
        assertTrue(c.onSessionEvaluated(session(3_000, 900)) is CoordinatorResult.Invited)
    }

    @Test
    fun aStoredQuietWindowBlocksInsideAndNotAtItsExcludedEnd() = runBlocking {
        stored = LimitsSettings(quietStart = LocalTime.of(13, 0), quietEnd = LocalTime.of(14, 0))
        val c = coordinator()
        clock.wall = Instant.parse("2026-06-01T13:30:00Z").toEpochMilli()
        assertEquals(CoordinatorResult.Skipped(SkipReason.QUIET_HOURS), c.onSessionEvaluated(session(1_000, 900)))
        clock.wall = Instant.parse("2026-06-01T14:00:00Z").toEpochMilli()
        assertTrue(c.onSessionEvaluated(session(2_000, 900)) is CoordinatorResult.Invited)
        // The old default window no longer applies to the normal profile.
        clock.wall = Instant.parse("2026-06-01T22:30:00Z").toEpochMilli()
        assertTrue(c.onSessionEvaluated(session(3_000, 900)) is CoordinatorResult.Invited)
    }

    @Test
    fun demoDecisionsUseTheDemoProfileWhateverIsStoredForNormalMode() = runBlocking {
        stored = LimitsSettings(dailyCap = 1, quietStart = LocalTime.of(11, 0), quietEnd = LocalTime.of(13, 0)) // noon is quiet here
        sources.demo = true
        val c = coordinator()
        repeat(6) { i -> assertTrue("#${i + 1}", c.onSessionEvaluated(session(1_000L + i, 15)) is CoordinatorResult.Invited) }
        assertEquals(CoordinatorResult.Skipped(SkipReason.DAILY_CAP), c.onSessionEvaluated(session(9_000, 15)))
        sources.demo = false
        assertEquals(CoordinatorResult.Skipped(SkipReason.QUIET_HOURS), c.onSessionEvaluated(session(10_000, 900)))
    }
}
