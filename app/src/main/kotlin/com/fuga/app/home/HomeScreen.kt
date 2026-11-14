package com.fuga.app.home

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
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
import com.fuga.app.core.ui.NoticeCard
import com.fuga.app.core.ui.ScreenHeading
import com.fuga.app.core.ui.ScrollableScreen
import com.fuga.app.platform.permissions.SettingsTarget
import com.fuga.app.platform.permissions.SystemSettings

/**
 * Home (R3, 4.35). Everything shown comes from the real states through the pure [HomeStateReducer]:
 * real permissions, the real Intention and Observed_App counts, and the detection state derived from a heartbeat
 * that nothing writes yet. There is no start button because there is no service to start.
 */
@Composable
fun HomeScreen(container: AppContainer, onNavigate: (Destination) -> Unit) {
    val context = LocalContext.current
    val permissions by container.permissions.state.collectAsState()
    val detection by container.detectionStatus.status.collectAsState()
    val intentions by container.intentions.activeCount.collectAsState()
    val apps by container.observedApps.count.collectAsState()
    val progress by container.onboarding.progress.collectAsState()
    var openFailed by remember { mutableStateOf(false) }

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

    fun open(target: SettingsTarget) {
        openFailed = !SystemSettings.open(context, target)
    }

    ScrollableScreen {
        ScreenHeading(stringResource(R.string.title_home))
        Text(stringResource(R.string.body_home), style = MaterialTheme.typography.bodyLarge)
        notices.forEach { notice ->
            when (notice) {
                HomeNotice.ContinueSetup -> NoticeCard(
                    title = stringResource(R.string.home_continue_title),
                    body = stringResource(R.string.home_continue_body),
                    actionText = stringResource(R.string.home_continue_action),
                    onAction = { container.onboarding.resume() },
                )
                is HomeNotice.Detection -> DetectionCard(notice.status, ::open)
                HomeNotice.NoApps -> NoticeCard(
                    title = stringResource(R.string.home_noapps_title),
                    body = stringResource(R.string.home_noapps_body),
                    actionText = stringResource(R.string.home_noapps_action),
                    onAction = { onNavigate(Destination.ObservedApps) },
                )
                HomeNotice.NotificationsMissing -> NoticeCard(
                    title = stringResource(R.string.home_notif_title),
                    body = stringResource(R.string.home_notif_body),
                    actionText = stringResource(R.string.home_notif_action),
                    onAction = { open(SettingsTarget.APP_NOTIFICATIONS) },
                )
                HomeNotice.BatteryHint -> NoticeCard(
                    title = stringResource(R.string.home_battery_title),
                    body = stringResource(R.string.home_battery_body),
                    actionText = stringResource(R.string.home_battery_action),
                    onAction = { open(SettingsTarget.BATTERY_OPTIMIZATION_LIST) },
                )
                HomeNotice.NoIntention -> NoticeCard(
                    title = stringResource(R.string.home_nointention_title),
                    body = stringResource(R.string.home_nointention_body),
                    actionText = stringResource(R.string.home_nointention_action),
                    onAction = { onNavigate(Destination.Intentions) },
                )
            }
        }
        if (openFailed) {
            Text(stringResource(R.string.settings_open_failed), style = MaterialTheme.typography.bodyMedium)
        }
    }
}

/** The detection area: exactly one of four states, always as text. No start button: there is no service yet. */
@Composable
private fun DetectionCard(status: DetectionStatus, open: (SettingsTarget) -> Unit) {
    when (status) {
        DetectionStatus.ACTIVE -> NoticeCard(
            title = stringResource(R.string.home_detection_active),
            body = "",
        )
        DetectionStatus.DETECTION_STOPPED -> NoticeCard(
            title = stringResource(R.string.home_detection_stopped),
            body = stringResource(R.string.home_detection_stopped_body),
        )
        DetectionStatus.RESTRICTED -> NoticeCard(
            title = stringResource(R.string.home_detection_restricted),
            body = stringResource(R.string.home_detection_restricted_body),
            actionText = stringResource(R.string.home_detection_restricted_action),
            onAction = { open(SettingsTarget.APP_DETAILS) },
        )
        DetectionStatus.PERMISSION_MISSING -> NoticeCard(
            title = stringResource(R.string.home_detection_inactive),
            body = stringResource(R.string.home_detection_inactive_body),
            actionText = stringResource(R.string.home_usage_action),
            onAction = { open(SettingsTarget.USAGE_ACCESS) },
        )
    }
}
