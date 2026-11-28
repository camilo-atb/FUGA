package com.fuga.app.settings

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.error
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import app.fuga.domain.limits.LimitEdits
import app.fuga.domain.limits.PauseChoice
import app.fuga.domain.model.DomainDefaults
import app.fuga.domain.model.SettingsProblem
import com.fuga.app.R
import com.fuga.app.core.theme.fugaColors
import com.fuga.app.core.ui.FieldErrorMessage
import com.fuga.app.core.ui.SecondaryAction
import com.fuga.app.core.ui.TertiaryAction
import com.fuga.app.core.ui.TouchTarget

const val LIMITS_CAP_TAG_PREFIX = "limits_cap_"
const val LIMITS_QUIET_CHANGE_TAG = "limits_quiet_change"
const val LIMITS_QUIET_SAVE_TAG = "limits_quiet_save"
const val LIMITS_THRESHOLDS_TAG = "limits_thresholds"
const val LIMITS_RESTORE_TAG = "limits_restore"
const val PAUSE_START_TAG = "pause_start"
const val PAUSE_CANCEL_TAG = "pause_cancel"

/** Minutes between the selectable quiet-edge minutes (the minute stepper offers 00, 15, 30 and 45). */
private const val MINUTE_STEP = 15

/** The Person-chosen Pause choices the selector offers: only in-range values (15 to 240 minutes) and the end of the day. */
private val PauseOptions: List<Pair<PauseChoice, Int>> = listOf(
    PauseChoice.Minutes(15) to R.string.settings_pause_option_15,
    PauseChoice.Minutes(30) to R.string.settings_pause_option_30,
    PauseChoice.Minutes(60) to R.string.settings_pause_option_60,
    PauseChoice.Minutes(120) to R.string.settings_pause_option_120,
    PauseChoice.Minutes(240) to R.string.settings_pause_option_240,
    PauseChoice.EndOfDay to R.string.settings_pause_option_day,
)
private const val DEFAULT_PAUSE_INDEX = 2

/**
 * The "Limits" part of Settings (task 8.7, requirements 8.5, 8.6, 8.10, 8.11, 8.13 to 8.15), stateless. It edits the NORMAL
 * profile only: the daily cap and the quiet window, never a way to turn a limit off. "Later" and the spacing rule are fixed
 * text. There is no primary (filled) action here: the actions are secondary or text-only. The Demo profile is not shown here.
 *
 * @param quietProblems validates a proposed quiet window without saving it (the same rule set as the save).
 * @param onSaveQuiet saves a window and returns the refusal reasons (empty: accepted).
 */
@Composable
fun LimitsSection(
    state: LimitsUiState,
    pause: PauseLine?,
    pauseFailed: Boolean,
    quietProblems: (Int, Int) -> List<SettingsProblem>,
    onCap: (Int) -> Unit,
    onSaveQuiet: (Int, Int) -> List<SettingsProblem>,
    onOpenThresholds: () -> Unit,
    onRequestRestore: () -> Unit,
    onCancelRestore: () -> Unit,
    onConfirmRestore: () -> Unit,
    onStartPause: (PauseChoice) -> Unit,
    onCancelPause: () -> Unit,
) {
    val colors = MaterialTheme.fugaColors
    val saved = state.saved
    var showQuiet by rememberSaveable { mutableStateOf(false) }
    Column(Modifier.fillMaxWidth().padding(top = 24.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(stringResource(R.string.settings_limits_heading), style = MaterialTheme.typography.titleLarge, modifier = Modifier.semantics { heading() })

        // --- Daily cap ---
        Text(stringResource(R.string.settings_limits_cap_label), style = MaterialTheme.typography.titleMedium)
        Text(stringResource(R.string.settings_limits_cap_hint), style = MaterialTheme.typography.bodyMedium, color = colors.textoSuave)
        val capError = if (state.capProblems.isNotEmpty()) stringResource(R.string.settings_limits_error_cap) else null
        Column(Modifier.semantics { if (capError != null) error(capError) }) {
            Row(Modifier.fillMaxWidth().selectableGroup(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                for (n in 1..6) {
                    CapOption(n, selected = n == saved.dailyCap, modifier = Modifier.weight(1f)) { onCap(n) }
                }
            }
            if (capError != null) FieldErrorMessage(capError)
        }

        // --- Quiet hours ---
        Spacer(Modifier.height(8.dp))
        Text(stringResource(R.string.settings_limits_quiet_label), style = MaterialTheme.typography.titleMedium)
        val start = quietEdge(saved.quietStart.hour, saved.quietStart.minute)
        val end = quietEdge(saved.quietEnd.hour, saved.quietEnd.minute)
        val quietDescription = stringResource(R.string.settings_limits_quiet_value_cd, start, end)
        Text(
            stringResource(R.string.settings_limits_quiet_value, start, end),
            style = MaterialTheme.typography.bodyLarge,
            modifier = Modifier.semantics { contentDescription = quietDescription }.testTag("limits_quiet_value"),
        )
        SecondaryAction(stringResource(R.string.settings_limits_quiet_change), { showQuiet = true }, Modifier.testTag(LIMITS_QUIET_CHANGE_TAG))
        if (state.saveFailed) FieldErrorMessage(stringResource(R.string.settings_limits_failed))
        if (state.restoreDone) {
            Text(
                stringResource(R.string.settings_limits_restore_done),
                style = MaterialTheme.typography.bodyMedium,
                modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
            )
        }

        // --- Fixed information (not editable) ---
        Spacer(Modifier.height(8.dp))
        Text(pluralStringResource(R.plurals.settings_limits_later_info, DomainDefaults.LATER_PAUSE_MINUTES, DomainDefaults.LATER_PAUSE_MINUTES), style = MaterialTheme.typography.bodyMedium, color = colors.textoSuave)
        Text(stringResource(R.string.settings_limits_rejections_info, DomainDefaults.REJECTIONS_BEFORE_SPACING), style = MaterialTheme.typography.bodyMedium, color = colors.textoSuave)

        // --- Thresholds per app ---
        Spacer(Modifier.height(8.dp))
        TertiaryAction(stringResource(R.string.settings_limits_thresholds), onOpenThresholds, Modifier.testTag(LIMITS_THRESHOLDS_TAG))
        Text(stringResource(R.string.settings_limits_thresholds_hint), style = MaterialTheme.typography.bodyMedium, color = colors.textoSuave)

        // --- Restore defaults ---
        TertiaryAction(stringResource(R.string.settings_limits_restore), onRequestRestore, Modifier.testTag(LIMITS_RESTORE_TAG))

        // --- Person-chosen Pause ---
        Spacer(Modifier.height(16.dp))
        Text(stringResource(R.string.settings_pause_heading), style = MaterialTheme.typography.titleLarge, modifier = Modifier.semantics { heading() })
        if (pause != null) {
            Text(
                pauseLineText(pause),
                style = MaterialTheme.typography.bodyLarge,
                modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite }.testTag("pause_active_line"),
            )
            TertiaryAction(stringResource(R.string.settings_pause_cancel), onCancelPause, Modifier.testTag(PAUSE_CANCEL_TAG))
        }
        Text(stringResource(R.string.settings_pause_explain), style = MaterialTheme.typography.bodyMedium, color = colors.textoSuave)
        var selectedPause by rememberSaveable { mutableIntStateOf(DEFAULT_PAUSE_INDEX) }
        Column(Modifier.selectableGroup()) {
            PauseOptions.forEachIndexed { index, (_, labelRes) ->
                Row(
                    Modifier.fillMaxWidth().heightIn(min = TouchTarget).selectable(
                        selected = index == selectedPause,
                        onClick = { selectedPause = index },
                        role = Role.RadioButton,
                    ).testTag("pause_option_$index"),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    RadioButton(selected = index == selectedPause, onClick = null)
                    Spacer(Modifier.width(12.dp))
                    Text(stringResource(labelRes), style = MaterialTheme.typography.bodyLarge)
                }
            }
        }
        SecondaryAction(stringResource(R.string.settings_pause_start), { onStartPause(PauseOptions[selectedPause].first) }, Modifier.testTag(PAUSE_START_TAG))
        if (pauseFailed) FieldErrorMessage(stringResource(R.string.settings_pause_failed))
    }

    if (showQuiet) {
        QuietHoursDialog(
            initialStartMin = LimitEdits.minuteOf(saved.quietStart),
            initialEndMin = LimitEdits.minuteOf(saved.quietEnd),
            problems = quietProblems,
            onSave = { s, e ->
                val refused = onSaveQuiet(s, e)
                if (refused.isEmpty()) showQuiet = false
            },
            onDismiss = { showQuiet = false },
        )
    }
    if (state.confirmingRestore) {
        // Exactly two options. Dismissing (back, outside tap) is the same as Cancel.
        val d = app.fuga.domain.model.LimitsSettings()
        AlertDialog(
            onDismissRequest = onCancelRestore,
            title = { Text(stringResource(R.string.settings_limits_restore_title)) },
            text = {
                Text(
                    pluralStringResource(
                        R.plurals.settings_limits_restore_body, d.dailyCap, d.dailyCap,
                        quietEdge(d.quietStart.hour, d.quietStart.minute), quietEdge(d.quietEnd.hour, d.quietEnd.minute),
                    ),
                )
            },
            confirmButton = { TextButton(onClick = onConfirmRestore, modifier = Modifier.heightIn(min = TouchTarget)) { Text(stringResource(R.string.settings_limits_restore_confirm)) } },
            dismissButton = { TextButton(onClick = onCancelRestore, modifier = Modifier.heightIn(min = TouchTarget)) { Text(stringResource(R.string.settings_limits_restore_cancel)) } },
        )
    }
}

/** One daily-cap choice: at least 48 dp, a radio role, and the selected one is bold with a thicker border (not color alone). */
@Composable
private fun CapOption(n: Int, selected: Boolean, modifier: Modifier, onClick: () -> Unit) {
    val colors = MaterialTheme.fugaColors
    val description = pluralStringResource(R.plurals.settings_limits_cap_option_cd, n, n)
    Surface(
        modifier = modifier.heightIn(min = TouchTarget).testTag("$LIMITS_CAP_TAG_PREFIX$n")
            .selectable(selected = selected, onClick = onClick, role = Role.RadioButton)
            .semantics { contentDescription = description },
        shape = MaterialTheme.shapes.extraSmall,
        color = if (selected) colors.primarioSuave else colors.superficie,
        contentColor = if (selected) colors.sobrePrimarioSuave else colors.texto,
        border = BorderStroke(if (selected) 2.dp else 1.dp, if (selected) colors.primario else colors.contornoCampo),
    ) {
        Box(Modifier.heightIn(min = TouchTarget), contentAlignment = Alignment.Center) {
            Text(n.toString(), style = MaterialTheme.typography.titleMedium, fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal)
        }
    }
}

/**
 * Edits the quiet window with hour and minute steppers (minutes in steps of 15). The draft is live: the reasons of a refusal
 * show next to the End fields as the Person edits, and "Save" with a refused window keeps the dialog open and the saved
 * window unchanged (8.11).
 */
@Composable
private fun QuietHoursDialog(
    initialStartMin: Int,
    initialEndMin: Int,
    problems: (Int, Int) -> List<SettingsProblem>,
    onSave: (Int, Int) -> Unit,
    onDismiss: () -> Unit,
) {
    var startMin by rememberSaveable { mutableIntStateOf(initialStartMin) }
    var endMin by rememberSaveable { mutableIntStateOf(initialEndMin) }
    val found = problems(startMin, endMin)
    val message = when {
        SettingsProblem.QUIET_START_EQUALS_END in found -> stringResource(R.string.settings_limits_error_same)
        SettingsProblem.QUIET_LENGTH_OUT_OF_RANGE in found -> stringResource(R.string.settings_limits_error_length)
        else -> null
    }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.settings_limits_quiet_title)) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(stringResource(R.string.settings_limits_quiet_help), style = MaterialTheme.typography.bodyMedium)
                EdgeEditor(
                    label = stringResource(R.string.settings_limits_quiet_start),
                    minuteOfDay = startMin,
                    hourName = stringResource(R.string.settings_limits_start_hour),
                    minuteName = stringResource(R.string.settings_limits_start_minute),
                    tag = "start",
                    onChange = { startMin = it },
                )
                Column(Modifier.semantics { if (message != null) error(message) }) {
                    EdgeEditor(
                        label = stringResource(R.string.settings_limits_quiet_end),
                        minuteOfDay = endMin,
                        hourName = stringResource(R.string.settings_limits_end_hour),
                        minuteName = stringResource(R.string.settings_limits_end_minute),
                        tag = "end",
                        onChange = { endMin = it },
                    )
                    if (message != null) FieldErrorMessage(message)
                }
            }
        },
        confirmButton = {
            TextButton(onClick = { onSave(startMin, endMin) }, modifier = Modifier.heightIn(min = TouchTarget).testTag(LIMITS_QUIET_SAVE_TAG)) {
                Text(stringResource(R.string.settings_limits_quiet_save))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, modifier = Modifier.heightIn(min = TouchTarget)) { Text(stringResource(R.string.settings_limits_quiet_cancel)) }
        },
    )
}

@Composable
private fun EdgeEditor(label: String, minuteOfDay: Int, hourName: String, minuteName: String, tag: String, onChange: (Int) -> Unit) {
    val hour = minuteOfDay / 60
    val minute = minuteOfDay % 60
    Column {
        Text(label, style = MaterialTheme.typography.titleMedium, modifier = Modifier.semantics { heading() })
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(16.dp)) {
            Stepper(
                value = twoDigits(hour), name = hourName, tag = "${tag}_hour",
                onMore = { onChange((((hour + 1) % 24) * 60) + minute) },
                onLess = { onChange((((hour + 23) % 24) * 60) + minute) },
            )
            Stepper(
                value = twoDigits(minute), name = minuteName, tag = "${tag}_minute",
                onMore = { onChange(hour * 60 + (minute + MINUTE_STEP) % 60) },
                onLess = { onChange(hour * 60 + (minute + 60 - MINUTE_STEP) % 60) },
            )
        }
    }
}

private fun twoDigits(n: Int): String = String.format(java.util.Locale.ROOT, "%02d", n)

/** A value with an increase and a decrease button, each at least 48 x 48 dp. The value is read with its own name. */
@Composable
private fun Stepper(value: String, name: String, tag: String, onMore: () -> Unit, onLess: () -> Unit) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        IconButton(onClick = onMore, modifier = Modifier.size(TouchTarget).testTag("${tag}_more")) {
            Icon(Icons.Filled.KeyboardArrowUp, contentDescription = stringResource(R.string.settings_limits_step_more, name))
        }
        Text(value, style = MaterialTheme.typography.titleLarge, modifier = Modifier.testTag("${tag}_value"))
        IconButton(onClick = onLess, modifier = Modifier.size(TouchTarget).testTag("${tag}_less")) {
            Icon(Icons.Filled.KeyboardArrowDown, contentDescription = stringResource(R.string.settings_limits_step_less, name))
        }
    }
}
