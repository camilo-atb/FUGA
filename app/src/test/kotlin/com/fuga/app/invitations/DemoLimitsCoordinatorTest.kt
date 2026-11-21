package com.fuga.app.invitations

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import app.fuga.domain.engine.DefaultInsightEngine
import app.fuga.domain.engine.RuleBasedInsightProvider
import app.fuga.domain.invitation.InvitationPlanner
import app.fuga.domain.limits.LimitsPolicy
import app.fuga.domain.model.LimitProfiles
import app.fuga.domain.model.LimitsState
import app.fuga.domain.model.SkipReason
import app.fuga.domain.model.UserResponse
import app.fuga.domain.session.SessionSnapshot
import app.fuga.domain.templates.ClasspathTemplateSource
import app.fuga.domain.templates.TemplateCatalog
import app.fuga.domain.templates.TemplateRenderer
import com.fuga.app.data.db.FugaDatabase
import com.fuga.app.data.repo.RoomInvitationRepository
import com.fuga.app.data.repo.RoomLimitStateRepository
import com.fuga.app.monitor.FakeClock
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import java.time.Instant

/**
 * The coordinator with the real stores and the Demo limits profile (owner approval 21 Nov 2026): the Demo cap, the Demo quiet
 * window, the separate Demo counters, and a response that follows the record's mode.
 */
@RunWith(AndroidJUnit4::class)
class DemoLimitsCoordinatorTest {
    private val context: Context = ApplicationProvider.getApplicationContext()
    private lateinit var db: FugaDatabase
    private lateinit var invitations: RoomInvitationRepository
    private lateinit var limitStates: RoomLimitStateRepository
    private val noon = Instant.parse("2026-06-01T12:00:00Z").toEpochMilli()
    private val clock = FakeClock(wall = noon)
    private val sources = FakeSources(profiles = LimitProfiles())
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

    // Demo sessions need 15 s, normal sessions 15 minutes (the app's Threshold is 15 minutes).
    private fun session(start: Long, seconds: Long) = SessionSnapshot("app.a", start, seconds * 1_000, inTolerance = false)

    private fun at(iso: String) {
        clock.wall = Instant.parse(iso).toEpochMilli()
    }

    @Test
    fun theSixthDemoInvitationIsPublishedAndTheSeventhIsBlockedByTheDemoCap() = runBlocking {
        sources.demo = true
        val c = coordinator()
        repeat(6) { i -> assertTrue("#${i + 1}", c.onSessionEvaluated(session(1_000L + i, 15)) is CoordinatorResult.Invited) }
        assertEquals(CoordinatorResult.Skipped(SkipReason.DAILY_CAP), c.onSessionEvaluated(session(9_000, 15)))
        assertEquals(6, limitStates.load(demo = true).dailyCount)
        assertEquals(LimitsState(), limitStates.load(demo = false)) // the normal counters never moved
        assertNull(db.limitState().load())
        assertEquals(6, invitations.count())
        assertTrue(invitations.observeAll().first().all { it.demo })
    }

    @Test
    fun theNormalCapStaysThreeAndTheDemoCounterDoesNotCountAgainstIt() = runBlocking {
        val c = coordinator()
        sources.demo = true
        repeat(2) { i -> assertTrue(c.onSessionEvaluated(session(1_000L + i, 15)) is CoordinatorResult.Invited) }
        sources.demo = false
        repeat(3) { i -> assertTrue(c.onSessionEvaluated(session(2_000L + i, 900)) is CoordinatorResult.Invited) }
        assertEquals(CoordinatorResult.Skipped(SkipReason.DAILY_CAP), c.onSessionEvaluated(session(3_000, 900)))
        assertEquals(3, limitStates.load(demo = false).dailyCount)
        assertEquals(2, limitStates.load(demo = true).dailyCount) // both states kept while toggling
        sources.demo = true
        assertTrue(c.onSessionEvaluated(session(4_000, 15)) is CoordinatorResult.Invited) // the Demo state still has room
        assertEquals(3, limitStates.load(demo = true).dailyCount)
        assertEquals(3, limitStates.load(demo = false).dailyCount)
    }

    @Test
    fun theQuietWindowOfEachModeApplies() = runBlocking {
        val c = coordinator()
        at("2026-06-01T22:30:00Z") // quiet in normal mode, free in Demo_Mode
        sources.demo = false
        assertEquals(CoordinatorResult.Skipped(SkipReason.QUIET_HOURS), c.onSessionEvaluated(session(1_000, 900)))
        sources.demo = true
        assertTrue(c.onSessionEvaluated(session(2_000, 15)) is CoordinatorResult.Invited)
        at("2026-06-02T04:00:00Z") // the Demo window starts exactly at 04:00 (included)
        assertEquals(CoordinatorResult.Skipped(SkipReason.QUIET_HOURS), c.onSessionEvaluated(session(3_000, 15)))
        at("2026-06-02T05:00:00Z") // and ends exactly at 05:00 (excluded)
        assertTrue(c.onSessionEvaluated(session(4_000, 15)) is CoordinatorResult.Invited)
    }

    @Test
    fun laterAndRejectionsOfADemoInvitationStayInTheDemoState() = runBlocking {
        sources.demo = true
        val c = coordinator()
        val first = (c.onSessionEvaluated(session(1_000, 15)) as CoordinatorResult.Invited).recordId
        val responder = InvitationResponder(invitations, clock, FakeNotificationControl())
        responder.respond(first, UserResponse.LATER)
        assertEquals(noon + 60 * 60_000L, limitStates.load(demo = true).pausedUntilMs)
        assertEquals(LimitsState(), limitStates.load(demo = false))
        // The mode is switched off: the Demo record's response still belongs to the Demo state, and normal mode is not paused.
        sources.demo = false
        assertTrue(c.onSessionEvaluated(session(2_000, 900)) is CoordinatorResult.Invited)
        val normalId = (invitations.observeAll().first().first { !it.demo }).id
        responder.respond(normalId, UserResponse.NOT_NOW)
        assertEquals(1, limitStates.load(demo = false).consecutiveRejections)
        assertEquals(0, limitStates.load(demo = true).consecutiveRejections)
        assertNull(limitStates.load(demo = false).pausedUntilMs)
    }

    @Test
    fun threeRejectionsInDemoModeSpaceOnlyDemoInvitations() = runBlocking {
        sources.demo = true
        val c = coordinator()
        val responder = InvitationResponder(invitations, clock, FakeNotificationControl())
        repeat(3) { i ->
            val id = (c.onSessionEvaluated(session(1_000L + i, 15)) as CoordinatorResult.Invited).recordId
            responder.respond(id, UserResponse.NOT_NOW)
        }
        assertEquals(3, limitStates.load(demo = true).consecutiveRejections)
        assertEquals(CoordinatorResult.Skipped(SkipReason.REJECTION_SPACING), c.onSessionEvaluated(session(5_000, 15)))
        sources.demo = false
        assertTrue(c.onSessionEvaluated(session(6_000, 900)) is CoordinatorResult.Invited)
        assertEquals(0, limitStates.load(demo = false).consecutiveRejections)
    }
}
