package com.fuga.app.invitations

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import app.fuga.domain.engine.DefaultInsightEngine
import app.fuga.domain.engine.RuleBasedInsightProvider
import app.fuga.domain.invitation.InvitationNotificationIds
import app.fuga.domain.invitation.InvitationPlanner
import app.fuga.domain.limits.LimitsPolicy
import app.fuga.domain.model.LimitsState
import app.fuga.domain.model.UserResponse
import app.fuga.domain.session.SessionSnapshot
import app.fuga.domain.templates.ClasspathTemplateSource
import app.fuga.domain.templates.TemplateCatalog
import app.fuga.domain.templates.TemplateRenderer
import com.fuga.app.data.db.FugaDatabase
import com.fuga.app.data.db.LimitStateEntity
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

/** The coordinator with the REAL publisher over a fake notification system: one notification per Session, not delivered, timing. */
@RunWith(AndroidJUnit4::class)
class InvitationFlowTest {
    private val context: Context = ApplicationProvider.getApplicationContext()
    private lateinit var db: FugaDatabase
    private lateinit var repo: RoomInvitationRepository
    private lateinit var limitStates: RoomLimitStateRepository
    private val system = FakeNotificationSystem()
    private val noon = Instant.parse("2026-06-01T12:00:00Z").toEpochMilli()
    private val clock = FakeClock(wall = noon)
    private val sources = FakeSources()
    private lateinit var coordinator: InvitationCoordinator

    @Before
    fun setUp() {
        db = Room.inMemoryDatabaseBuilder(context, FugaDatabase::class.java).build()
        repo = RoomInvitationRepository(db)
        limitStates = RoomLimitStateRepository(db)
        val engine = DefaultInsightEngine(LimitsPolicy(), RuleBasedInsightProvider(TemplateRenderer(TemplateCatalog(ClasspathTemplateSource()))))
        coordinator = InvitationCoordinator(
            InvitationPlanner(engine), repo, limitStates, sources,
            AndroidInvitationPublisher(context, system, 30 * 60_000L), clock,
        )
    }

    @After
    fun tearDown() = db.close()

    private fun session(seconds: Long, start: Long = 1_000) = SessionSnapshot("app.a", start, seconds * 1_000, inTolerance = false)

    @Test
    fun theLoopEvaluatingTheSameSessionRepeatedlyPostsExactlyOneNotification() = runBlocking {
        assertTrue(coordinator.onSessionEvaluated(session(900)) is CoordinatorResult.Invited)
        repeat(60) { assertEquals(CoordinatorResult.AlreadyEvaluated, coordinator.onSessionEvaluated(session(900L + it + 1))) }
        assertEquals(1, system.notified.size)
        assertEquals(1, repo.count())
        val record = repo.observeAll().first().single()
        assertEquals(InvitationNotificationIds.of(record.id), record.notificationId)
        assertEquals(system.notified.single().first, record.notificationId)
        assertEquals(noon, record.publishedAtMs)
        assertNull(record.response)
    }

    @Test
    fun aNewProcessOverTheSameDatabaseDoesNotPostASecondNotification() = runBlocking {
        coordinator.onSessionEvaluated(session(900))
        val engine = DefaultInsightEngine(LimitsPolicy(), RuleBasedInsightProvider(TemplateRenderer(TemplateCatalog(ClasspathTemplateSource()))))
        val restarted = InvitationCoordinator(InvitationPlanner(engine), repo, limitStates, sources, AndroidInvitationPublisher(context, system, 1_000), clock)
        restarted.onSessionEvaluated(session(1_500))
        assertEquals(1, system.notified.size)
    }

    @Test
    fun notificationsOffRecordsNotDeliveredPostsNothingAndTouchesNeitherTheRejectionCounterNorThePause() = runBlocking {
        db.limitState().upsert(LimitStateEntity(dailyCount = 0, dailyDateKey = null, consecutiveRejections = 2, rejectionsDateKey = "2026-06-01", pausedUntilMs = null, lastOfferedIntentionId = null))
        system.enabled = false
        val result = coordinator.onSessionEvaluated(session(900))
        assertEquals(CoordinatorResult.Invited(1, Delivery.NOT_DELIVERED), result)
        assertTrue(system.notified.isEmpty())
        val record = repo.byId(1)!!
        assertEquals(UserResponse.NOT_DELIVERED, record.response)
        assertNull(record.publishedAtMs)
        assertNull(record.notificationId)
        val state = limitStates.load()
        assertEquals(2, state.consecutiveRejections) // not a Rejection, and no reset
        assertNull(state.pausedUntilMs)
        assertEquals(1, state.dailyCount) // the decision was made, so the daily count advanced
    }

    @Test
    fun aChannelTheSystemSettingsTurnedOffAlsoRecordsNotDelivered() = runBlocking {
        system.userImportance = android.app.NotificationManager.IMPORTANCE_NONE
        coordinator.onSessionEvaluated(session(900))
        assertEquals(UserResponse.NOT_DELIVERED, repo.byId(1)!!.response)
        assertTrue(system.notified.isEmpty())
        assertEquals(LimitsState(dailyCount = 1, dailyDateKey = "2026-06-01", lastOfferedIntentionId = 1), limitStates.load())
    }

    @Test
    fun theSessionStartIsStoredSoThePublicationDelayCanBeComputedOffline() = runBlocking {
        // Demo_Mode: Threshold 15 s. The Session started 16.25 s before noon; the Threshold is reached 1.25 s before the publication.
        sources.demo = true
        val start = noon - 16_250
        coordinator.onSessionEvaluated(session(15, start = start))
        val record = repo.byId(1)!!
        assertEquals(start, record.sessionStartedAtMs)
        assertEquals(noon, record.publishedAtMs)
        assertEquals(1_250L, publicationDelayMs(record, thresholdSeconds = 15))
    }

    @Test
    fun theDelayIsNullWithoutTheStartOrWithoutPublication() = runBlocking {
        system.enabled = false
        coordinator.onSessionEvaluated(session(900))
        assertNull(publicationDelayMs(repo.byId(1)!!, 900)) // never published
        val legacy = repo.byId(1)!!.copy(sessionStartedAtMs = null, publishedAtMs = 5)
        assertNull(publicationDelayMs(legacy, 900))
    }
}
