package com.fuga.app.core

import android.content.Context
import app.fuga.domain.detection.DetectionPolicy
import android.app.Activity
import app.fuga.domain.model.Clock
import app.fuga.domain.model.DomainDefaults
import app.fuga.domain.nfc.SpaceRegistration
import com.fuga.app.core.navigation.Destination
import com.fuga.app.platform.nfc.AndroidTagIo
import java.time.Duration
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
import app.fuga.domain.model.PollingConfig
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
class AppContainer(context: Context) : MonitorHost {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    val clock: Clock = DeviceClock()
    val settings = SettingsStore(context)

    // One small synchronous read at start-up (a few preferences) so the first frame already has the stored values.
    private val initial = runBlocking { settings.readInitial() }

    val themeModeHolder: ThemeModeHolder = ThemeModeHolder(initial.themeMode) { mode ->
        scope.launch { settings.setThemeMode(mode) }
    }
    val localeProvider: LocaleProvider = LocaleProvider()

    val permissions: PermissionChecker = AndroidPermissionChecker(context)

    /** Room database (private app storage, 5.8). Opened lazily by Room on the first query, off the main thread. */
    private val database: FugaDatabase = FugaDatabase.build(context)

    // --- Detection chain (B1) ---
    private val appContext: Context = context.applicationContext

    /** PROVISIONAL (D2 open, PoC-1/PoC-2): 10 s normal polling. Minimum wait and slow interval are PENDING (PoC-3, PoC-4). */
    private val polling = PollingConfig.provisionalNormal()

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
        scheduler = TickScheduler(polling),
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

    val spacesController: SpacesController by lazy {
        SpacesController(spaces, intentions, nfc, scope, registration, AndroidTagIo(), spaceRules)
    }

    /** Observed_Apps persisted in Room (Increment E). */
    val observedApps: ObservedAppRepository = RoomObservedAppRepository(database, scope)

    /** The real launcher-app list through `<queries>` (D11). Never the simulated one. */
    val appCatalog: AppCatalog = PackageManagerAppCatalog(context)

    val observedAppsController: ObservedAppsController by lazy {
        ObservedAppsController(appCatalog, observedApps, intentions, scope)
    }

    val onboarding = OnboardingController(settings, scope, initial.progress, initial.onboardingDone)

    /** Intentions screen state. Creating an Intention resolves the onboarding Intention step (2.x). */
    val intentionsController: IntentionsController by lazy {
        IntentionsController(intentions, scope) {
            if (!onboarding.progress.value.isResolved(OnboardingStep.INTENTION)) {
                onboarding.record(OnboardingStep.INTENTION, StepResult.DONE)
            }
        }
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
        spacesController.onLaunchMessage(message)
        if (onboarding.visible.value) {
            tagWaitingForOnboarding = true
        } else {
            requestNavigation(Destination.Spaces)
        }
    }

    /** Called when the app returns to the foreground: re-read the real states (2.3, 3.5). */
    fun onResume(activity: Activity) {
        permissions.refresh()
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
    }
}
