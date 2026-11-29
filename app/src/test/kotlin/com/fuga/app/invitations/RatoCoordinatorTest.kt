package com.fuga.app.invitations

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import app.fuga.domain.engine.DefaultInsightEngine
import app.fuga.domain.engine.RuleBasedInsightProvider
import app.fuga.domain.invitation.InvitationPlanner
import app.fuga.domain.limits.LimitsPolicy
import app.fuga.domain.model.SkipReason
import app.fuga.domain.rato.ObserveActiveRato
import app.fuga.domain.rato.RatoStartedBy
import app.fuga.domain.rato.StartRato
import app.fuga.domain.rato.StartRatoRequest
import app.fuga.domain.session.SessionSnapshot
import app.fuga.domain.templates.ClasspathTemplateSource
import app.fuga.domain.templates.TemplateCatalog
import app.fuga.domain.templates.TemplateRenderer
import com.fuga.app.data.db.FugaDatabase
import com.fuga.app.data.repo.RatoRepository
import com.fuga.app.data.repo.RoomInvitationRepository
import com.fuga.app.data.repo.RoomLimitStateRepository
import com.fuga.app.monitor.FakeClock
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
 * Task 20.5 on the app side (D32-N4): the coordinator passes the real Rato state to the planner. Real Room stores, the real
 * Rato repository; only the platform is faked. No Invitation, no record, no counter change while a Rato is active, in the
 * normal profile and in Demo_Mode.
 */
@RunWith(AndroidJUnit4::class)
class RatoCoordinatorTest {
    private val context: Context = ApplicationProvider.getApplicationContext()
    private lateinit var db: FugaDatabase
    private lateinit var invitations: RoomInvitationRepository
    private lateinit var limitStates: RoomLimitStateRepository
    private lateinit var ratos: RatoRepository
    private val noon = Instant.parse("2026-06-01T12:00:00Z").toEpochMilli()
    private val clock = FakeClock(wall = noon)
    private val sources = FakeSources()
    private val publisher = FakePublisher()

    @Before
    fun setUp() {
        db = Room.inMemoryDatabaseBuilder(context, FugaDatabase::class.java).build()
        invitations = RoomInvitationRepository(db)
        limitStates = RoomLimitStateRepository(db)
        ratos = RatoRepository(db)
    }

    @After
    fun tearDown() = db.close()

    private fun coordinator() = InvitationCoordinator(
        InvitationPlanner(
            DefaultInsightEngine(LimitsPolicy(), RuleBasedInsightProvider(TemplateRenderer(TemplateCatalog(ClasspathTemplateSource())))),
        ),
        invitations, limitStates, sources, publisher, clock,
        ratoActive = { ObserveActiveRato(ratos, clock).current() != null },
    )

    private fun session(seconds: Long, start: Long = 1_000) = SessionSnapshot("app.a", start, seconds * 1_000, inTolerance = false)

    private suspend fun startRato() {
        StartRato(ratos, clock)(StartRatoRequest(RatoStartedBy.MANUAL, 1, "Read ten pages"))
    }

    @Test
    fun anActiveRatoSuspendsTheInvitationAndWritesNothing() = runBlocking {
        val c = coordinator()
        startRato()
        assertEquals(CoordinatorResult.Skipped(SkipReason.RATO_ACTIVE), c.onSessionEvaluated(session(900)))
        assertEquals(0, invitations.count())
        assertNull(limitStates.load(demo = false).dailyDateKey)
        assertEquals(0, limitStates.load(demo = false).dailyCount)
        assertTrue(publisher.published.isEmpty())
    }

    @Test
    fun theSuspensionAlsoAppliesInDemoMode() = runBlocking {
        sources.demo = true
        startRato()
        assertEquals(CoordinatorResult.Skipped(SkipReason.RATO_ACTIVE), coordinator().onSessionEvaluated(session(15)))
        assertEquals(0, invitations.count())
        assertEquals(0, limitStates.load(demo = true).dailyCount)
    }

    @Test
    fun theSkipDoesNotMarkTheSessionSoItCanInviteOnceAfterTheRatoEnds() = runBlocking {
        val c = coordinator()
        startRato()
        assertEquals(CoordinatorResult.Skipped(SkipReason.RATO_ACTIVE), c.onSessionEvaluated(session(900)))
        assertEquals(CoordinatorResult.Skipped(SkipReason.RATO_ACTIVE), c.onSessionEvaluated(session(960)))
        ratos.endActive(app.fuga.domain.rato.RatoEndedBy.MANUAL, clock.nowWallMs())
        assertTrue(c.onSessionEvaluated(session(1_020)) is CoordinatorResult.Invited)
        assertEquals(1, invitations.count())
        assertEquals(CoordinatorResult.AlreadyEvaluated, c.onSessionEvaluated(session(1_080)))
    }

    @Test
    fun aForgottenRatoStopsSuspendingAfterTwelveHours() = runBlocking {
        val c = coordinator()
        startRato()
        clock.wall = noon + 12 * 3_600_000L - 1
        assertEquals(CoordinatorResult.Skipped(SkipReason.RATO_ACTIVE), c.onSessionEvaluated(session(900)))
        clock.wall = noon + 12 * 3_600_000L
        // The 12-hour close runs when the app reads the Rato: the Invitation is possible again (the quiet-hours check is on UTC 00:00).
        val result = c.onSessionEvaluated(session(900))
        assertTrue(result.toString(), result is CoordinatorResult.Skipped && result.reason != SkipReason.RATO_ACTIVE || result is CoordinatorResult.Invited)
        assertNull(ratos.active())
    }

    @Test
    fun withoutARatoNothingChanges() = runBlocking {
        assertTrue(coordinator().onSessionEvaluated(session(900)) is CoordinatorResult.Invited)
        assertEquals(1, invitations.count())
    }
}
