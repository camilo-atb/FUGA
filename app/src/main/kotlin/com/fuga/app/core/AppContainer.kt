package com.fuga.app.core

import android.content.Context
import app.fuga.domain.detection.DetectionPolicy
import app.fuga.domain.model.Clock
import com.fuga.app.core.navigation.Destination
import com.fuga.app.core.theme.ThemeModeHolder
import app.fuga.domain.onboarding.OnboardingStep
import app.fuga.domain.onboarding.StepResult
import com.fuga.app.data.db.FugaDatabase
import com.fuga.app.data.repo.IntentionRepository
import com.fuga.app.data.repo.ObservedAppRepository
import com.fuga.app.data.repo.RoomIntentionRepository
import com.fuga.app.data.repo.RoomObservedAppRepository
import com.fuga.app.data.repo.observedAppAssociationCleaner
import com.fuga.app.observedapps.ObservedAppsController
import com.fuga.app.platform.catalog.AppCatalog
import com.fuga.app.platform.catalog.PackageManagerAppCatalog
import com.fuga.app.data.settings.SettingsStore
import com.fuga.app.intentions.IntentionsController
import com.fuga.app.onboarding.OnboardingController
import com.fuga.app.platform.detection.DetectionStatusReader
import com.fuga.app.platform.detection.NeverWrittenHeartbeatStore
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
class AppContainer(context: Context) {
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

    /** Never written: no Monitor_Service exists in this build (task 7.10 is on HOLD). */
    val detectionStatus = DetectionStatusReader(
        permissions = permissions,
        heartbeat = NeverWrittenHeartbeatStore(),
        clock = clock,
        // PROVISIONAL (4.27, PENDING: implementation): 3 x the 10 s polling interval. Unused until a service writes heartbeats.
        policy = DetectionPolicy(stalenessMs = 30_000L),
    )

    /** Room database (private app storage, 5.8). Opened lazily by Room on the first query, off the main thread. */
    private val database: FugaDatabase = FugaDatabase.build(context)

    // Intentions are persisted in Room (Increment D). Archive and delete clear the Observed_App preferred Intention
    // in the same transaction (Increment E, 1.10); the Space cleaner joins in Increment F.
    val intentions: IntentionRepository =
        RoomIntentionRepository(database, scope, cleaners = listOf(observedAppAssociationCleaner(database)))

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

    /** Called when the app returns to the foreground: re-read the real states (2.3, 3.5). */
    fun onResume() {
        permissions.refresh()
        detectionStatus.refresh()
    }
}
