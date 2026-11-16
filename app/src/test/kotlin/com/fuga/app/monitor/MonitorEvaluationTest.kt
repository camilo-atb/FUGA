package com.fuga.app.monitor

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import app.fuga.domain.engine.DefaultInsightEngine
import app.fuga.domain.engine.RuleBasedInsightProvider
import app.fuga.domain.invitation.InvitationPlanner
import app.fuga.domain.limits.LimitsPolicy
import app.fuga.domain.model.PollingConfig
import app.fuga.domain.model.SessionPolicy
import app.fuga.domain.observedapps.ObservedApp
import app.fuga.domain.session.CursorState
import app.fuga.domain.session.SessionSnapshot
import app.fuga.domain.session.SessionTracker
import app.fuga.domain.session.TickScheduler
import app.fuga.domain.templates.ClasspathTemplateSource
import app.fuga.domain.templates.TemplateCatalog
import app.fuga.domain.templates.TemplateRenderer
import com.fuga.app.data.db.FugaDatabase
import com.fuga.app.data.repo.RoomInvitationRepository
import com.fuga.app.data.repo.RoomLimitStateRepository
import com.fuga.app.invitations.FakePublisher
import com.fuga.app.invitations.FakeSources
import com.fuga.app.invitations.InvitationCoordinator
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import java.time.Instant

/**
 * The loop wired to the coordinator over a real in-memory Room (task 8.8): repeated ticks, tolerance, a restart and the
 * polling interval of each mode. Time is fake; the platform is the fake of [MonitorFakes].
 */
@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(AndroidJUnit4::class)
class MonitorEvaluationTest {
    private val context: Context = ApplicationProvider.getApplicationContext()
    private lateinit var db: FugaDatabase
    private val a = "app.a"
    private val base = Instant.parse("2026-06-01T12:00:00Z").toEpochMilli()

    private val source = FakeUsageSource()
    private val clock = FakeClock(wall = base)
    private val store = MemoryCheckpointStore(MonitorCheckpoint(CursorState(0), SessionTracker().initialState(), null))
    private val heartbeat = CheckpointHeartbeatStore()
    private val sources = FakeSources(apps = mutableMapOf(a to ObservedApp(a, "Feed", 15, null)))
    private val publisher = FakePublisher()

    @Before
    fun setUp() {
        db = Room.inMemoryDatabaseBuilder(context, FugaDatabase::class.java).build()
    }

    @After
    fun tearDown() = db.close()

    private fun coordinator() = InvitationCoordinator(
        InvitationPlanner(DefaultInsightEngine(LimitsPolicy(), RuleBasedInsightProvider(TemplateRenderer(TemplateCatalog(ClasspathTemplateSource()))))),
        RoomInvitationRepository(db), RoomLimitStateRepository(db), sources, publisher, clock,
    )

    private fun loop(
        evaluator: SessionEvaluator? = coordinator(),
        scheduler: TickScheduler = TickScheduler(PollingConfig.provisionalNormal()),
        provider: (() -> TickScheduler)? = null,
    ) = MonitorLoop(
        source, clock, store, heartbeat,
        observedApps = { setOf(a) },
        usagePermission = { true },
        tracker = SessionTracker(SessionPolicy(30_000)),
        scheduler = scheduler,
        evaluator = evaluator,
        schedulerProvider = provider,
    )

    private suspend fun MonitorLoop.tickAt(now: Long) {
        clock.wall = now
        tick()
    }

    private suspend fun records() = RoomInvitationRepository(db).count()

    @Test
    fun theLoopEvaluatesWhenTheOpenSessionReachesTheThresholdAndOnlyOnce() = runBlocking {
        val l = loop()
        // Threshold 15 min = 900 s. The Session started 899 s before the first tick: not yet.
        source.events += resumed(base - 899_000, a)
        l.tickAt(base)
        assertEquals(0, records())
        l.tickAt(base + 1_000) // exactly 900 s
        assertEquals(1, records())
        // Repeated polling of the same open Session (10 s apart, then 1 s apart) creates nothing more.
        for (i in 2..60) l.tickAt(base + i * 1_000L)
        assertEquals(1, records())
        assertEquals(1, publisher.published.size)
    }

    @Test
    fun demoModeEvaluatesAt15SecondsWithoutChangingTheStoredThreshold() = runBlocking {
        sources.demo = true
        val l = loop()
        source.events += resumed(base, a)
        l.tickAt(base + 14_000)
        assertEquals(0, records())
        l.tickAt(base + 15_000)
        assertEquals(1, records())
        assertEquals(15, sources.apps.getValue(a).thresholdMinutes)
    }

    @Test
    fun aSessionInToleranceWhoseFrozenDurationReachedTheThresholdIsEvaluatedOnce() = runBlocking {
        sources.demo = true
        val l = loop()
        // Open at base, leave at base+20 s: both events arrive in one batch, so the Threshold is first seen after the leave.
        source.events += resumed(base, a)
        source.events += paused(base + 20_000, a)
        l.tickAt(base + 22_000)
        assertTrue(l.openSessions.value.single().inTolerance)
        assertEquals(20, l.openSessions.value.single().durationSeconds)
        assertEquals(1, records())
        l.tickAt(base + 25_000)
        assertEquals(1, records())
    }

    @Test
    fun aSessionInToleranceBelowTheThresholdIsNotEvaluated() = runBlocking {
        sources.demo = true
        val l = loop()
        source.events += resumed(base, a)
        source.events += paused(base + 10_000, a)
        l.tickAt(base + 12_000)
        assertEquals(0, records())
        // Back inside the tolerance, the same Session continues and reaches the Threshold later.
        source.events += resumed(base + 20_000, a)
        l.tickAt(base + 25_000)
        assertEquals(1, records())
    }

    @Test
    fun aRestartedLoopAndCoordinatorOverTheSameStoresCreateNoSecondRecord() = runBlocking {
        sources.demo = true
        source.events += resumed(base, a)
        loop().tickAt(base + 16_000)
        assertEquals(1, records())
        val restarted = loop(evaluator = coordinator()) // a new process: new loop, new coordinator, same checkpoint and Room
        for (i in 17..30) restarted.tickAt(base + i * 1_000L)
        assertEquals(1, records())
        assertEquals(1, publisher.published.size)
    }

    @Test
    fun anEvaluatorFailureDoesNotFailTheTick() = runBlocking {
        val l = loop(evaluator = SessionEvaluator { error("boom") })
        source.events += resumed(base, a)
        clock.wall = base + 5_000
        assertEquals(TickOutcome.COMMITTED, l.tick())
        assertEquals(base + 5_000, heartbeat.read())
    }

    @Test
    fun theEvaluatorReceivesEveryOpenSessionAfterTheCommittedTick() = runBlocking {
        val seen = ArrayList<SessionSnapshot>()
        val l = loop(evaluator = SessionEvaluator { seen += it })
        source.events += resumed(base, a)
        l.tickAt(base + 3_000)
        l.tickAt(base + 4_000)
        assertEquals(listOf(3L, 4L), seen.map { it.durationSeconds })
    }

    // --- polling interval per mode ---

    @Test
    fun theIntervalIs10SecondsNormallyAnd1SecondInDemoModeAndATogglingTakesEffectOnTheNextWait() = runTest {
        var demo = false
        val normal = TickScheduler(PollingConfig.provisionalNormal())
        val demoScheduler = TickScheduler(PollingConfig.provisionalDemo())
        val l = loop(evaluator = null, provider = { if (demo) demoScheduler else normal })
        val job = launch { l.run() }
        runCurrent()
        assertEquals(1, source.queries) // the first tick runs at once
        advanceTimeBy(9_999)
        assertEquals(1, source.queries)
        advanceTimeBy(2)
        assertEquals(2, source.queries) // 10 s later in normal mode
        demo = true // read at the end of the next tick
        advanceTimeBy(10_000)
        assertEquals(3, source.queries)
        advanceTimeBy(1_001) // now 1 s waits
        assertEquals(4, source.queries)
        advanceTimeBy(3_000)
        assertEquals(7, source.queries)
        job.cancel()
    }
}
