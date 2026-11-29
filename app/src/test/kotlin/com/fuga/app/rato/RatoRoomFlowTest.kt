package com.fuga.app.rato

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import app.fuga.domain.engine.DefaultInsightEngine
import app.fuga.domain.engine.RuleBasedInsightProvider
import app.fuga.domain.history.HistoryEntry
import app.fuga.domain.history.HistoryRatoTime
import app.fuga.domain.history.RetentionPolicy
import app.fuga.domain.invitation.InvitationPlanner
import app.fuga.domain.limits.LimitsPolicy
import app.fuga.domain.model.SkipReason
import app.fuga.domain.nfc.ArrivalDebounce
import app.fuga.domain.nfc.NfcTokenCodec
import app.fuga.domain.nfc.SpaceRegistration
import app.fuga.domain.rato.ObserveActiveRato
import app.fuga.domain.rato.RatoDisplay
import app.fuga.domain.rato.RatoEndedBy
import app.fuga.domain.session.SessionSnapshot
import app.fuga.domain.spaces.SpaceRules
import app.fuga.domain.templates.ClasspathTemplateSource
import app.fuga.domain.templates.TemplateCatalog
import app.fuga.domain.templates.TemplateRenderer
import com.fuga.app.data.db.FugaDatabase
import com.fuga.app.data.repo.RatoRepository
import com.fuga.app.data.repo.RoomArrivalRepository
import com.fuga.app.data.repo.RoomHistoryRepository
import com.fuga.app.data.repo.RoomIntentionRepository
import com.fuga.app.data.repo.RoomInvitationRepository
import com.fuga.app.data.repo.RoomLimitStateRepository
import com.fuga.app.data.repo.RoomSpaceRepository
import com.fuga.app.invitations.CoordinatorResult
import com.fuga.app.invitations.FakePublisher
import com.fuga.app.invitations.FakeSources
import com.fuga.app.invitations.InvitationCoordinator
import com.fuga.app.platform.nfc.ExistingTag
import com.fuga.app.platform.nfc.NfcAvailability
import com.fuga.app.spaces.ArrivalFeedback
import com.fuga.app.spaces.ArrivalRecorder
import com.fuga.app.spaces.CountingBytes
import com.fuga.app.spaces.FakeClock
import com.fuga.app.spaces.FakeNfcSpaceManager
import com.fuga.app.spaces.FakeTagIo
import com.fuga.app.spaces.SpacesController
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import java.time.Duration

/**
 * The whole Rato chain on a real in-memory Room database (task 20.10): tag, Arrival, offer, start, Invitation suspended, end by
 * the same tag, History row with the time, the process-restart case, a Rato whose Arrival was removed, the 12-hour close. Only
 * the platform is faked (NFC reader, clock, haptics). Nothing here touches a device.
 */
@RunWith(AndroidJUnit4::class)
class RatoRoomFlowTest {
    private val context: Context = ApplicationProvider.getApplicationContext()
    private val scope = CoroutineScope(Dispatchers.Unconfined)
    private lateinit var db: FugaDatabase
    private lateinit var store: RatoRepository
    private lateinit var intentions: RoomIntentionRepository
    private lateinit var spaces: RoomSpaceRepository
    private lateinit var rato: RatoController
    private lateinit var controller: SpacesController
    private lateinit var history: RoomHistoryRepository
    private val nfc = FakeNfcSpaceManager(NfcAvailability.Available)
    private val tagIo = FakeTagIo()
    private val clock = FakeClock(elapsed = 10_000, wall = 1_800_000_000_000L)
    private val codec = NfcTokenCodec()
    private val deskValue = ByteArray(16) { (it + 40).toByte() }
    private var demo = false
    private val minute = 60_000L
    private val hour = 60 * minute

    @Before
    fun setUp() {
        db = Room.inMemoryDatabaseBuilder(context, FugaDatabase::class.java).allowMainThreadQueries().build()
        store = RatoRepository(db)
        intentions = RoomIntentionRepository(db, scope)
        spaces = RoomSpaceRepository(db, SpaceRules())
        history = RoomHistoryRepository(db, RetentionPolicy(90), listCap = 1_000)
        runBlocking { intentions.create("Read ten pages") }
        runBlocking { spaces.register("Desk", codec.hash(deskValue), intentions.observeAll().first().first().id) }
        rato = RatoController(store, intentions, spaces, clock, { demo }, scope, noticeMs = 60_000)
        val recorder = ArrivalRecorder(RoomArrivalRepository(db), clock, { demo }, ArrivalDebounce(5_000), rato)
        val rules = SpaceRules()
        controller = SpacesController(
            spaces, intentions, nfc, scope, SpaceRegistration(clock, Duration.ofSeconds(30), NfcTokenCodec(CountingBytes()), rules),
            tagIo, recorder, rules, io = Dispatchers.Unconfined, arrivalNoticeMs = 60_000, feedback = ArrivalFeedback.None, rato = rato,
        )
        controller.load()
        controller.onScreenShown()
    }

    @After
    fun tearDown() {
        scope.cancel()
        db.close()
    }

    /** Room answers on its own threads, so the effects of a touch are awaited, never assumed. */
    private fun await(what: String, condition: () -> Boolean) {
        val deadline = System.currentTimeMillis() + 5_000
        while (!condition()) {
            check(System.currentTimeMillis() < deadline) { "timed out waiting for $what" }
            Thread.sleep(10)
        }
    }

    private fun activeRato() = runBlocking { store.active() }

    private fun touch(until: () -> Boolean) {
        tagIo.existing = ExistingTag.Fuga(deskValue.copyOf())
        nfc.deliver()
        await("the touch to be processed", until)
    }

    private fun touchForOffer() = touch { controller.state.value.ratoOffer != null }

    private fun accept() {
        controller.acceptRatoOffer()
        await("the Rato to start") { activeRato() != null }
    }

    private fun pass(ms: Long) {
        clock.elapsed += ms
        clock.wall += ms
    }

    private fun rows(): List<HistoryEntry> = runBlocking { history.observeEntries().first() }

    @Test
    fun tagOfferStartEndByTheSameTagAndTheHistoryRowGainsTheTime() {
        touchForOffer()
        accept()
        val active = activeRato()!!
        assertEquals("Read ten pages", active.intentionTextSnapshot)
        assertEquals("Desk", active.spaceNameSnapshot)
        assertNotNull(active.arrivalId)
        assertEquals(1, rows().size) // the Arrival row, no second row for an active Rato
        assertNull((rows().single() as HistoryEntry.Arrival).rato)

        pass(42 * minute)
        touch { activeRato() == null } // the same tag ends it
        assertNull(activeRato())
        val list = rows()
        assertEquals(1, list.size) // no new Arrival and no second row
        val row = list.single() as HistoryEntry.Arrival
        assertEquals(HistoryRatoTime.Closed(RatoDisplay.Minutes(42)), row.rato)
        assertEquals(RatoEndedBy.NFC, runBlocking { db.ratos().byId(active.id) }!!.endedBy.let { RatoEndedBy.valueOf(it!!) })
    }

    @Test
    fun anActiveRatoSuspendsTheInvitationThroughTheRealWiringAndEndingRestoresIt() = runBlocking {
        val invitations = RoomInvitationRepository(db)
        val limits = RoomLimitStateRepository(db)
        val coordinator = InvitationCoordinator(
            InvitationPlanner(DefaultInsightEngine(LimitsPolicy(), RuleBasedInsightProvider(TemplateRenderer(TemplateCatalog(ClasspathTemplateSource()))))),
            invitations, limits, FakeSources(), FakePublisher(), com.fuga.app.monitor.FakeClock(wall = clock.wall),
            // The same expression the container injects (AppContainer.invitationCoordinator).
            ratoActive = { ObserveActiveRato(store, clock).current() != null },
        )
        fun session() = SessionSnapshot("app.a", 1_000, 900_000, inTolerance = false)
        touchForOffer()
        accept()
        assertEquals(CoordinatorResult.Skipped(SkipReason.RATO_ACTIVE), coordinator.onSessionEvaluated(session()))
        assertEquals(0, invitations.count())
        rato.endManual()
        assertFalse(coordinator.onSessionEvaluated(session()) == CoordinatorResult.Skipped(SkipReason.RATO_ACTIVE))
    }

    @Test
    fun aNewControllerAfterAProcessDeathSeesTheSameActiveRatoAndCanEndIt() = runBlocking {
        touchForOffer()
        accept()
        pass(10 * minute)
        val reborn = RatoController(RatoRepository(db), intentions, spaces, clock, { demo }, scope)
        assertNull(reborn.active.value)
        reborn.refresh()
        assertEquals(10 * 60L, ObserveActiveRato(store, clock).current()!!.let { (clock.wall - it.startedAtMs) / 1000 })
        val ended = reborn.endManual()!!
        assertEquals(10 * 60L, ended.durationSeconds)
        assertEquals(RatoEndedBy.MANUAL, ended.endedBy)
    }

    @Test
    fun aManualRatoNeedsNoTagAndShowsAsItsOwnRow() = runBlocking {
        assertTrue(rato.startManual() is RatoStartResult.Started)
        pass(15 * minute)
        rato.endManual()
        val row = rows().single() as HistoryEntry.RatoEntry
        assertEquals("Read ten pages", row.intentionText)
        assertNull(row.spaceName)
        assertEquals(HistoryRatoTime.Closed(RatoDisplay.Minutes(15)), row.time)
    }

    @Test
    fun theTwelveHourCloseIsUnfinishedInTheHistoryAndNeverTwelveHoursSpent() = runBlocking {
        touchForOffer()
        accept()
        pass(13 * hour)
        rato.refresh() // evaluated when the app opens
        assertNull(rato.active.value)
        assertEquals(HistoryRatoTime.Unfinished, (rows().single() as HistoryEntry.Arrival).rato)
        assertNull(store.active())
    }

    @Test
    fun aRatoWhoseArrivalWasRemovedByTheRetentionIsItsOwnRowWithTheSpaceName() = runBlocking {
        touchForOffer()
        accept()
        pass(5 * minute)
        rato.endManual()
        db.arrivals().deleteAll()
        val row = rows().single() as HistoryEntry.RatoEntry
        assertEquals("Desk", row.spaceName)
    }

    @Test
    fun deletingTheHistoryRemovesClosedRatosAndNeverTheActiveOne() = runBlocking {
        rato.startManual()
        pass(minute)
        rato.endManual()
        rato.startManual()
        history.deleteAll()
        assertTrue(rows().isEmpty())
        assertNotNull(store.active())
    }

    @Test
    fun theDemoFlagComesFromTheArrivalThatStartedTheRato() = runBlocking {
        demo = true
        touchForOffer()
        demo = false
        accept()
        assertTrue(store.active()!!.demo)
    }
}
