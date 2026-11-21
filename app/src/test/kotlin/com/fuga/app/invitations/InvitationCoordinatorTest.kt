package com.fuga.app.invitations

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import app.fuga.domain.engine.DefaultInsightEngine
import app.fuga.domain.engine.InsightEngine
import app.fuga.domain.engine.RuleBasedInsightProvider
import app.fuga.domain.invitation.InvitationPlanner
import app.fuga.domain.limits.LimitsPolicy
import app.fuga.domain.model.DecisionInput
import app.fuga.domain.model.IntentionRef
import app.fuga.domain.model.InvitationContent
import app.fuga.domain.model.Language
import app.fuga.domain.model.LimitsSettings
import app.fuga.domain.model.LimitsState
import app.fuga.domain.model.SelectionSource
import app.fuga.domain.model.SkipReason
import app.fuga.domain.model.UserResponse
import app.fuga.domain.observedapps.ObservedApp
import app.fuga.domain.session.SessionSnapshot
import app.fuga.domain.templates.ClasspathTemplateSource
import app.fuga.domain.templates.TemplateCatalog
import app.fuga.domain.templates.TemplateRenderer
import com.fuga.app.data.db.FugaDatabase
import com.fuga.app.data.db.LimitStateEntity
import com.fuga.app.data.repo.DecisionCommit
import com.fuga.app.data.repo.InvitationRepository
import com.fuga.app.data.repo.RoomInvitationRepository
import com.fuga.app.data.repo.RoomLimitStateRepository
import com.fuga.app.monitor.FakeClock
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import java.time.Instant

/** Test double: records the calls it receives and answers with [result]. */
class FakePublisher(var result: PublishResult = PublishResult.Published(100), var throwOnPublish: Boolean = false) : InvitationPublisher {
    val published = ArrayList<Pair<Long, InvitationContent>>()
    var onPublish: suspend (Long) -> Unit = {}

    override suspend fun publish(invitationId: Long, content: InvitationContent): PublishResult {
        published += invitationId to content
        onPublish(invitationId)
        if (throwOnPublish) error("publish failed")
        return result
    }
}

class FakeSources(
    var apps: MutableMap<String, ObservedApp> = mutableMapOf("app.a" to ObservedApp("app.a", "Feed", 15, null)),
    var intentionList: List<IntentionRef> = listOf(IntentionRef(1, "Read ten pages", true), IntentionRef(2, "Take a walk", true)),
    var limits: LimitsSettings = LimitsSettings(),
    var demo: Boolean = false,
    var language: Language = Language.EN,
    /** When set, the limits follow the mode like the app does (normal settings, or the Demo profile in Demo_Mode). */
    var profiles: app.fuga.domain.model.LimitProfiles? = null,
) : EvaluationSources {
    override suspend fun observedApp(appId: String) = apps[appId]
    override suspend fun intentions() = intentionList
    override fun limitsSettings(demo: Boolean) = profiles?.settingsFor(demo) ?: limits
    override fun demoMode() = demo
    override fun language() = language
}

/** The decision core, the real Room stores and fakes for the platform: order, transaction, one per Session, limits, Demo_Mode. */
@RunWith(AndroidJUnit4::class)
class InvitationCoordinatorTest {
    private val context: Context = ApplicationProvider.getApplicationContext()
    private lateinit var db: FugaDatabase
    private lateinit var invitations: RoomInvitationRepository
    private lateinit var limitStates: RoomLimitStateRepository
    private val noon = Instant.parse("2026-06-01T12:00:00Z").toEpochMilli()
    private val clock = FakeClock(wall = noon)
    private val sources = FakeSources()
    private val publisher = FakePublisher()

    @Before
    fun setUp() {
        db = Room.inMemoryDatabaseBuilder(context, FugaDatabase::class.java).build()
        invitations = RoomInvitationRepository(db)
        limitStates = RoomLimitStateRepository(db)
    }

    @After
    fun tearDown() = db.close()

    private fun planner(engine: InsightEngine? = null) = InvitationPlanner(
        engine ?: DefaultInsightEngine(LimitsPolicy(), RuleBasedInsightProvider(TemplateRenderer(TemplateCatalog(ClasspathTemplateSource())))),
    )

    private fun coordinator(
        repo: InvitationRepository = invitations,
        engine: InsightEngine? = null,
        pub: InvitationPublisher = publisher,
    ) = InvitationCoordinator(planner(engine), repo, limitStates, sources, pub, clock)

    private fun session(seconds: Long, app: String = "app.a", start: Long = 1_000) =
        SessionSnapshot(app, start, seconds * 1_000, inTolerance = false)

    private fun at(iso: String) {
        clock.wall = Instant.parse(iso).toEpochMilli()
    }

    private suspend fun records() = invitations.observeAll().first()

    // --- Threshold ---

    @Test
    fun theThresholdTriggersAtExactlyEqualAndNotOneSecondBefore() = runBlocking {
        val c = coordinator()
        assertEquals(CoordinatorResult.NotProlonged, c.onSessionEvaluated(session(899)))
        assertEquals(0, invitations.count())
        // The same Session is still evaluable: NotProlonged consumed nothing.
        val result = c.onSessionEvaluated(session(900))
        assertTrue(result is CoordinatorResult.Invited)
        assertEquals(1, invitations.count())
    }

    @Test
    fun normalModeUsesTheAppMinutesAndDemoModeUses15Seconds() = runBlocking {
        sources.apps["app.a"] = ObservedApp("app.a", "Feed", 20, null)
        val c = coordinator()
        assertEquals(CoordinatorResult.NotProlonged, c.onSessionEvaluated(session(15))) // 15 s means nothing in normal mode
        assertEquals(CoordinatorResult.NotProlonged, c.onSessionEvaluated(session(1_199))) // 20 min minus 1 s
        sources.demo = true
        assertEquals(CoordinatorResult.NotProlonged, c.onSessionEvaluated(session(14)))
        assertTrue(c.onSessionEvaluated(session(15)) is CoordinatorResult.Invited) // Demo: 15 s whatever the app minutes
        assertTrue(records().single().demo)
        // The stored Threshold of the app is untouched by the mode.
        assertEquals(20, sources.apps.getValue("app.a").thresholdMinutes)
    }

    @Test
    fun turningDemoOffRestoresThePersonThreshold() = runBlocking {
        val c = coordinator()
        sources.demo = true
        assertTrue(c.onSessionEvaluated(session(15, start = 1_000)) is CoordinatorResult.Invited)
        sources.demo = false
        assertEquals(CoordinatorResult.NotProlonged, c.onSessionEvaluated(session(15, start = 2_000)))
        assertEquals(CoordinatorResult.NotProlonged, c.onSessionEvaluated(session(899, start = 2_000)))
        assertTrue(c.onSessionEvaluated(session(900, start = 2_000)) is CoordinatorResult.Invited)
        assertEquals(listOf(true, false), records().reversed().map { it.demo })
    }

    @Test
    fun anAppThatIsNoLongerObservedIsIgnored() = runBlocking {
        sources.apps.clear()
        assertEquals(CoordinatorResult.UnknownApp, coordinator().onSessionEvaluated(session(5_000)))
        assertEquals(0, invitations.count())
    }

    // --- one per Session ---

    @Test
    fun repeatedEvaluationOfTheSameOpenSessionCreatesOneRecord() = runBlocking {
        val c = coordinator()
        val first = c.onSessionEvaluated(session(900))
        assertTrue(first is CoordinatorResult.Invited)
        repeat(50) { i ->
            assertEquals(CoordinatorResult.AlreadyEvaluated, c.onSessionEvaluated(session(900L + i)))
        }
        assertEquals(1, invitations.count())
        assertEquals(1, publisher.published.size)
        assertEquals(1, limitStates.load().dailyCount)
    }

    @Test
    fun aRestartedCoordinatorOverTheSameDatabaseCreatesNoSecondRecord() = runBlocking {
        assertTrue(coordinator().onSessionEvaluated(session(900)) is CoordinatorResult.Invited)
        val restarted = coordinator() // new process: empty in-memory set, same Room
        val result = restarted.onSessionEvaluated(session(1_500))
        assertEquals(CoordinatorResult.Skipped(SkipReason.ALREADY_INVITED_IN_SESSION), result)
        assertEquals(1, invitations.count())
        assertEquals(1, publisher.published.size)
        assertEquals(1, limitStates.load().dailyCount) // the duplicate attempt changed no counter
        assertEquals(CoordinatorResult.AlreadyEvaluated, restarted.onSessionEvaluated(session(1_501)))
    }

    @Test
    fun theUniqueIndexRefusesADuplicateEvenIfTheInMemorySetAndTheEngineFlagAreBypassed() = runBlocking {
        val c = coordinator()
        assertTrue(c.onSessionEvaluated(session(900)) is CoordinatorResult.Invited)
        // A repository that hides the existing record from hasSession(): only the unique index can stop the second one.
        val blind = object : InvitationRepository by invitations {
            override suspend fun hasSession(sessionKey: String) = false
        }
        val result = coordinator(repo = blind).onSessionEvaluated(session(900))
        assertEquals(CoordinatorResult.Skipped(SkipReason.ALREADY_INVITED_IN_SESSION), result)
        assertEquals(1, invitations.count())
        assertEquals(1, limitStates.load().dailyCount)
        assertEquals(1, publisher.published.size)
    }

    @Test
    fun aDifferentSessionOfTheSameAppGetsItsOwnEvaluation() = runBlocking {
        val c = coordinator()
        assertTrue(c.onSessionEvaluated(session(900, start = 1_000)) is CoordinatorResult.Invited)
        assertTrue(c.onSessionEvaluated(session(900, start = 99_000)) is CoordinatorResult.Invited)
        assertEquals(2, invitations.count())
    }

    @Test
    fun aSessionInToleranceWithAFrozenDurationAtTheThresholdIsEvaluatedOnceLikeAnyOther() = runBlocking {
        val c = coordinator()
        val frozen = SessionSnapshot("app.a", 1_000, 900_000, inTolerance = true)
        assertTrue(c.onSessionEvaluated(frozen) is CoordinatorResult.Invited)
        assertEquals(CoordinatorResult.AlreadyEvaluated, c.onSessionEvaluated(frozen))
        assertEquals(1, invitations.count())
        assertEquals(CoordinatorResult.NotProlonged, coordinator().onSessionEvaluated(SessionSnapshot("app.a", 5_000, 899_000, true)))
    }

    // --- Intentions ---

    @Test
    fun noActiveIntentionMeansNoInvitationNoRecordAndNoCounter() = runBlocking {
        sources.intentionList = listOf(IntentionRef(1, "Read", false))
        assertEquals(CoordinatorResult.Skipped(SkipReason.NO_ACTIVE_INTENTION), coordinator().onSessionEvaluated(session(900)))
        assertEquals(0, invitations.count())
        assertEquals(LimitsState(), limitStates.load())
        assertTrue(publisher.published.isEmpty())
    }

    @Test
    fun thePreferredIntentionIsUsedWhenActiveAndRotationWhenItIsNot() = runBlocking {
        sources.apps["app.a"] = ObservedApp("app.a", "Feed", 15, preferredIntentionId = 2)
        val c = coordinator()
        c.onSessionEvaluated(session(900, start = 1))
        assertEquals(2L, records().single().offeredIntentionId)
        assertEquals(SelectionSource.PREFERRED, publisher.published.single().second.selectionSource)

        // Preferred archived (the repository clears the association): rotation, not the last offered one.
        sources.apps["app.a"] = ObservedApp("app.a", "Feed", 15, null)
        c.onSessionEvaluated(session(900, start = 2))
        val latest = records().first()
        assertEquals(1L, latest.offeredIntentionId)
        assertEquals(SelectionSource.ROTATION, publisher.published.last().second.selectionSource)
    }

    @Test
    fun withoutAPreferredIntentionRotationNeverRepeatsTheLastOfferedWhileSeveralAreActive() = runBlocking {
        sources.intentionList = listOf(IntentionRef(1, "A", true), IntentionRef(2, "B", true), IntentionRef(3, "C", true))
        sources.limits = LimitsSettings(dailyCap = 6)
        val c = coordinator()
        val offered = (1..6).map { i ->
            c.onSessionEvaluated(session(900, start = i * 1_000L))
            records().first().offeredIntentionId
        }
        assertEquals(listOf(1L, 2L, 3L, 1L, 2L, 3L), offered)
        assertTrue(offered.zipWithNext().all { (a, b) -> a != b })
    }

    @Test
    fun aSingleActiveIntentionIsOfferedEvenIfItWasTheLastOne() = runBlocking {
        sources.intentionList = listOf(IntentionRef(1, "A", true), IntentionRef(2, "B", false))
        val c = coordinator()
        c.onSessionEvaluated(session(900, start = 1))
        c.onSessionEvaluated(session(900, start = 2))
        assertEquals(listOf(1L, 1L), records().map { it.offeredIntentionId })
    }

    @Test
    fun theTextIsInTheSelectedLanguage() = runBlocking {
        sources.language = Language.ES
        coordinator().onSessionEvaluated(session(900))
        assertTrue(publisher.published.single().second.body.contains("Feed"))
        assertTrue(publisher.published.single().second.body.contains("Read ten pages"))
        assertTrue(publisher.published.single().second.body.contains("minutos"))
    }

    // --- limits ---

    @Test
    fun aPauseBlocksAndLeavesNothing() = runBlocking {
        db.limitState().upsert(LimitStateEntity(dailyCount = 0, dailyDateKey = null, consecutiveRejections = 0, rejectionsDateKey = null, pausedUntilMs = noon + 1, lastOfferedIntentionId = null))
        val before = limitStates.load()
        assertEquals(CoordinatorResult.Skipped(SkipReason.PAUSE_ACTIVE), coordinator().onSessionEvaluated(session(900)))
        assertEquals(0, invitations.count())
        assertEquals(before, limitStates.load())
        assertTrue(publisher.published.isEmpty())
    }

    @Test
    fun quietHoursAcrossMidnightBlockBeforeAndAfterMidnightAndEndAtEightExactly() = runBlocking {
        val c = coordinator()
        for ((i, t) in listOf("2026-06-01T22:00:00Z", "2026-06-01T23:59:59Z", "2026-06-02T00:00:00Z", "2026-06-02T07:59:59Z").withIndex()) {
            at(t)
            assertEquals(t, CoordinatorResult.Skipped(SkipReason.QUIET_HOURS), c.onSessionEvaluated(session(900, start = 1L + i)))
        }
        assertEquals(0, invitations.count())
        assertEquals(LimitsState(), limitStates.load())
        at("2026-06-02T08:00:00Z")
        // A Skip closed those Sessions (DD2); a new Session at 08:00 is evaluated.
        assertTrue(c.onSessionEvaluated(session(900, start = 99)) is CoordinatorResult.Invited)
    }

    @Test
    fun theDailyCapBlocksTheFourthInvitationOfTheDay() = runBlocking {
        val c = coordinator()
        repeat(3) { i -> assertTrue(c.onSessionEvaluated(session(900, start = 1L + i)) is CoordinatorResult.Invited) }
        assertEquals(CoordinatorResult.Skipped(SkipReason.DAILY_CAP), c.onSessionEvaluated(session(900, start = 10)))
        assertEquals(3, invitations.count())
        assertEquals(3, limitStates.load().dailyCount) // the Skip did not move the counter
        // The next local day starts again.
        at("2026-06-02T12:00:00Z")
        assertTrue(c.onSessionEvaluated(session(900, start = 20)) is CoordinatorResult.Invited)
    }

    @Test
    fun rejectionSpacingBlocksAfterThreeRejectionsToday() = runBlocking {
        db.limitState().upsert(LimitStateEntity(dailyCount = 0, dailyDateKey = null, consecutiveRejections = 3, rejectionsDateKey = "2026-06-01", pausedUntilMs = null, lastOfferedIntentionId = null))
        assertEquals(CoordinatorResult.Skipped(SkipReason.REJECTION_SPACING), coordinator().onSessionEvaluated(session(900)))
        assertEquals(0, invitations.count())
        // A stale counter (another day) does not block.
        at("2026-06-02T12:00:00Z")
        assertTrue(coordinator().onSessionEvaluated(session(900, start = 5)) is CoordinatorResult.Invited)
    }

    @Test
    fun limitsApplyInOrderPauseThenQuietThenCapThenSpacing() = runBlocking {
        val key = "2026-06-01"
        db.limitState().upsert(LimitStateEntity(dailyCount = 3, dailyDateKey = key, consecutiveRejections = 3, rejectionsDateKey = key, pausedUntilMs = noon + 60_000, lastOfferedIntentionId = null))
        assertEquals(CoordinatorResult.Skipped(SkipReason.PAUSE_ACTIVE), coordinator().onSessionEvaluated(session(900, start = 1)))
        at("2026-06-01T12:02:00Z") // pause over: the cap comes before the spacing
        assertEquals(CoordinatorResult.Skipped(SkipReason.DAILY_CAP), coordinator().onSessionEvaluated(session(900, start = 2)))
        at("2026-06-01T23:00:00Z") // quiet hours come before the cap
        assertEquals(CoordinatorResult.Skipped(SkipReason.QUIET_HOURS), coordinator().onSessionEvaluated(session(900, start = 3)))
        assertEquals(0, invitations.count())
    }

    @Test
    fun aSkipChangesNoCounterAndAnInviteAdvancesTheDailyCountAndLastOffered() = runBlocking {
        val c = coordinator()
        c.onSessionEvaluated(session(900, start = 1))
        val afterInvite = limitStates.load()
        assertEquals(1, afterInvite.dailyCount)
        assertEquals("2026-06-01", afterInvite.dailyDateKey)
        assertEquals(records().single().offeredIntentionId, afterInvite.lastOfferedIntentionId)
        assertEquals(0, afterInvite.consecutiveRejections)
        sources.intentionList = emptyList()
        c.onSessionEvaluated(session(900, start = 2)) // Skip: no active Intention
        assertEquals(afterInvite, limitStates.load())
    }

    // --- transaction and publication ---

    @Test
    fun theRecordAndTheLimitStateAreCommittedBeforePublishing() = runBlocking {
        var seenAtPublish: Triple<Int, Int, Boolean?>? = null
        publisher.onPublish = { id ->
            val record = invitations.byId(id)
            seenAtPublish = Triple(invitations.count(), limitStates.load().dailyCount, record?.response?.let { true })
        }
        coordinator().onSessionEvaluated(session(900))
        assertEquals(Triple(1, 1, null), seenAtPublish) // pending record and advanced counter already exist
    }

    @Test
    fun aFailingWriteLeavesNoRecordAndDoesNotPublishAndTheSessionCanBeRetried() = runBlocking {
        var failing = true
        val flaky = object : InvitationRepository by invitations {
            override suspend fun commitDecision(draft: app.fuga.domain.invitation.InvitationDraft, limitsAfter: LimitsState): DecisionCommit {
                if (failing) error("disk full")
                return invitations.commitDecision(draft, limitsAfter)
            }
        }
        val c = coordinator(repo = flaky)
        assertEquals(CoordinatorResult.StoreFailed, c.onSessionEvaluated(session(900)))
        assertEquals(0, invitations.count())
        assertEquals(LimitsState(), limitStates.load())
        assertTrue(publisher.published.isEmpty())
        failing = false
        assertTrue(c.onSessionEvaluated(session(901)) is CoordinatorResult.Invited) // not marked evaluated: retried
        assertEquals(1, invitations.count())
    }

    @Test
    fun aFailingPublishLeavesThePendingRecordAndNeverRetries() = runBlocking {
        publisher.throwOnPublish = true
        val c = coordinator()
        val result = c.onSessionEvaluated(session(900)) as CoordinatorResult.Invited
        assertEquals(Delivery.PENDING, result.delivery)
        val record = records().single()
        assertNull(record.response)
        assertNull(record.publishedAtMs)
        assertEquals(1, limitStates.load().dailyCount)
        assertEquals(CoordinatorResult.AlreadyEvaluated, c.onSessionEvaluated(session(950)))
        assertEquals(1, publisher.published.size)
    }

    @Test
    fun aPublishedInvitationStoresTheNotificationIdAndStaysPending() = runBlocking {
        publisher.result = PublishResult.Published(4242)
        val result = coordinator().onSessionEvaluated(session(900)) as CoordinatorResult.Invited
        assertEquals(Delivery.PUBLISHED, result.delivery)
        val record = records().single()
        assertEquals(4242, record.notificationId)
        assertEquals(noon, record.publishedAtMs)
        assertNull(record.response)
    }

    @Test
    fun notDeliverableRecordsNotDeliveredWithoutARejectionAndTouchesNoSpacingState() = runBlocking {
        publisher.result = PublishResult.NotDeliverable
        val result = coordinator().onSessionEvaluated(session(900)) as CoordinatorResult.Invited
        assertEquals(Delivery.NOT_DELIVERED, result.delivery)
        val record = records().single()
        assertEquals(UserResponse.NOT_DELIVERED, record.response)
        assertNull(record.publishedAtMs)
        val state = limitStates.load()
        assertEquals(0, state.consecutiveRejections)
        assertNull(state.rejectionsDateKey)
        assertNull(state.pausedUntilMs)
    }

    @Test
    fun theNoOpPublisherRecordsNotDelivered() = runBlocking {
        val c = coordinator(pub = NoOpInvitationPublisher)
        val result = c.onSessionEvaluated(session(900)) as CoordinatorResult.Invited
        assertEquals(Delivery.NOT_DELIVERED, result.delivery)
        assertEquals(UserResponse.NOT_DELIVERED, records().single().response)
    }

    @Test
    fun aProviderFailureLeavesNoRecordAndNoCounter() = runBlocking {
        val broken = object : InsightEngine {
            override fun decide(input: DecisionInput) = error("provider failed")
        }
        val c = coordinator(engine = broken)
        assertEquals(CoordinatorResult.ProviderFailed, c.onSessionEvaluated(session(900)))
        assertEquals(0, invitations.count())
        assertEquals(LimitsState(), limitStates.load())
        assertTrue(publisher.published.isEmpty())
    }

    // --- privacy ---

    @Test
    fun theRecordHoldsReferencesNotTextsAndNoPlainSessionKey() = runBlocking {
        coordinator().onSessionEvaluated(session(900))
        val record = records().single()
        assertFalse(record.sessionKey.contains("app.a"))
        assertFalse(record.toString().contains("app.a"))
        db.openHelper.readableDatabase.query("SELECT * FROM invitation_record").use { c ->
            assertTrue(c.moveToFirst())
            for (i in 0 until c.columnCount) {
                if (c.getType(i) == android.database.Cursor.FIELD_TYPE_STRING) {
                    val value = c.getString(i)
                    assertFalse(c.columnNames[i], value.contains("Read ten pages") || value.contains("Take a walk") || value.contains("Feed"))
                }
            }
        }
    }
}
