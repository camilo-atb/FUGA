package com.fuga.app.onboarding

import android.Manifest
import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import app.fuga.domain.onboarding.OnboardingProgress
import app.fuga.domain.onboarding.OnboardingStep
import app.fuga.domain.onboarding.StepResult
import com.fuga.app.R
import com.fuga.app.core.AppContainer
import com.fuga.app.core.navigation.Destination
import com.fuga.app.core.ui.PrimaryAction
import com.fuga.app.core.ui.TertiaryAction
import com.fuga.app.core.ui.ScreenHeading
import com.fuga.app.core.ui.ScrollableScreen
import com.fuga.app.core.ui.SecondaryAction
import com.fuga.app.platform.permissions.SettingsTarget
import com.fuga.app.platform.permissions.SystemSettings
import com.fuga.app.settings.DemoBanner

/**
 * First-run flow (R2): one screen per permission, explanation first and request second, every permission skippable,
 * real state shown as text after returning from the system. The flow resumes at the first unresolved step (2.8) and
 * back or "Set up later" leaves it without blocking the app. Nothing here grants anything by itself.
 */
@Composable
fun OnboardingHost(container: AppContainer) {
    val controller = container.onboarding
    val progress by controller.progress.collectAsState()
    BackHandler { controller.leave() }

    val demoOn by container.demoModeHolder.enabled.collectAsState()
    Scaffold { padding ->
        val step = progress.firstUnresolved()
        Column(Modifier.padding(padding)) {
        // Demo_Mode indicator (11.2): also on the onboarding, which replaces the main screens until it is left.
        if (demoOn) DemoBanner()
        ScrollableScreen(Modifier.weight(1f)) {
            if (step == null) {
                FinishStep(container)
            } else {
                Text(
                    stringResource(R.string.onb_step_progress, step.ordinal + 1, OnboardingStep.entries.size),
                    style = MaterialTheme.typography.labelLarge,
                )
                when (step) {
                    OnboardingStep.WELCOME -> WelcomeStep(container)
                    OnboardingStep.USAGE_ACCESS -> UsageStep(container)
                    OnboardingStep.NOTIFICATIONS -> NotificationsStep(container)
                    OnboardingStep.BATTERY_EXEMPTION -> BatteryStep(container)
                    OnboardingStep.INTENTION -> IntentionStep(container)
                }
            }
        }
        }
    }
}

@Composable
private fun Body(vararg ids: Int) {
    ids.forEach { Text(stringResource(it), style = MaterialTheme.typography.bodyLarge) }
}

@Composable
private fun WelcomeStep(container: AppContainer) {
    ScreenHeading(stringResource(R.string.onb_welcome_title))
    Body(R.string.onb_welcome_body_1, R.string.onb_welcome_body_2, R.string.onb_welcome_body_3)
    Spacer(Modifier.height(8.dp))
    PrimaryAction(stringResource(R.string.onb_start), { container.onboarding.record(OnboardingStep.WELCOME, StepResult.DONE) })
    TertiaryAction(stringResource(R.string.onb_later), { container.onboarding.defer() })
}

/** Permission state as text: "Usage access: Granted" (2.3). Announced politely when it changes. */
@Composable
private fun StateLine(labelRes: Int, granted: Boolean) {
    val state = stringResource(if (granted) R.string.perm_granted else R.string.perm_not_granted)
    Text(stringResource(labelRes, state), style = MaterialTheme.typography.titleMedium)
}

@Composable
private fun UsageStep(container: AppContainer) {
    val context = LocalContext.current
    val permissions by container.permissions.state.collectAsState()
    var requesting by rememberSaveable { mutableStateOf(false) }
    var openFailed by rememberSaveable { mutableStateOf(false) }
    if (!requesting) {
        ScreenHeading(stringResource(R.string.onb_usage_title))
        Body(R.string.onb_usage_why, R.string.onb_usage_stored, R.string.onb_usage_without)
        PrimaryAction(stringResource(R.string.onb_continue), { requesting = true })
        TertiaryAction(stringResource(R.string.onb_skip_step), { container.onboarding.record(OnboardingStep.USAGE_ACCESS, StepResult.SKIPPED) })
    } else {
        ScreenHeading(stringResource(R.string.onb_usage_request_title))
        Body(R.string.onb_usage_request_body)
        StateLine(R.string.perm_state_usage, permissions.usageAccess)
        if (openFailed) Body(R.string.settings_open_failed)
        PrimaryAction(
            stringResource(R.string.onb_usage_open),
            { openFailed = !SystemSettings.open(context, SettingsTarget.USAGE_ACCESS) },
        )
        SecondaryAction(
            stringResource(R.string.onb_continue),
            { container.onboarding.record(OnboardingStep.USAGE_ACCESS, OnboardingProgress.permissionResult(permissions.usageAccess)) },
        )
    }
}

@Composable
private fun NotificationsStep(container: AppContainer) {
    val context = LocalContext.current
    val permissions by container.permissions.state.collectAsState()
    var requesting by rememberSaveable { mutableStateOf(false) }
    var notCompleted by rememberSaveable { mutableStateOf(false) }
    var openFailed by rememberSaveable { mutableStateOf(false) }
    val runtimeRequest = Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        // The state is re-read from the system, not taken from the callback alone.
        container.permissions.refresh()
        container.detectionStatus.refresh()
        notCompleted = !granted
    }
    if (!requesting) {
        ScreenHeading(stringResource(R.string.onb_notif_title))
        Body(R.string.onb_notif_why, R.string.onb_notif_without)
        PrimaryAction(stringResource(R.string.onb_continue), { requesting = true })
        TertiaryAction(stringResource(R.string.onb_skip_step), { container.onboarding.record(OnboardingStep.NOTIFICATIONS, StepResult.SKIPPED) })
    } else {
        ScreenHeading(stringResource(R.string.onb_notif_request_title))
        Body(if (runtimeRequest) R.string.onb_notif_request_body else R.string.onb_notif_request_body_settings)
        StateLine(R.string.perm_state_notifications, permissions.notifications)
        if (notCompleted && !permissions.notifications) Body(R.string.onb_notif_not_completed)
        if (openFailed) Body(R.string.settings_open_failed)
        if (runtimeRequest && !permissions.notifications && !notCompleted) {
            PrimaryAction(
                stringResource(R.string.onb_notif_allow),
                { launcher.launch(Manifest.permission.POST_NOTIFICATIONS) },
            )
        } else if (!permissions.notifications) {
            // Declined, dialog not shown, or below API 33: the system settings page is the way (2.9).
            PrimaryAction(
                stringResource(R.string.onb_notif_open_settings),
                { openFailed = !SystemSettings.open(context, SettingsTarget.APP_NOTIFICATIONS) },
            )
        }
        SecondaryAction(
            stringResource(R.string.onb_continue),
            { container.onboarding.record(OnboardingStep.NOTIFICATIONS, OnboardingProgress.permissionResult(permissions.notifications)) },
        )
    }
}

@Composable
private fun BatteryStep(container: AppContainer) {
    val context = LocalContext.current
    val permissions by container.permissions.state.collectAsState()
    var requesting by rememberSaveable { mutableStateOf(false) }
    var openFailed by rememberSaveable { mutableStateOf(false) }
    if (!requesting) {
        ScreenHeading(stringResource(R.string.onb_battery_title))
        Body(R.string.onb_battery_why, R.string.onb_battery_optional)
        PrimaryAction(stringResource(R.string.onb_continue), { requesting = true })
        TertiaryAction(stringResource(R.string.onb_skip_step), { container.onboarding.record(OnboardingStep.BATTERY_EXEMPTION, StepResult.SKIPPED) })
    } else {
        ScreenHeading(stringResource(R.string.onb_battery_request_title))
        Body(R.string.onb_battery_request_body)
        StateLine(R.string.perm_state_battery, permissions.batteryExemption)
        if (openFailed) Body(R.string.settings_open_failed)
        PrimaryAction(
            stringResource(R.string.onb_battery_open),
            { openFailed = !SystemSettings.open(context, SettingsTarget.BATTERY_OPTIMIZATION_LIST) },
        )
        SecondaryAction(
            stringResource(R.string.onb_continue),
            { container.onboarding.record(OnboardingStep.BATTERY_EXEMPTION, OnboardingProgress.permissionResult(permissions.batteryExemption)) },
        )
    }
}

/**
 * "Create" leaves the flow for the Intentions screen (Increment D). The step is resolved there when an Intention is
 * actually saved (AppContainer.intentionsController); leaving without saving keeps it unresolved, so Home offers to
 * continue.
 */
@Composable
private fun IntentionStep(container: AppContainer) {
    ScreenHeading(stringResource(R.string.onb_intention_title))
    Body(R.string.onb_intention_body)
    PrimaryAction(
        stringResource(R.string.onb_intention_create),
        {
            container.onboarding.leave()
            container.requestNavigation(Destination.Intentions)
        },
    )
    SecondaryAction(
        stringResource(R.string.onb_intention_skip),
        { container.onboarding.record(OnboardingStep.INTENTION, StepResult.SKIPPED) },
    )
}

@Composable
private fun FinishStep(container: AppContainer) {
    ScreenHeading(stringResource(R.string.onb_finish_title))
    Body(R.string.onb_finish_body)
    PrimaryAction(stringResource(R.string.onb_finish_home), { container.onboarding.finish() })
}
