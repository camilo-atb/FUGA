package com.fuga.app.observedapps

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.error
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import app.fuga.domain.intentions.Intention
import com.fuga.app.R
import com.fuga.app.core.ui.FieldErrorMessage
import com.fuga.app.core.ui.ListRow
import com.fuga.app.core.ui.NoticeCard
import com.fuga.app.core.ui.fugaFieldShape
import com.fuga.app.core.ui.fugaTextFieldColors
import com.fuga.app.core.ui.ScreenHeading
import com.fuga.app.core.ui.SecondaryAction

/** Test tag of the Threshold field of an app (the label is the same for every app, so tests need the package). */
fun thresholdFieldTag(packageName: String) = "threshold_field_$packageName"

/**
 * Observed apps screen (R1, tasks 6.2 and 6.3): the list with name, icon and selected state, a Threshold per selected
 * app and an optional preferred Intention. State is always text (14.7); nothing is detected or observed yet.
 * The list is lazy so a long list stays smooth; the whole screen scrolls (200 % font).
 */
@Composable
fun ObservedAppsScreen(controller: ObservedAppsController) {
    val state by controller.state.collectAsState()
    LaunchedEffect(controller) { controller.load() }
    DisposableEffect(controller) { onDispose { controller.clearNotice() } }

    LazyColumn(
        modifier = Modifier.fillMaxWidth(),
        contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 24.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item { ScreenHeading(stringResource(R.string.title_observed_apps)) }
        item { Text(stringResource(R.string.body_observed_apps), style = MaterialTheme.typography.bodyLarge) }
        if (state.simulated) {
            item {
                NoticeCard(
                    title = stringResource(R.string.apps_simulated_label),
                    body = stringResource(R.string.apps_simulated_body),
                    modifier = Modifier.testTag("simulated_label"),
                )
            }
        }
        when (val load = state.load) {
            ObservedAppsLoad.Loading -> item {
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
                    CircularProgressIndicator(Modifier.size(24.dp))
                    Text(stringResource(R.string.apps_loading), style = MaterialTheme.typography.bodyMedium)
                }
            }
            ObservedAppsLoad.Failed -> item {
                NoticeCard(
                    title = stringResource(R.string.apps_load_failed_title),
                    body = stringResource(R.string.apps_load_failed_body),
                    actionText = stringResource(R.string.apps_retry),
                    onAction = controller::load,
                )
            }
            is ObservedAppsLoad.Ready -> {
                item { StatusLine(state.notice) }
                if (load.apps.isEmpty()) {
                    item {
                        NoticeCard(
                            title = stringResource(R.string.apps_empty_title),
                            body = stringResource(R.string.apps_empty_body),
                        )
                    }
                } else {
                    item {
                        Text(
                            stringResource(R.string.apps_list_heading),
                            style = MaterialTheme.typography.titleMedium,
                            modifier = Modifier.semantics { heading() },
                        )
                    }
                    items(load.apps, key = { it.packageName }) { row ->
                        AppItem(row, load.activeIntentions, state, controller)
                    }
                }
            }
        }
    }
}

/** Results and errors that are not about a field. Announced politely by screen readers. */
@Composable
private fun StatusLine(notice: ObservedAppsNotice?) {
    if (notice == null) return
    val text = when (notice) {
        ObservedAppsNotice.SELECTION_NOT_SAVED -> stringResource(R.string.apps_selection_not_saved)
        ObservedAppsNotice.NOT_COMPLETED -> stringResource(R.string.apps_not_completed)
        // Shown inside the card of the app, next to the button that was pressed (F-TB-5); not here, off screen.
        ObservedAppsNotice.THRESHOLD_SAVED -> return
        ObservedAppsNotice.INTENTION_NOT_ACTIVE -> stringResource(R.string.apps_intention_not_active)
    }
    Text(text, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite })
}

@Composable
private fun AppItem(
    row: AppRow,
    activeIntentions: List<Intention>,
    state: ObservedAppsUiState,
    controller: ObservedAppsController,
) {
    val observeCd = stringResource(R.string.apps_select_cd, row.label)
    val stateText = stringResource(if (row.selected) R.string.apps_state_selected else R.string.apps_state_unselected)
    val icon by produceState<ImageBitmap?>(null, row.packageName) { value = controller.icon(row.packageName)?.asImageBitmap() }
    ListRow {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 56.dp)
                    .toggleable(
                        value = row.selected,
                        enabled = !state.busy,
                        role = Role.Checkbox,
                        onValueChange = { controller.setSelected(row, it) },
                    )
                    // One name for the whole row (F-TB-2). The state is a state description, so the screen reader
                    // speaks a change of it by itself (F-TB-3); no separate announcement is made (owner, 15 Nov).
                    .semantics {
                        contentDescription = observeCd
                        stateDescription = stateText
                    },
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Checkbox(checked = row.selected, onCheckedChange = null)
                // Decorative: the name next to it says which app it is.
                icon?.let { Image(it, contentDescription = null, modifier = Modifier.size(40.dp)) }
                    ?: Spacer(Modifier.size(40.dp))
                Column(Modifier.weight(1f).clearAndSetSemantics { }) {
                    Text(row.label, style = MaterialTheme.typography.bodyLarge)
                    Text(stateText, style = MaterialTheme.typography.bodyMedium)
                }
            }
            if (row.selected) {
                ThresholdSection(row, state, controller)
                PreferredSection(row, activeIntentions, state.busy, controller)
            }
        }
    }
}

@Composable
private fun ThresholdSection(row: AppRow, state: ObservedAppsUiState, controller: ObservedAppsController) {
    val fieldError = state.thresholdError?.takeIf { it.packageName == row.packageName }
    val message = fieldError?.let { stringResource(R.string.apps_threshold_error, it.minMinutes, it.maxMinutes) }
    val fieldCd = stringResource(R.string.apps_threshold_field_cd, row.label)
    val saveCd = stringResource(R.string.apps_threshold_save_cd, row.label)
    val rangeHelp = controller.thresholdRange()
    val savedHere = state.notice == ObservedAppsNotice.THRESHOLD_SAVED && state.savedThresholdFor == row.packageName
    val focusManager = LocalFocusManager.current
    val keyboard = LocalSoftwareKeyboardController.current
    // F-TB-5: after a valid save the field gives up the input focus and the keyboard closes. A refusal keeps both.
    LaunchedEffect(savedHere) {
        if (savedHere) {
            focusManager.clearFocus()
            keyboard?.hide()
        }
    }
    OutlinedTextField(
        value = controller.thresholdText(row),
        onValueChange = { controller.onThresholdDraft(row.packageName, it) },
        label = { Text(stringResource(R.string.apps_threshold_label)) },
        supportingText = {
            // The error is a polite live region and replaces the help; the help is not announced on every keystroke.
            if (message != null) {
                FieldErrorMessage(message)
            } else {
                Text(stringResource(R.string.apps_threshold_help, rangeHelp.first, rangeHelp.second))
            }
        },
        isError = message != null,
        shape = fugaFieldShape(),
        colors = fugaTextFieldColors(),
        singleLine = true,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number, imeAction = ImeAction.Done),
        keyboardActions = KeyboardActions(onDone = { controller.saveThreshold(row) }),
        modifier = Modifier
            .fillMaxWidth()
            .testTag(thresholdFieldTag(row.packageName))
            // The reason is part of the field's own semantics, not only the generic "invalid input" (F-TB-1).
            .semantics {
                contentDescription = fieldCd
                if (message != null) error(message)
            },
    )
    SecondaryAction(
        stringResource(R.string.apps_threshold_save),
        { controller.saveThreshold(row) },
        Modifier.semantics { contentDescription = saveCd },
    )
    if (savedHere) {
        // Visible and polite: spoken when it appears, next to the button that was pressed (F-TB-5).
        Text(
            stringResource(R.string.apps_threshold_saved),
            style = MaterialTheme.typography.bodyMedium,
            modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
        )
    }
}

/** Radio group: None plus the ACTIVE Intentions only (1.8, D22). */
@Composable
private fun PreferredSection(row: AppRow, active: List<Intention>, busy: Boolean, controller: ObservedAppsController) {
    Text(
        stringResource(R.string.apps_pref_heading),
        style = MaterialTheme.typography.titleSmall,
        modifier = Modifier.semantics { heading() },
    )
    if (active.isEmpty()) {
        Text(stringResource(R.string.apps_pref_no_active), style = MaterialTheme.typography.bodyMedium)
        return
    }
    val noneCd = stringResource(R.string.apps_pref_none_cd, row.label)
    Column(Modifier.selectableGroup()) {
        PreferredOption(
            text = stringResource(R.string.apps_pref_none),
            description = noneCd,
            selected = row.preferredIntentionId == null,
            enabled = !busy,
        ) { controller.setPreferred(row, null) }
        active.forEach { intention ->
            PreferredOption(
                text = intention.text,
                description = stringResource(R.string.apps_pref_option_cd, row.label, intention.text),
                selected = row.preferredIntentionId == intention.id,
                enabled = !busy,
            ) { controller.setPreferred(row, intention.id) }
        }
    }
}

@Composable
private fun PreferredOption(text: String, description: String, selected: Boolean, enabled: Boolean, onSelect: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .selectable(selected = selected, enabled = enabled, role = Role.RadioButton, onClick = onSelect)
            .semantics { contentDescription = description },
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        RadioButton(selected = selected, onClick = null)
        // The description above already names the option (F-TB-2).
        Column(Modifier.clearAndSetSemantics { }) { Text(text, style = MaterialTheme.typography.bodyLarge) }
    }
}
