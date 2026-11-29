package com.fuga.app.core

import android.content.Context
import app.fuga.domain.detection.DetectionPolicy
import android.app.Activity
import app.fuga.domain.history.DailyGate
import app.fuga.domain.history.RetentionPolicy
import app.fuga.domain.model.Clock
import com.fuga.app.data.repo.HistoryRepository
import com.fuga.app.data.repo.RoomHistoryRepository
import com.fuga.app.history.HistoryController
import com.fuga.app.history.HistoryRetention
import com.fuga.app.history.HistoryTimeFormatter
import app.fuga.domain.model.DomainDefaults
import app.fuga.domain.nfc.ArrivalDebounce
import app.fuga.domain.nfc.ArrivalLinker
import app.fuga.domain.nfc.SpaceRegistration
import app.fuga.domain.rato.ObserveActiveRato
import com.fuga.app.data.repo.ArrivalRepository
import com.fuga.app.data.repo.RatoRepository
import com.fuga.app.data.repo.RoomArrivalRepository
import com.fuga.app.platform.haptics.HapticArrivalFeedback
import com.fuga.app.rato.RatoController
import com.fuga.app.spaces.ArrivalRecorder
import com.fuga.app.core.navigation.Destination
import com.fuga.app.platform.nfc.AndroidTagIo
import java.time.Duration
import com.fuga.app.core.theme.LandscapeHolder
import com.fuga.app.core.theme.ThemeModeHolder
import app.fuga.domain.onboarding.OnboardingStep
import app.fuga.domain.spaces.SpaceRules
import app.fuga.domain.onboarding.StepResult
import com.fuga.app.data.db.FugaDatabase
import com.fuga.app.data.repo.IntentionRepository
import com.fuga.app.data.repo.ObservedAppRepository
import com.fuga.app.data.repo.RoomIntentionRepository
import com.fuga.app.data.repo.RoomObservedAppRepository
import com.fuga.app.data.repo.RoomSpaceRepository
import com.fuga.app.data.repo.SpaceRepository
import com.fuga.app.data.repo.observedAppAssociationCleaner
import com.fuga.app.data.repo.spaceAssociationCleaner
import com.fuga.app.platform.nfc.AndroidNfcSpaceManager
import com.fuga.app.platform.nfc.NfcSpaceManager
import com.fuga.app.spaces.SpacesController
import com.fuga.app.observedapps.ObservedAppsController
import com.fuga.app.platform.catalog.AppCatalog
import com.fuga.app.platform.catalog.PackageManagerAppCatalog
import com.fuga.app.data.settings.SettingsStore
import com.fuga.app.intentions.IntentionsController
import com.fuga.app.onboarding.OnboardingController
import app.fuga.domain.invitation.InvitationPlanner
import app.fuga.domain.limits.LimitsPolicy
import app.fuga.domain.engine.DefaultInsightEngine
import app.fuga.domain.engine.RuleBasedInsightProvider
import app.fuga.domain.model.DemoLimitsProfile
import app.fuga.domain.model.LimitProfiles
import app.fuga.domain.model.LimitsSettings
import app.fuga.domain.model.PollingConfig
import app.fuga.domain.model.ThresholdConfig
import app.fuga.domain.templates.ClasspathTemplateSource
import app.fuga.domain.templates.TemplateCatalog
import app.fuga.domain.templates.TemplateRenderer
import app.fuga.domain.validation.ThresholdValidator
import com.fuga.app.data.repo.InvitationRepository
import com.fuga.app.data.repo.LimitStateRepository
import com.fuga.app.data.repo.RoomInvitationRepository
import com.fuga.app.data.repo.RoomLimitStateRepository
import com.fuga.app.invitations.AppEvaluationSources
import com.fuga.app.invitations.InvitationCoordinator
import com.fuga.app.invitations.AndroidInvitationPublisher
import com.fuga.app.invitations.AndroidNotificationSystem
import com.fuga.app.invitations.InvitationHost
import com.fuga.app.invitations.InvitationResponder
import com.fuga.app.invitations.OptionsController
import com.fuga.app.platform.locale.LanguageResolver
import com.fuga.app.settings.DemoLimitsController
import com.fuga.app.settings.LimitsSettingsController
import com.fuga.app.settings.PauseController
import com.fuga.app.data.repo.RoomPauseRepository
import com.fuga.app.settings.DemoModeHolder
import java.util.Locale
import app.fuga.domain.model.SessionPolicy
import app.fuga.domain.session.SessionTracker
import app.fuga.domain.session.TickScheduler
import com.fuga.app.monitor.AndroidServiceStarter
import com.fuga.app.monitor.CheckpointHeartbeatStore
import com.fuga.app.monitor.DetectionController
import com.fuga.app.monitor.MonitorHost
import com.fuga.app.monitor.MonitorLoop
import com.fuga.app.monitor.MonitorRunState
import com.fuga.app.monitor.RoomMonitorCheckpointStore
import com.fuga.app.platform.detection.AndroidExitReasonReader
import com.fuga.app.platform.detection.DetectionStatusReader
import com.fuga.app.platform.detection.ExitExplanation
import com.fuga.app.platform.usage.AndroidUsageEventsSource
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.first
import com.fuga.app.platform.locale.LocaleProvider
import com.fuga.app.platform.permissions.AndroidPermissionChecker
import com.fuga.app.platform.permissions.PermissionChecker
import com.fuga.app.platform.time.DeviceClock
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking

/**
 * Manual dependency injection (DD4): one container created in [FugaApplication.onCreate].
 * It grows with each increment; nothing here talks to the network.
 */
class AppContainer(context: Context) : MonitorHost, InvitationHost {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    val clock: Clock = DeviceClock()
    val settings = SettingsStore(context)

    // One small synchronous read at start-up (a few preferences) so the first frame already has the stored values.
    private val initial = runBlocking { settings.readInitial() }

    val themeModeHolder: ThemeModeHolder = ThemeModeHolder(initial.themeMode) { mode ->
        scope.launch { settings.setThemeMode(mode) }
    }
    val landscapeHolder: LandscapeHolder = LandscapeHolder(initial.landscape) { landscape ->
        scope.launch { settings.setLandscape(landscape) }
    }
    val localeProvider: LocaleProvider = LocaleProvider()

    /**
     * Limits of the NORMAL profile (task 8.7): the daily cap and quiet window the Person set, stored under the DataStore keys
     * `limits_daily_cap`, `limits_quiet_start_min` and `limits_quiet_end_min` (defaults when missing or invalid). The planner reads
     * [LimitsSettingsController.saved] once per decision; the Demo profile never reads it.
     */
    val limitsController: LimitsSettingsController = LimitsSettingsController(settings, initial.limits, scope)

    val permissions: PermissionChecker = AndroidPermissionChecker(context)

    /** Room database (private app storage, 5.8). Opened lazily by Room on the first query, off the main thread. */
    private val database: FugaDatabase = FugaDatabase.build(context)

    // --- Detection chain (B1) ---
    private val appContext: Context = context.applicationContext

    /** PROVISIONAL (D2 open, PoC-1/PoC-2): 10 s normal polling. Minimum wait and slow interval are PENDING (PoC-3, PoC-4). */
    private val polling = PollingConfig.provisionalNormal()

    /** PROVISIONAL (D2 open, PoC-1/PoC-2): 1 s polling in Demo_Mode, so a 15 s Demo Threshold is seen within about a second (4.3, 4.16). */
    private val pollingDemo = PollingConfig.provisionalDemo()
    /** Threshold range, default and Demo Threshold (PROVISIONAL, D2 open). The Demo value lives here, never in a stored row (11.4). */
    val thresholdConfig = ThresholdConfig()

    private val schedulerNormal = TickScheduler(polling)
    private val schedulerDemo = TickScheduler(pollingDemo)

    /**
     * Demo_Mode (R11). Persisted in DataStore (`demo_enabled`), read on every loop iteration and every evaluation, so a change
     * applies from the next tick without restarting the service. It never touches the stored per-app Thresholds.
     */
    val demoModeHolder: DemoModeHolder = DemoModeHolder(initial.demoMode) { settings.setDemoMode(it) }

    override val demoMode: StateFlow<Boolean> = demoModeHolder.enabled

    /** Turns Demo_Mode on or off. A failed save keeps the previous state and raises [DemoModeHolder.changeFailed] (11.6). */
    fun setDemoMode(enabled: Boolean) {
        scope.launch { demoModeHolder.set(enabled) }
    }

    /** In-process "service is running" flag, set by the Monitor_Service. False in a new process. */
    override val monitorRunState = MonitorRunState()

    private val checkpointStore = RoomMonitorCheckpointStore(database)
    private val heartbeatStore = CheckpointHeartbeatStore()

    /**
     * Detection state from the heartbeat age, the service flag and the permissions (4.26, 4.27, 4.35).
     * Staleness PROVISIONAL (4.27, PENDING: implementation): 3 x the polling interval, at least 30 s.
     */
    val detectionStatus = DetectionStatusReader(
        permissions = permissions,
        heartbeat = heartbeatStore,
        clock = clock,
        policy = DetectionPolicy(stalenessMs = maxOf(MIN_STALENESS_MS, 3 * polling.intervalMs)),
        serviceRunning = monitorRunState::isRunning,
    )

    /** Start and stop from a visible screen. */
    val detectionController = DetectionController(
        permissions = permissions,
        observedAppCount = { observedApps.count.value },
        starter = AndroidServiceStarter(context),
        runState = monitorRunState,
    )

    private val exitExplanationFlow = MutableStateFlow<ExitExplanation?>(null)

    /** Why the last process ended, in neutral words, or null (4.34). Read once per process start. */
    val exitExplanation: StateFlow<ExitExplanation?> = exitExplanationFlow

    /** A new loop for one service run. It loads the persisted checkpoint on its first tick. */
    override fun newMonitorLoop(): MonitorLoop = MonitorLoop(
        source = AndroidUsageEventsSource(appContext),
        clock = clock,
        checkpoints = checkpointStore,
        heartbeat = heartbeatStore,
        observedApps = { observedApps.observeAll().first().map { it.packageName }.toSet() },
        usagePermission = {
            permissions.refresh()
            permissions.state.value.usageAccess
        },
        tracker = SessionTracker(SessionPolicy()),
        scheduler = schedulerNormal,
        // Resolved on first use inside the tick, where a failure is caught; the loop never fails to start because of it.
        evaluator = { session -> invitationCoordinator.evaluate(session) },
        // 1 s in Demo_Mode, 10 s otherwise; read on every iteration.
        schedulerProvider = { if (demoModeHolder.enabled.value) schedulerDemo else schedulerNormal },
        // B2-H1: true when the Person started detection (no retroactive Invitations); false when Android restarts the service.
        freshStart = monitorRunState.consumeFreshStart(),
        // 10.8: the first committed cycle of each local day runs the retention (a failed run is retried at the next cycle).
        onCommitted = { historyRetention.onMonitorCycle() },
    )

    // Intentions are persisted in Room (Increment D). Archive and delete clear the Observed_App preferred Intention
    // (Increment E, 1.10) and the Space link (Increment F, 5.6, 5.7) in the same transaction.
    val intentions: IntentionRepository = RoomIntentionRepository(
        database,
        scope,
        cleaners = listOf(observedAppAssociationCleaner(database), spaceAssociationCleaner(database)),
    )

    /** Spaces persisted in Room (Increment F, F1). Registration with a real tag arrives in F2. */
    val spaceRules: SpaceRules = SpaceRules() // maximum of Spaces from the domain defaults (owner decision 15 Nov 2026)
    val spaces: SpaceRepository = RoomSpaceRepository(database, spaceRules)

    /** NFC hardware and enabled state, re-read on resume (9.4). No tag is read or written in F1. */
    val nfc: NfcSpaceManager = AndroidNfcSpaceManager(context)

    /**
     * Registration state machine (F2). The wait is the domain default (30 s, PROVISIONAL: owner 14 Nov 2026), injected
     * here and counted with the monotonic [clock].
     */
    private val registration = SpaceRegistration(
        clock = clock,
        timeout = Duration.ofMillis(DomainDefaults.REGISTRATION_TIMEOUT_MS),
        rules = spaceRules,
    )

    /**
     * Arrivals (B3, DD3). The link window is the domain default (60 minutes, closed) and the debounce window is PROVISIONAL
     * (5 s, agent choice, not owner-approved); both are injected here. Demo flag read at the moment of the touch.
     */
    val arrivals: ArrivalRepository = RoomArrivalRepository(database, ArrivalLinker(DomainDefaults.ARRIVAL_LINK_WINDOW_MINUTES))

    /** The Rato store (D32). R1 only exposes the store and the planner rule; no screen, notification or service uses it yet. */
    val ratos: RatoRepository = RatoRepository(database)

    /** Starts and ends the Rato (R2, D32). Room stays the source of truth; the controller keeps a copy for the screens. */
    val ratoController: RatoController = RatoController(
        store = ratos,
        intentions = intentions,
        spaces = spaces,
        clock = clock,
        demo = { demoModeHolder.enabled.value },
        scope = scope,
    )
    private val arrivalRecorder = ArrivalRecorder(
        arrivals = arrivals,
        clock = clock,
        demo = { demoModeHolder.enabled.value },
        debounce = ArrivalDebounce(DomainDefaults.ARRIVAL_DEBOUNCE_MS),
        rato = ratoController,
    )

    /** Brief standard haptic confirmation of a recorded Arrival (owner decision of 22 Nov 2026). One-shot, no VIBRATE permission. */
    val arrivalHaptics = HapticArrivalFeedback(
        nowMs = clock::elapsedRealtimeMs,
        validMs = DomainDefaults.ARRIVAL_MESSAGE_MS,
    )

    val spacesController: SpacesController by lazy {
        SpacesController(
            spaces, intentions, nfc, scope, registration, AndroidTagIo(), arrivalRecorder, spaceRules,
            feedback = arrivalHaptics,
            rato = ratoController,
        )
    }

    /**
     * The local History (B3 part 2, R10). Retention is 90 days (10.8, closed) and the list cap is PROVISIONAL (agent choice);
     * both come from the domain defaults and are injected here. The time is shown in the zone and language in effect when
     * the screen is drawn.
     */
    val history: HistoryRepository = RoomHistoryRepository(
        database,
        RetentionPolicy(DomainDefaults.HISTORY_RETENTION_DAYS),
        DomainDefaults.HISTORY_LIST_CAP,
    )
    private val historyRetention = HistoryRetention(history, clock, DailyGate())
    val historyController: HistoryController by lazy { HistoryController(history, scope) }
    val historyTimeFormatter = HistoryTimeFormatter(zoneProvider = { clock.zone() }, locale = { Locale.getDefault() }, nowProvider = { clock.nowWallMs() })

    /** Observed_Apps persisted in Room (Increment E). */
    val observedApps: ObservedAppRepository = RoomObservedAppRepository(database, scope)

    // --- Invitations (B2a) ---
    internal val invitationRepository: InvitationRepository = RoomInvitationRepository(database)
    internal val limitStateRepository: LimitStateRepository = RoomLimitStateRepository(database)

    /**
     * The real notification publisher (B2b): the "invitations_v2" channel at HIGH importance (D17 option B, migrated from "invitations"), silent, `BigTextStyle`, the
     * three actions, `setTimeoutAfter(expiry)` and a delete intent. Expiry: PROVISIONAL (7.11 `[PENDING: PoC-7]`): 30 minutes,
     * the longest value PoC-7 measured firing its delete intent; a product choice within D18, injected here.
     */
    private val invitationPublisher = AndroidInvitationPublisher(appContext, AndroidNotificationSystem(appContext), INVITATION_EXPIRY_MS)
        .also { it.ensureChannel() } // D17 option B: the v2 channel exists from startup (idempotent, no permission needed)

    /** Where every response ends (notification actions, delete intent, options screen, reconciliation). Limits: the D18 defaults. */
    override val responder = InvitationResponder(
        invitations = invitationRepository,
        clock = clock,
        notifications = invitationPublisher,
        settings = { limitsController.saved },
    )

    /** The receiver works on its own scope so it never depends on the UI scope. */
    override val receiverScope: CoroutineScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    /** State of the options screen (7.5 to 7.7). */
    val optionsController: OptionsController by lazy {
        OptionsController(invitationRepository, intentions, responder, invitationPublisher, scope)
    }

    /** Closes the published Invitations whose notification is gone (7.17). Called when the service starts and when FUGA opens. */
    override suspend fun reconcilePending() {
        responder.reconcilePending(optionsController.openRecordIds())
    }

    /**
     * The limits of each mode, injected here. Normal mode: the D18 defaults (cap 3, quiet hours 22:00 to 08:00). Demo_Mode only:
     * the Demo profile (owner approval 21 Nov 2026, within the D18 ranges): cap 6 and quiet hours 04:00 to 05:00. "Later" (60
     * minutes) and the spacing after 3 Rejections are the same in both modes. The Demo profile has its own counters (separate
     * LimitState row) and affects only the demonstration.
     */
    val limitProfiles: LimitProfiles = LimitProfiles(normalSource = { limitsController.saved }, demo = DemoLimitsProfile())

    /** The Person-chosen Pause of the normal state (task 8.7): start, cancel, and the end Home shows. Never touches the Demo row. */
    val pauseController: PauseController by lazy {
        PauseController(RoomPauseRepository(database), clock, scope).also { it.start() }
    }

    /** "Reset demo limits" (Settings, only while Demo_Mode is on). Clears only the Demo LimitState. */
    val demoLimitsController: DemoLimitsController by lazy {
        DemoLimitsController(limitStateRepository, demoEnabled = { demoModeHolder.enabled.value }, scope = scope)
    }

    /**
     * Decide (engine, limits first), record in one transaction, then publish (DD5). Limits come from [limitProfiles]: the D18
     * defaults in normal mode and the Demo profile while Demo_Mode is on; each mode reads and writes its own LimitState.
     */
    val invitationCoordinator: InvitationCoordinator by lazy {
        val renderer = TemplateRenderer(TemplateCatalog(ClasspathTemplateSource()))
        InvitationCoordinator(
            planner = InvitationPlanner(DefaultInsightEngine(LimitsPolicy(), RuleBasedInsightProvider(renderer)), LimitsPolicy()),
            invitations = invitationRepository,
            limitStates = limitStateRepository,
            sources = AppEvaluationSources(
                observedApps = observedApps,
                intentions = intentions,
                limits = limitProfiles,
                demo = { demoModeHolder.enabled.value },
                language = { LanguageResolver.resolve(localeProvider.current(), Locale.getDefault().toLanguageTag()) },
            ),
            publisher = invitationPublisher,
            clock = clock,
            thresholds = ThresholdValidator(thresholdConfig),
            // D32-N4: no Invitation while a Rato is active. The 12-hour close is applied first, so a forgotten Rato cannot block for ever.
            ratoActive = { ObserveActiveRato(ratos, clock).current() != null },
        )
    }

    /** The real launcher-app list through `<queries>` (D11). Never the simulated one. */
    val appCatalog: AppCatalog = PackageManagerAppCatalog(context)

    val observedAppsController: ObservedAppsController by lazy {
        ObservedAppsController(appCatalog, observedApps, intentions, scope)
    }

    val onboarding = OnboardingController(settings, scope, initial.progress, initial.onboardingDone, initial.onboardingDeferred)

    /** Intentions screen state. Creating an Intention resolves the onboarding Intention step (2.x). */
    val intentionsController: IntentionsController by lazy {
        IntentionsController(intentions, scope) {
            if (!onboarding.progress.value.isResolved(OnboardingStep.INTENTION)) {
                onboarding.record(OnboardingStep.INTENTION, StepResult.DONE)
            }
        }
    }

    private val optionsNavigation = MutableStateFlow<Long?>(null)

    /** The Invitation whose options screen was requested (a notification tap). Consumed once by the visible scaffold. */
    val optionsRequest: StateFlow<Long?> = optionsNavigation

    fun optionsHandled() {
        optionsNavigation.value = null
    }

    /**
     * A notification opened FUGA for [recordId] (7.5). The notification is removed and the record protected from the
     * reconciliation now; the screen is shown by the visible scaffold (after the onboarding, if it is on screen).
     * Only the record id travels: no text, no names.
     */
    fun onInvitationLaunched(recordId: Long) {
        optionsController.open(recordId)
        optionsNavigation.value = recordId
    }

    private val navigation = MutableStateFlow<Destination?>(null)

    /** A screen another screen asked for (for example the onboarding leaving for the Intentions screen). */
    val navigationRequest: StateFlow<Destination?> = navigation

    fun requestNavigation(destination: Destination) {
        navigation.value = destination
    }

    fun navigationHandled() {
        navigation.value = null
    }

    /** A tag read while the onboarding was visible: its result waits in [spacesController]. In memory only. */
    private var tagWaitingForOnboarding = false

    init {
        // The active Rato is read from Room at once, so Home never shows "no Rato" for a moment after a restart (18.7).
        ratoController.refreshAsync()
        // Once per process start: load the persisted heartbeat and read the last exit reason (4.34). Off the main thread.
        scope.launch(Dispatchers.IO) {
            try {
                val heartbeat = checkpointStore.readHeartbeat()
                heartbeatStore.prime(heartbeat)
                exitExplanationFlow.value = AndroidExitReasonReader(appContext).lastExplanation(heartbeat)
                detectionStatus.refresh()
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                // Storage unreadable: nothing is claimed.
            }
        }
        // The person leaves the onboarding (Set up later, finishing it, any other exit): show the pending result.
        scope.launch {
            onboarding.visible.collect { visible ->
                if (!visible && tagWaitingForOnboarding) {
                    tagWaitingForOnboarding = false
                    requestNavigation(Destination.Spaces)
                }
            }
        }
    }

    /**
     * A tag opened FUGA (F3, 9.13). It is always classified and the result is kept here, in the container (the
     * [spacesController] state), so no Activity instance owns it. While the onboarding is visible it is not interrupted:
     * the result waits and the Spaces screen is requested when the onboarding is left (only the latest tag counts).
     * Otherwise the Spaces screen is requested at once. Nothing is persisted.
     */
    fun onTagLaunched(message: ByteArray?) {
        // No Arrival is recorded while the onboarding is on screen: the arrival is not noted until it is done (F3-3, B3).
        spacesController.onLaunchMessage(message, recordArrival = !onboarding.visible.value)
        if (onboarding.visible.value) {
            tagWaitingForOnboarding = true
        } else {
            requestNavigation(Destination.Spaces)
        }
    }

    /** Called when the app returns to the foreground: re-read the real states (2.3, 3.5). */
    fun onResume(activity: Activity) {
        permissions.refresh()
        scope.launch(Dispatchers.IO) {
            try {
                reconcilePending()
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                // Nothing is claimed; the next start or resume tries again.
            }
        }
        // D32-N9, 18.7: the active Rato is read from Room (with the 12-hour close) every time FUGA comes to the foreground.
        ratoController.refreshAsync()
        // 10.8: the retention check on every app open. Idempotent; a failure keeps every record and retries at the next check.
        scope.launch(Dispatchers.IO) { historyRetention.onAppOpen() }
        detectionStatus.refresh()
        nfc.refresh()
        nfc.startObserving()
        // Held weakly by the adapter; reader mode starts only if a registration is waiting on the Spaces screen.
        nfc.onActivityResumed(activity)
    }

    /** The window regained focus (for example the quick-settings shade closed): re-read NFC. Idempotent, no reader cycle. */
    fun onWindowFocusGained() {
        nfc.refresh()
    }

    /** Called when the app leaves the foreground: reader mode is switched off and the Activity reference dropped. */
    fun onPause(activity: Activity) {
        nfc.onActivityPaused(activity)
        nfc.stopObserving()
    }

    private companion object {
        /** PROVISIONAL (4.27, PENDING: implementation): lower bound of the heartbeat staleness limit in normal mode. */
        const val MIN_STALENESS_MS = 30_000L

        /** PROVISIONAL (7.11 `[PENDING: PoC-7]`): how long an unanswered Invitation stays before it expires as "ignored". */
        const val INVITATION_EXPIRY_MS = 30L * 60L * 1_000L
    }
}
