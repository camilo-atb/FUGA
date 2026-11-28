package com.fuga.app.home

import android.Manifest
import android.annotation.SuppressLint
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Create
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import app.fuga.domain.detection.DetectionStatus
import app.fuga.domain.home.HomeInputs
import app.fuga.domain.home.HomeNotice
import app.fuga.domain.home.HomeStateReducer
import com.fuga.app.R
import com.fuga.app.core.AppContainer
import com.fuga.app.core.navigation.Destination
import com.fuga.app.core.theme.SurfaceRole
import com.fuga.app.core.ui.ActionEmphasis
import com.fuga.app.core.ui.NoticeCard
import com.fuga.app.core.ui.ScreenHeading
import com.fuga.app.core.ui.ScrollableScreen
import com.fuga.app.monitor.StartOutcome
import com.fuga.app.platform.detection.ExitExplanation
import com.fuga.app.platform.permissions.SettingsTarget
import com.fuga.app.platform.permissions.SystemSettings
import kotlinx.coroutines.delay

/** How often the detection state is re-read while Home is visible. PROVISIONAL: far below the 30 s staleness limit. */
private const val DETECTION_REFRESH_MS = 2_000L

/**
 * Home (R3, 4.35). Everything shown comes from the real states through the pure [HomeStateReducer]: real permissions, the
 * real Intention and Observed_App counts, and the detection state derived from the heartbeat written by the Monitor_Service.
 * Detection is started and stopped from here (a visible FUGA screen, 4.28).
 */
// POST_NOTIFICATIONS is inlined; the runtime request below runs only on API 33+.
@SuppressLint("InlinedApi")
@Composable
fun HomeScreen(container: AppContainer, onNavigate: (Destination) -> Unit) {
    val context = LocalContext.current
    val permissions by container.permissions.state.collectAsState()
    val detection by container.detectionStatus.status.collectAsState()
    val serviceRunning by container.monitorRunState.running.collectAsState()
    val exit by container.exitExplanation.collectAsState()
    val startOutcome by container.detectionController.outcome.collectAsState()
    val intentions by container.intentions.activeCount.collectAsState()
    val apps by container.observedApps.count.collectAsState()
    val progress by container.onboarding.progress.collectAsState()
    var openFailed by remember { mutableStateOf(false) }
    // 7.12, 3.2: from a visible screen only (never the service). On API 33+ the runtime request comes first; after a
    // denial, or when the permission is already granted but notifications are still off, the system settings open.
    val runtimeRequest = Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {
        // The state is read from the system, not taken from the callback alone.
        container.permissions.refresh()
        if (!container.permissions.state.value.notifications) {
            openFailed = !SystemSettings.open(context, SettingsTarget.APP_NOTIFICATIONS)
        }
    }

    // The heartbeat ages without any event: re-evaluate on a timer and when the service flag changes.
    LaunchedEffect(serviceRunning) { container.detectionStatus.refresh() }
    LaunchedEffect(Unit) {
        while (true) {
            container.detectionStatus.refresh()
            delay(DETECTION_REFRESH_MS)
        }
    }

    val notices = HomeStateReducer.reduce(
        HomeInputs(
            permissions = permissions,
            observedAppCount = apps ?: 0,
            activeIntentionCount = intentions ?: 0,
            detection = detection,
            onboardingPending = !progress.isComplete(),
        ),
    ).filterNot { notice ->
        // While the stored count is not known yet (first read or a read error), do not claim there is none.
        (notice == HomeNotice.NoIntention && intentions == null) || (notice == HomeNotice.NoApps && apps == null)
    }

    HomeContent(
        notices = notices,
        // The exit reason explains a stop only until the Person starts detection again in this process.
        exitExplanation = exit.takeIf { !container.monitorRunState.startRequestedInThisProcess },
        startOutcome = startOutcome,
        openFailed = openFailed,
        onContinueSetup = { container.onboarding.resume() },
        onNavigate = onNavigate,
        onOpenSettings = { target -> openFailed = !SystemSettings.open(context, target) },
        canRequestNotificationPermission = runtimeRequest,
        onAllowNotifications = { launcher.launch(Manifest.permission.POST_NOTIFICATIONS) },
        onStartDetection = {
            container.detectionController.start()
            container.detectionStatus.refresh()
        },
        onStopDetection = {
            container.detectionController.stop()
            container.detectionStatus.refresh()
        },
    )
}

private fun isActiveDetection(notice: HomeNotice): Boolean =
    notice is HomeNotice.Detection && notice.status == DetectionStatus.ACTIVE

/**
 * Which notice leads: its action is the one filled button of the screen (visual-direction "one primary action per state").
 * Lower is more urgent. Setup steps come before detection, which comes before Intention and app hints. Active detection
 * and the battery hint are ranked only for completeness: [HomeContent] never lets them lead. Nothing here changes what
 * a button does, only which one is drawn as the primary action.
 */
internal fun leadRank(notice: HomeNotice): Int = when (notice) {
    HomeNotice.ContinueSetup -> 0
    is HomeNotice.Detection -> when (notice.status) {
        DetectionStatus.RESTRICTED, DetectionStatus.PERMISSION_MISSING -> 1
        DetectionStatus.DETECTION_STOPPED -> 5
        DetectionStatus.ACTIVE -> 6
    }
    HomeNotice.NoApps -> 2
    HomeNotice.NoIntention -> 3
    HomeNotice.NotificationsMissing -> 4
    HomeNotice.BatteryHint -> 7
}

/** Reading order on screen: the state first, then the Intention, the observed apps, notifications and the optional hint. */
private fun displayRank(notice: HomeNotice): Int = when (notice) {
    HomeNotice.ContinueSetup -> 0
    is HomeNotice.Detection -> 1
    HomeNotice.NoIntention -> 2
    HomeNotice.NoApps -> 3
    HomeNotice.NotificationsMissing -> 4
    HomeNotice.BatteryHint -> 5
}

/** Stateless Home content (JVM-testable). One detection card, then the other notices in reading order. */
@Composable
fun HomeContent(
    notices: List<HomeNotice>,
    exitExplanation: ExitExplanation?,
    startOutcome: StartOutcome?,
    openFailed: Boolean,
    onContinueSetup: () -> Unit,
    onNavigate: (Destination) -> Unit,
    onOpenSettings: (SettingsTarget) -> Unit,
    onStartDetection: () -> Unit,
    onStopDetection: () -> Unit,
    canRequestNotificationPermission: Boolean = false,
    onAllowNotifications: () -> Unit = {},
) {
    // Running detection and the optional battery hint never lead: their actions are not filled, so a state that has only
    // those has no filled button at all.
    val lead = notices.filter { !isActiveDetection(it) && it != HomeNotice.BatteryHint }.minByOrNull(::leadRank)
    fun emphasis(notice: HomeNotice) = when {
        isActiveDetection(notice) -> ActionEmphasis.Outlined
        notice == HomeNotice.BatteryHint -> ActionEmphasis.Tertiary
        notice == lead -> ActionEmphasis.Primary
        else -> ActionEmphasis.Secondary
    }
    ScrollableScreen {
        ScreenHeading(stringResource(R.string.title_home))
        Text(stringResource(R.string.body_home), style = MaterialTheme.typography.bodyLarge)
        notices.sortedBy(::displayRank).forEach { notice ->
            when (notice) {
                HomeNotice.ContinueSetup -> NoticeCard(
                    title = stringResource(R.string.home_continue_title),
                    body = stringResource(R.string.home_continue_body),
                    actionText = stringResource(R.string.home_continue_action),
                    onAction = onContinueSetup,
                    role = SurfaceRole.Setup,
                    icon = Icons.Filled.Create,
                    emphasis = emphasis(notice),
                )
                is HomeNotice.Detection -> DetectionCard(
                    status = notice.status,
                    exitExplanation = exitExplanation,
                    startOutcome = startOutcome,
                    emphasis = emphasis(notice),
                    onOpenSettings = onOpenSettings,
                    onStart = onStartDetection,
                    onStop = onStopDetection,
                )
                HomeNotice.NoApps -> NoticeCard(
                    title = stringResource(R.string.home_noapps_title),
                    body = stringResource(R.string.home_noapps_body),
                    actionText = stringResource(R.string.home_noapps_action),
                    onAction = { onNavigate(Destination.ObservedApps) },
                    role = SurfaceRole.Neutral,
                    icon = Icons.Filled.Search,
                    emphasis = emphasis(notice),
                )
                HomeNotice.NotificationsMissing -> NoticeCard(
                    title = stringResource(R.string.home_notif_title),
                    body = stringResource(R.string.home_notif_body),
                    // API 33+: "Allow notifications" asks first; the system settings follow a denial.
                    actionText = stringResource(if (canRequestNotificationPermission) R.string.onb_notif_allow else R.string.home_notif_action),
                    onAction = {
                        if (canRequestNotificationPermission) onAllowNotifications() else onOpenSettings(SettingsTarget.APP_NOTIFICATIONS)
                    },
                    role = SurfaceRole.Setup,
                    icon = Icons.Filled.Notifications,
                    emphasis = emphasis(notice),
                )
                HomeNotice.BatteryHint -> NoticeCard(
                    title = stringResource(R.string.home_battery_title),
                    body = stringResource(R.string.home_battery_body),
                    actionText = stringResource(R.string.home_battery_action),
                    onAction = { onOpenSettings(SettingsTarget.BATTERY_OPTIMIZATION_LIST) },
                    role = SurfaceRole.Neutral,
                    icon = Icons.Filled.Info,
                    emphasis = emphasis(notice),
                )
                HomeNotice.NoIntention -> NoticeCard(
                    title = stringResource(R.string.home_nointention_title),
                    body = stringResource(R.string.home_nointention_body),
                    actionText = stringResource(R.string.home_nointention_action),
                    onAction = { onNavigate(Destination.Intentions) },
                    role = SurfaceRole.Intention,
                    icon = Icons.Filled.Favorite,
                    emphasis = emphasis(notice),
                )
            }
        }
        if (openFailed) {
            Text(stringResource(R.string.settings_open_failed), style = MaterialTheme.typography.bodyMedium)
        }
    }
}

/** The detection area: exactly one of four states, always as an icon plus text (14.7). */
@Composable
private fun DetectionCard(
    status: DetectionStatus,
    exitExplanation: ExitExplanation?,
    startOutcome: StartOutcome?,
    emphasis: ActionEmphasis,
    onOpenSettings: (SettingsTarget) -> Unit,
    onStart: () -> Unit,
    onStop: () -> Unit,
) {
    when (status) {
        DetectionStatus.ACTIVE -> NoticeCard(
            title = stringResource(R.string.home_detection_active),
            body = stringResource(R.string.home_detection_active_body),
            actionText = stringResource(R.string.home_detection_stop_action),
            onAction = onStop,
            role = SurfaceRole.State,
            icon = Icons.Filled.CheckCircle,
            prominent = true,
            emphasis = emphasis,
        )
        DetectionStatus.DETECTION_STOPPED -> {
            val exitText = exitExplanation?.let {
                stringResource(
                    when (it) {
                        ExitExplanation.SYSTEM_STOPPED -> R.string.home_exit_system
                        ExitExplanation.CLOSED_FROM_SETTINGS -> R.string.home_exit_settings
                        ExitExplanation.CLOSED_UNEXPECTEDLY -> R.string.home_exit_unexpected
                    },
                )
            }
            val startText = when (startOutcome) {
                StartOutcome.NO_APPS -> stringResource(R.string.home_detection_start_needs_apps)
                StartOutcome.PERMISSION_MISSING -> stringResource(R.string.home_detection_start_needs_usage)
                StartOutcome.REFUSED -> stringResource(R.string.home_detection_start_refused)
                StartOutcome.REQUESTED, null -> null
            }
            NoticeCard(
                title = stringResource(R.string.home_detection_stopped),
                body = listOfNotNull(stringResource(R.string.home_detection_stopped_body), exitText, startText).joinToString("\n\n"),
                actionText = stringResource(R.string.home_detection_start_action),
                onAction = onStart,
                role = SurfaceRole.Setup,
                icon = Icons.Filled.Info,
                prominent = true,
                emphasis = emphasis,
            )
        }
        DetectionStatus.RESTRICTED -> NoticeCard(
            title = stringResource(R.string.home_detection_restricted),
            body = stringResource(R.string.home_detection_restricted_body),
            actionText = stringResource(R.string.home_detection_restricted_action),
            onAction = { onOpenSettings(SettingsTarget.APP_DETAILS) },
            role = SurfaceRole.Setup,
            icon = Icons.Filled.Settings,
            prominent = true,
            emphasis = emphasis,
        )
        DetectionStatus.PERMISSION_MISSING -> NoticeCard(
            title = stringResource(R.string.home_detection_inactive),
            body = stringResource(R.string.home_detection_inactive_body),
            actionText = stringResource(R.string.home_usage_action),
            onAction = { onOpenSettings(SettingsTarget.USAGE_ACCESS) },
            role = SurfaceRole.Setup,
            icon = Icons.Filled.Info,
            prominent = true,
            emphasis = emphasis,
        )
    }
}
