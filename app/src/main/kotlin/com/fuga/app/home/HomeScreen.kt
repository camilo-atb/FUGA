package com.fuga.app.home

import android.Manifest
import android.annotation.SuppressLint
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import app.fuga.domain.detection.DetectionStatus
import app.fuga.domain.home.HomeInputs
import app.fuga.domain.home.HomeNotice
import app.fuga.domain.home.HomeStateReducer
import app.fuga.domain.onboarding.OnboardingStep
import com.fuga.app.R
import com.fuga.app.core.AppContainer
import com.fuga.app.core.LocalTopBarOverlay
import com.fuga.app.core.navigation.Destination
import com.fuga.app.core.theme.fugaColors
import com.fuga.app.core.theme.fugaText
import com.fuga.app.core.ui.ActionEmphasis
import com.fuga.app.core.ui.BaseSurface
import com.fuga.app.core.ui.Claro
import com.fuga.app.core.ui.FugaIcons
import com.fuga.app.core.ui.IntentionChip
import com.fuga.app.core.ui.ListRow
import com.fuga.app.core.ui.OutlinedAction
import com.fuga.app.core.ui.PrimaryAction
import com.fuga.app.core.ui.SecondaryAction
import com.fuga.app.core.ui.StateChip
import com.fuga.app.core.ui.TouchTarget
import com.fuga.app.core.ui.detectionGlyph
import com.fuga.app.core.ui.TertiaryAction
import com.fuga.app.core.ui.rememberReduceMotion
import com.fuga.app.monitor.StartOutcome
import com.fuga.app.rato.rememberRatoNow
import com.fuga.app.rato.ratoTimeText
import app.fuga.domain.rato.RatoDisplay
import app.fuga.domain.rato.RatoDuration
import kotlinx.coroutines.launch
import com.fuga.app.platform.detection.ExitExplanation
import com.fuga.app.platform.permissions.SettingsTarget
import com.fuga.app.platform.permissions.SystemSettings
import com.fuga.app.settings.PauseLine
import com.fuga.app.settings.pauseLineText
import com.fuga.app.settings.rememberPauseLine
import java.time.Instant
import java.time.LocalTime
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine

/** How often the detection state is re-read while Home is visible. PROVISIONAL: far below the 30 s staleness limit. */
private const val DETECTION_REFRESH_MS = 2_000L

/** Test tag of the scrollable Home column. */
const val HOME_SCREEN_TAG = "home_screen"

/** Test tags of the active-Pause line of Home and its cancel action. */
const val HOME_PAUSE_TAG = "home_pause"
const val HOME_PAUSE_CANCEL_TAG = "home_pause_cancel"

/** Test tags of the Rato lines and the sheet of Home (D32). */
const val HOME_RATO_LINE_TAG = "home_rato_line"
const val HOME_RATO_START_TAG = "home_rato_start"
const val HOME_RATO_SHEET_TAG = "home_rato_sheet"

/** Widest the Home content gets on big screens (steering section 4: 560 dp). The Claro still bleeds to the edges. */
private val ContentMaxWidth = 560.dp

/**
 * Home (R3, 4.35). Everything shown comes from the real states through the pure [HomeStateReducer]: real permissions, the
 * real Intention and Observed_App counts, and the detection state derived from the heartbeat written by the Monitor_Service.
 * Detection is started and stopped from here (a visible FUGA screen, 4.28). The protagonist Intention is the most recently
 * created active one (see [homeIntentions]); the screen only reads the existing repositories.
 */
// POST_NOTIFICATIONS is inlined; the runtime request below runs only on API 33+.
@SuppressLint("InlinedApi")
@Composable
fun HomeScreen(container: AppContainer, onNavigate: (Destination) -> Unit, onOpenRato: () -> Unit = {}) {
    val context = LocalContext.current
    val permissions by container.permissions.state.collectAsState()
    val detection by container.detectionStatus.status.collectAsState()
    val serviceRunning by container.monitorRunState.running.collectAsState()
    val exit by container.exitExplanation.collectAsState()
    val startOutcome by container.detectionController.outcome.collectAsState()
    val intentions by container.intentions.activeCount.collectAsState()
    val apps by container.observedApps.count.collectAsState()
    val progress by container.onboarding.progress.collectAsState()
    val rato by container.ratoController.active.collectAsState()
    val ratoNow by rememberRatoNow(rato, { container.clock.nowWallMs() }) { container.ratoController.refresh() }
    val ratoScope = rememberCoroutineScope()
    // Unknown (first read, or a read error) is null: Home then shows no Intention rather than claiming anything.
    val shown by remember(container) {
        combine(container.intentions.observeAll(), container.spaces.observeAll()) { all, spaces -> homeIntentions(all, spaces) }
            .catch { emit(null) }
    }.collectAsState(initial = null)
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
            ratoActive = rato != null,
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
        intentions = shown,
        setupResolved = progress.results.size,
        setupTotal = OnboardingStep.entries.size,
        // The injected Clock and the zone it reports (AppContainer.clock), the same ones the rest of the app uses.
        localTime = { LocalTime.ofInstant(Instant.ofEpochMilli(container.clock.nowWallMs()), container.clock.zone()) },
        // The Pause of the NORMAL state only: Demo_Mode keeps its own state and is never shown as this one.
        pause = rememberPauseLine(container.pauseController, container.clock),
        onCancelPause = { container.pauseController.cancel() },
        // D32: the active Rato (time in whole minutes, refreshed once a minute) and its two actions.
        rato = rato?.let {
            HomeRato(
                intentionText = it.intentionTextSnapshot,
                spaceName = it.spaceNameSnapshot,
                startedAtLabel = container.historyTimeFormatter.timeOnly(it.startedAtMs),
                display = RatoDuration.display(RatoDuration.seconds(it.startedAtMs, ratoNow)),
            )
        },
        onStartRato = { id -> ratoScope.launch { container.ratoController.startManual(id) } },
        onEndRato = { ratoScope.launch { container.ratoController.endManual() } },
        onOpenRato = onOpenRato,
    )
}

/**
 * The active Rato as Home shows it (D32-N8). Texts are the copies taken at the start (D32-N14): Intention text and Space name,
 * never printed. [display] is whole minutes, never seconds.
 */
class HomeRato(
    val intentionText: String,
    val spaceName: String?,
    val startedAtLabel: String,
    val display: RatoDisplay,
) {
    override fun toString(): String = "HomeRato(display=$display)"
}

private fun isActiveDetection(notice: HomeNotice): Boolean =
    notice is HomeNotice.Detection && notice.status == DetectionStatus.ACTIVE

/**
 * Which notice leads: its action is the one filled button of the screen (visual-direction "one primary action per state").
 * Lower is more urgent. Recovery and missing apps come before detection, which comes before the Intention and notifications.
 * Active detection, the setup row and the battery hint are ranked only for completeness: [HomeContent] never lets them lead
 * (owner-approved 28 Nov 2026, F5: "Continue setup" is a quiet row, not the filled action). Nothing here changes what
 * a button does, only which one is drawn as the primary action.
 */
internal fun leadRank(notice: HomeNotice): Int = when (notice) {
    HomeNotice.RatoActive -> 0
    HomeNotice.ContinueSetup -> 8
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

/** Reading order of the pending items below the state: setup, apps, notifications, then the optional battery hint. */
private fun pendingRank(notice: HomeNotice): Int = when (notice) {
    HomeNotice.ContinueSetup -> 0
    HomeNotice.NoApps -> 1
    HomeNotice.NotificationsMissing -> 2
    HomeNotice.BatteryHint -> 3
    else -> 4
}

/**
 * Stateless Home content (JVM-testable). Top to bottom (steering 8.1): the Claro; the protagonist Intention (or the empty
 * state when there is none); the detection state as a chip with its one line and action; the pending items as quiet rows;
 * the other active Intentions as read-only rows. No greeting and no label above the Intention.
 *
 * [intentions] is what the repositories hold (null: none known). [setupResolved] and [setupTotal] give the "N of M" of the
 * setup row (hidden when [setupTotal] is 0). [localTime] is read from the injected Clock by the caller.
 */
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
    intentions: HomeIntentions? = null,
    setupResolved: Int = 0,
    setupTotal: Int = 0,
    localTime: () -> LocalTime = { LocalTime.NOON },
    reduceMotion: Boolean = rememberReduceMotion(),
    pause: PauseLine? = null,
    onCancelPause: () -> Unit = {},
    rato: HomeRato? = null,
    onStartRato: (Long) -> Unit = {},
    onEndRato: () -> Unit = {},
    onOpenRato: () -> Unit = {},
) {
    // Running detection, the setup row and the battery hint never lead: their actions are not filled, so a state that has
    // only those has no filled button at all.
    val lead = notices.filter { !isActiveDetection(it) && !it.isQuietRow() }.minByOrNull(::leadRank)
    val ratoActive = HomeNotice.RatoActive in notices
    fun emphasis(notice: HomeNotice) = when {
        isActiveDetection(notice) -> ActionEmphasis.Outlined
        // D32-N8: while a Rato is active "End the stay" is the only primary, so "Start detection" is a quiet text action.
        ratoActive && notice is HomeNotice.Detection && notice.status == DetectionStatus.DETECTION_STOPPED -> ActionEmphasis.Tertiary
        notice.isQuietRow() -> ActionEmphasis.Tertiary
        notice == lead -> ActionEmphasis.Primary
        else -> ActionEmphasis.Secondary
    }
    val detection = notices.filterIsInstance<HomeNotice.Detection>().firstOrNull()
    val colors = MaterialTheme.fugaColors
    val overlay = LocalTopBarOverlay.current
    val scroll = rememberScrollState()
    // The top bar is transparent over the Claro; once the screen scrolls it becomes opaque so it never sits over text.
    LaunchedEffect(scroll) { snapshotFlow { scroll.value > 0 }.collect { overlay.reportScrolled(it) } }

    val compact = overlay.compact
    Column(
        modifier = Modifier.fillMaxSize().verticalScroll(scroll).testTag(HOME_SCREEN_TAG),
        // Landscape: the column starts at the left of the content area (20 dp margin); portrait keeps it centred.
        horizontalAlignment = if (compact) Alignment.Start else Alignment.CenterHorizontally,
    ) {
        Claro(
            height = overlay.claroHeight,
            topExtra = overlay.inset,
            active = detection != null && isActiveDetection(detection),
            localTime = localTime,
            reduceMotion = reduceMotion,
        )
        Column(
            modifier = Modifier.widthIn(max = ContentMaxWidth).fillMaxWidth()
                .padding(start = 20.dp, end = 20.dp + overlay.endInset, top = 16.dp, bottom = 16.dp),
            verticalArrangement = Arrangement.spacedBy(20.dp),
        ) {
            // (b) The protagonist Intention, or the empty state. Never both.
            if (rato != null) {
                ActiveRatoBlock(rato, onEndRato, onOpenRato)
            } else if (HomeNotice.NoIntention in notices) {
                NoIntentionState(emphasis(HomeNotice.NoIntention)) { onNavigate(Destination.Intentions) }
            } else if (intentions != null) {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    // The person's own words: Fraunces, never cut (no maxLines, no ellipsis). It is also the screen heading.
                    Text(
                        intentions.protagonist,
                        style = MaterialTheme.fugaText.intencionDisplay,
                        color = colors.texto,
                        modifier = Modifier.semantics { heading() },
                    )
                    if (intentions.spaceName != null) {
                        IntentionChip(
                            text = intentions.spaceName,
                            icon = FugaIcons.NfcTagOutlined,
                            description = stringResource(R.string.home_intention_space_cd, intentions.spaceName),
                        )
                    }
                }
            }

            // (c) The detection state: a chip, one line and its action.
            if (detection != null) {
                DetectionArea(
                    status = detection.status,
                    exitExplanation = exitExplanation,
                    startOutcome = startOutcome,
                    emphasis = emphasis(detection),
                    onOpenSettings = onOpenSettings,
                    onStart = onStartDetection,
                    onStop = onStopDetection,
                )
            }

            // (c2) An active Pause of the normal state (8.13): one quiet line and a text action, never the filled button.
            if (pause != null) {
                Column(Modifier.fillMaxWidth().testTag(HOME_PAUSE_TAG)) {
                    Text(
                        pauseLineText(pause),
                        style = MaterialTheme.typography.bodyMedium,
                        color = colors.textoSuave,
                        modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
                    )
                    TertiaryAction(stringResource(R.string.settings_pause_cancel), onCancelPause, Modifier.testTag(HOME_PAUSE_CANCEL_TAG))
                }
            }

            // (c3) D32-N8: "Start a stay" is a visible TONAL secondary action, never the primary one. It sits below the detection
            // area so it never competes with "Start detection" or "End the stay". With no active Intention there is no offer (D16).
            if (rato == null && intentions != null && HomeNotice.NoIntention !in notices) {
                StartRatoAction(intentions.choices, onStartRato)
            }

            // (d) Pending items as quiet rows. Only the lead one is filled.
            notices.filter { it !is HomeNotice.Detection && it != HomeNotice.NoIntention && it != HomeNotice.RatoActive }.sortedBy(::pendingRank).forEach { notice ->
                when (notice) {
                    HomeNotice.ContinueSetup -> SetupRow(
                        onClick = onContinueSetup,
                        count = if (setupTotal > 0) stringResource(R.string.home_continue_count, setupResolved, setupTotal) else null,
                        countDescription = if (setupTotal > 0) pluralStringResource(R.plurals.home_continue_count_cd, setupTotal, setupResolved, setupTotal) else null,
                    )
                    HomeNotice.NoApps -> PendingItem(
                        title = stringResource(R.string.home_noapps_title),
                        body = stringResource(R.string.home_noapps_body),
                        actionText = stringResource(R.string.home_noapps_action),
                        onAction = { onNavigate(Destination.ObservedApps) },
                        emphasis = emphasis(notice),
                    )
                    HomeNotice.NotificationsMissing -> PendingItem(
                        title = stringResource(R.string.home_notif_title),
                        body = stringResource(R.string.home_notif_body),
                        // API 33+: "Allow notifications" asks first; the system settings follow a denial.
                        actionText = stringResource(if (canRequestNotificationPermission) R.string.onb_notif_allow else R.string.home_notif_action),
                        onAction = {
                            if (canRequestNotificationPermission) onAllowNotifications() else onOpenSettings(SettingsTarget.APP_NOTIFICATIONS)
                        },
                        emphasis = emphasis(notice),
                    )
                    HomeNotice.BatteryHint -> BatteryNotice(
                        // The notice only exists while the exemption is not granted (HomeStateReducer).
                        emphasized = batteryNoticeEmphasized(detection?.status, exitExplanation, exemptionGranted = false),
                        onOpenSettings = { onOpenSettings(SettingsTarget.BATTERY_OPTIMIZATION_LIST) },
                    )
                    else -> Unit
                }
            }

            // (e) The other active Intentions: read-only rows in intencionMedia (at most four: five are active at most).
            if (intentions != null && intentions.others.isNotEmpty() && HomeNotice.NoIntention !in notices) {
                Column {
                    intentions.others.forEach { text ->
                        ListRow(verticalArrangement = Arrangement.Center) {
                            Text(text, style = MaterialTheme.fugaText.intencionMedia, color = colors.texto)
                        }
                    }
                }
            }

            if (openFailed) {
                Text(stringResource(R.string.settings_open_failed), style = MaterialTheme.typography.bodyMedium, color = colors.texto)
            }
        }
    }
}

/**
 * An active Rato on Home (D32-N8): the Intention stays the protagonist (Fraunces, the screen heading), one line says where
 * and since when plus the whole minutes (one tappable row that opens the Rato screen), and "End the stay" is the one primary
 * action. The time is not a live region.
 */
@Composable
private fun ActiveRatoBlock(rato: HomeRato, onEnd: () -> Unit, onOpen: () -> Unit) {
    val colors = MaterialTheme.fugaColors
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text(
            rato.intentionText,
            style = MaterialTheme.fugaText.intencionDisplay,
            color = colors.texto,
            modifier = Modifier.semantics { heading() },
        )
        val time = ratoTimeText(rato.display)
        val line = if (rato.spaceName != null) {
            stringResource(R.string.home_rato_line_space, rato.spaceName, rato.startedAtLabel, time)
        } else {
            stringResource(R.string.home_rato_line_manual, rato.startedAtLabel, time)
        }
        val openLabel = stringResource(R.string.home_rato_open_label)
        Row(
            Modifier.fillMaxWidth().heightIn(min = TouchTarget).testTag(HOME_RATO_LINE_TAG)
                .clickable(role = Role.Button, onClickLabel = openLabel, onClick = onOpen),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(line, style = MaterialTheme.typography.bodyMedium, color = colors.textoSuave)
        }
        PrimaryAction(stringResource(R.string.rato_end), onEnd)
    }
}

/**
 * "Start a stay" (D32-N8): the TONAL secondary action. One active Intention starts at once; several open a bottom sheet whose
 * rows are the Intentions in Fraunces (at least 64 dp each). Nothing here is the primary action.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun StartRatoAction(choices: List<RatoChoice>, onStart: (Long) -> Unit) {
    var choosing by remember { mutableStateOf(false) }
    SecondaryAction(
        stringResource(R.string.rato_start),
        onClick = {
            when {
                choices.size == 1 -> onStart(choices.single().id)
                choices.size > 1 -> choosing = true
            }
        },
        modifier = Modifier.testTag(HOME_RATO_START_TAG),
    )
    if (choosing) {
        val colors = MaterialTheme.fugaColors
        ModalBottomSheet(
            onDismissRequest = { choosing = false },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
            containerColor = colors.superficieElevada,
            contentColor = colors.texto,
            shape = MaterialTheme.shapes.large,
        ) {
            Column(Modifier.fillMaxWidth().padding(horizontal = 20.dp).padding(bottom = 24.dp).testTag(HOME_RATO_SHEET_TAG)) {
                Text(
                    stringResource(R.string.rato_choose_title),
                    style = MaterialTheme.typography.titleMedium,
                    modifier = Modifier.padding(bottom = 8.dp).semantics { heading() },
                )
                choices.forEach { choice ->
                    // The whole row is one button; the Intention is its only text, so a screen reader says it once.
                    ListRow(
                        modifier = Modifier.clickable(role = Role.Button) {
                            choosing = false
                            onStart(choice.id)
                        },
                        verticalArrangement = Arrangement.Center,
                    ) {
                        Text(choice.text, style = MaterialTheme.fugaText.intencionMedia, color = colors.texto)
                    }
                }
            }
        }
    }
}

/** Notices drawn as quiet rows: never the filled action. */
private fun HomeNotice.isQuietRow(): Boolean = this == HomeNotice.BatteryHint || this == HomeNotice.ContinueSetup

/**
 * The battery notice is emphasized (explanation in a base surface plus the text action) only when it matters for detection:
 * Android restricted it, or the system stopped it, and the exemption is not granted. Otherwise it is one quiet line.
 * Owner-approved 28 Nov 2026 (F6). Pure, so it is tested without a screen.
 */
internal fun batteryNoticeEmphasized(status: DetectionStatus?, exit: ExitExplanation?, exemptionGranted: Boolean): Boolean =
    !exemptionGranted && (
        status == DetectionStatus.RESTRICTED ||
            (status == DetectionStatus.DETECTION_STOPPED && exit == ExitExplanation.SYSTEM_STOPPED)
        )

/**
 * "Continue setup" as a quiet row (F5): the whole row is one button, at least 48 dp, with the "N of M" note. It is never the
 * filled action. The label is the same words as the Settings entry.
 */
@Composable
private fun SetupRow(onClick: () -> Unit, count: String?, countDescription: String?) {
    val colors = MaterialTheme.fugaColors
    Row(
        Modifier.fillMaxWidth().heightIn(min = TouchTarget).clickable(role = Role.Button, onClick = onClick),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            stringResource(R.string.home_continue_action),
            style = MaterialTheme.typography.bodyLarge,
            color = colors.primario,
            modifier = Modifier.weight(1f),
        )
        if (count != null) {
            Text(
                count,
                style = MaterialTheme.typography.bodySmall,
                color = colors.textoSuave,
                modifier = Modifier.padding(start = 12.dp).semantics { if (countDescription != null) contentDescription = countDescription },
            )
        }
    }
}

/**
 * The battery notice (F6). Compact: one short line and the text action. Emphasized: the full explanation in a base surface
 * with its title and the text action. Never a filled button.
 */
@Composable
private fun BatteryNotice(emphasized: Boolean, onOpenSettings: () -> Unit) {
    val colors = MaterialTheme.fugaColors
    if (emphasized) {
        BaseSurface(modifier = Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
                stringResource(R.string.home_battery_title),
                style = MaterialTheme.typography.titleMedium,
                color = colors.texto,
                modifier = Modifier.semantics { heading() },
            )
            Text(stringResource(R.string.home_battery_body), style = MaterialTheme.typography.bodyMedium, color = colors.textoSuave)
            TertiaryAction(stringResource(R.string.home_battery_action), onOpenSettings)
        }
    } else {
        Column(Modifier.fillMaxWidth()) {
            Text(stringResource(R.string.home_battery_short), style = MaterialTheme.typography.bodyMedium, color = colors.textoSuave)
            TertiaryAction(stringResource(R.string.home_battery_action), onOpenSettings)
        }
    }
}

/** Empty state of Home (steering section 9): a title, one sentence and one action. The action is primary only when it leads. */
@Composable
private fun NoIntentionState(emphasis: ActionEmphasis, onWrite: () -> Unit) {
    val colors = MaterialTheme.fugaColors
    BaseSurface(modifier = Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text(
            stringResource(R.string.home_empty_title),
            style = MaterialTheme.typography.titleMedium,
            color = colors.texto,
            modifier = Modifier.semantics { heading() },
        )
        Text(stringResource(R.string.home_empty_body), style = MaterialTheme.typography.bodyMedium, color = colors.textoSuave)
        val text = stringResource(R.string.home_empty_action)
        if (emphasis == ActionEmphasis.Primary) PrimaryAction(text, onWrite) else SecondaryAction(text, onWrite)
    }
}

/**
 * One pending item as a quiet row (no surface): a heading with an optional count, one explanation and the action. The
 * action is filled only when [emphasis] is Primary; otherwise it is a text button (at least 48 dp).
 */
@Composable
private fun PendingItem(
    title: String,
    body: String,
    actionText: String,
    onAction: () -> Unit,
    emphasis: ActionEmphasis,
    count: String? = null,
    countDescription: String? = null,
) {
    val colors = MaterialTheme.fugaColors
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text(
                title,
                style = MaterialTheme.typography.titleMedium,
                color = colors.texto,
                modifier = Modifier.weight(1f).semantics { heading() },
            )
            if (count != null) {
                Text(
                    count,
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.textoSuave,
                    modifier = Modifier.padding(start = 12.dp).semantics { if (countDescription != null) contentDescription = countDescription },
                )
            }
        }
        Text(body, style = MaterialTheme.typography.bodyMedium, color = colors.textoSuave)
        if (emphasis == ActionEmphasis.Primary) PrimaryAction(actionText, onAction) else TertiaryAction(actionText, onAction)
    }
}

/** The detection area: exactly one of four states, always as a chip (dot plus text) with one explanation and the action (14.7). */
@Composable
private fun DetectionArea(
    status: DetectionStatus,
    exitExplanation: ExitExplanation?,
    startOutcome: StartOutcome?,
    emphasis: ActionEmphasis,
    onOpenSettings: (SettingsTarget) -> Unit,
    onStart: () -> Unit,
    onStop: () -> Unit,
) {
    val colors = MaterialTheme.fugaColors
    val chipText: String
    val body: String
    val actionText: String
    val onAction: () -> Unit
    when (status) {
        DetectionStatus.ACTIVE -> {
            chipText = stringResource(R.string.home_detection_active)
            body = stringResource(R.string.home_detection_active_body)
            actionText = stringResource(R.string.home_detection_stop_action)
            onAction = onStop
        }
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
            chipText = stringResource(R.string.home_detection_stopped)
            body = listOfNotNull(stringResource(R.string.home_detection_stopped_body), exitText, startText).joinToString("\n\n")
            actionText = stringResource(R.string.home_detection_start_action)
            onAction = onStart
        }
        DetectionStatus.RESTRICTED -> {
            chipText = stringResource(R.string.home_detection_restricted)
            body = stringResource(R.string.home_detection_restricted_body)
            actionText = stringResource(R.string.home_detection_restricted_action)
            onAction = { onOpenSettings(SettingsTarget.APP_DETAILS) }
        }
        DetectionStatus.PERMISSION_MISSING -> {
            chipText = stringResource(R.string.home_detection_inactive)
            body = stringResource(R.string.home_detection_inactive_body)
            actionText = stringResource(R.string.home_usage_action)
            onAction = { onOpenSettings(SettingsTarget.USAGE_ACCESS) }
        }
    }
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        StateChip(text = chipText, active = status == DetectionStatus.ACTIVE, icon = detectionGlyph(status), announceChanges = true)
        Text(body, style = MaterialTheme.typography.bodyMedium, color = colors.textoSuave)
        when (emphasis) {
            ActionEmphasis.Primary -> PrimaryAction(actionText, onAction)
            ActionEmphasis.Outlined -> OutlinedAction(actionText, onAction)
            ActionEmphasis.Tertiary -> TertiaryAction(actionText, onAction)
            ActionEmphasis.Secondary -> SecondaryAction(actionText, onAction)
        }
    }
}
