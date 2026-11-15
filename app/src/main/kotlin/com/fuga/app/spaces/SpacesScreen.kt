package com.fuga.app.spaces

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Card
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
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.error
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp
import com.fuga.app.R
import com.fuga.app.core.ui.NoticeCard
import com.fuga.app.core.ui.PrimaryAction
import com.fuga.app.core.ui.ScreenHeading
import com.fuga.app.core.ui.ScrollableScreen
import com.fuga.app.core.ui.SecondaryAction
import com.fuga.app.platform.nfc.NfcAvailability

/**
 * Spaces screen (R9, tasks 3.6 and 9.4, Increments F1 and F2): what NFC can do on this phone, registering a Space with
 * a tag (form, wait, outcome), how to hold a tag, what a Space does and does not mean, and the stored Spaces. Reading a
 * tag for an Arrival comes later. The NFC state is text, never color alone (14.7). The whole screen scrolls (200 % font).
 */
@Composable
fun SpacesScreen(controller: SpacesController) {
    val state by controller.state.collectAsState()
    val context = LocalContext.current
    LaunchedEffect(controller) { controller.load() }
    // The reader is wanted only while this screen is shown; leaving it cancels a wait (nothing was written).
    DisposableEffect(controller) {
        controller.onScreenShown()
        onDispose {
            controller.onScreenHidden()
            controller.clearNotice()
        }
    }

    ScrollableScreen {
        ScreenHeading(stringResource(R.string.title_spaces))
        Text(stringResource(R.string.body_spaces), style = MaterialTheme.typography.bodyLarge)
        NfcStateCard(state.nfc) { controller.openNfcSettings(context) }
        if (state.settingsNotOpened) {
            Text(stringResource(R.string.spaces_settings_not_opened), style = MaterialTheme.typography.bodyMedium)
        }
        RegistrationSection(state, controller)
        SpacesList(state.load, controller::load)
        SectionHeading(stringResource(R.string.spaces_help_heading))
        Text(stringResource(R.string.spaces_help_position), style = MaterialTheme.typography.bodyMedium)
        SectionHeading(stringResource(R.string.spaces_notes_heading))
        listOf(
            R.string.spaces_note_proximity,
            R.string.spaces_note_copy,
            R.string.spaces_note_content,
            R.string.spaces_note_screen_off,
        ).forEach { Text(stringResource(it), style = MaterialTheme.typography.bodyMedium) }
    }
}

/** The state is words (14.7). The settings action exists only when NFC is off (9.9). */
@Composable
private fun NfcStateCard(availability: NfcAvailability, onOpenSettings: () -> Unit) {
    val title = stringResource(R.string.spaces_nfc_title)
    when (availability) {
        NfcAvailability.NoHardware -> NoticeCard(title, stringResource(R.string.spaces_nfc_none))
        NfcAvailability.Disabled -> NoticeCard(
            title,
            stringResource(R.string.spaces_nfc_off),
            actionText = stringResource(R.string.spaces_nfc_open_settings),
            onAction = onOpenSettings,
        )
        NfcAvailability.Available -> NoticeCard(title, stringResource(R.string.spaces_nfc_on))
    }
}

@Composable
private fun SpacesList(load: SpacesLoad, onRetry: () -> Unit) {
    SectionHeading(stringResource(R.string.spaces_list_heading))
    when (load) {
        SpacesLoad.Loading -> Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
            CircularProgressIndicator(Modifier.size(24.dp))
            Text(stringResource(R.string.spaces_loading), style = MaterialTheme.typography.bodyMedium)
        }
        SpacesLoad.Failed -> NoticeCard(
            title = stringResource(R.string.spaces_load_failed_title),
            body = stringResource(R.string.spaces_load_failed_body),
            actionText = stringResource(R.string.spaces_retry),
            onAction = onRetry,
        )
        is SpacesLoad.Ready ->
            if (load.spaces.isEmpty()) {
                NoticeCard(stringResource(R.string.spaces_empty_title), stringResource(R.string.spaces_empty_body))
            } else {
                load.spaces.forEach { SpaceItem(it) }
            }
    }
}

@Composable
private fun SpaceItem(row: SpaceRow) {
    Card(modifier = Modifier.fillMaxWidth().semantics(mergeDescendants = true) { }) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(row.name, style = MaterialTheme.typography.bodyLarge)
            Text(
                row.intentionText?.let { stringResource(R.string.spaces_linked, it) } ?: stringResource(R.string.spaces_not_linked),
                style = MaterialTheme.typography.bodyMedium,
            )
        }
    }
}

@Composable
private fun SectionHeading(text: String) {
    Text(text, style = MaterialTheme.typography.titleMedium, modifier = Modifier.semantics { heading() })
}

/** Test tag of the Space name field. */
const val SPACE_NAME_FIELD_TAG = "space_name_field"

@Composable
private fun SpaceMessage.text(): String = stringResource(resId, *args.toTypedArray())

/** The register action, the form, the wait for a tag, or the outcome of the last attempt (R9, F2). */
@Composable
private fun RegistrationSection(state: SpacesUiState, controller: SpacesController) {
    when (val registration = state.registration) {
        is RegistrationUi.Waiting -> WaitingCard(registration, controller::cancelRegistration)
        is RegistrationUi.Writing -> NoticeCard(
            title = stringResource(R.string.spaces_waiting_title),
            body = stringResource(R.string.spaces_writing),
        )
        is RegistrationUi.Outcome -> OutcomeCard(registration, controller)
        RegistrationUi.None -> {
            val form = state.form
            when {
                form != null -> RegisterFormSection(form, state.options, controller)
                // NFC off or missing: the notice above already explains it and offers the settings action.
                state.nfc == NfcAvailability.Available -> PrimaryAction(stringResource(R.string.spaces_register), controller::startRegistering)
            }
        }
    }
}

@Composable
private fun RegisterFormSection(form: RegisterForm, options: List<IntentionOption>, controller: SpacesController) {
    val nameError = form.error?.takeIf { it.onNameField }?.message?.text()
    val otherError = form.error?.takeIf { !it.onNameField }?.message?.text()
    val rules = controller.rules
    // Same domain function the validation uses: visible characters = extended grapheme clusters.
    val count = remember(form.name, rules) { rules.visibleNameLength(form.name) }

    SectionHeading(stringResource(R.string.spaces_form_heading))
    OutlinedTextField(
        value = form.name,
        onValueChange = controller::onNameChange,
        label = { Text(stringResource(R.string.spaces_name_label)) },
        // A refusal replaces the counter; the typed text stays.
        supportingText = nameError?.let { message ->
            { Text(message, modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite }) }
        },
        isError = nameError != null,
        singleLine = true,
        keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences, imeAction = ImeAction.Done),
        keyboardActions = KeyboardActions(onDone = { controller.continueRegistration() }),
        modifier = Modifier
            .fillMaxWidth()
            .testTag(SPACE_NAME_FIELD_TAG)
            // Replaces the generic "invalid input" that the field announces by default (F-TB-1).
            .semantics { if (nameError != null) error(nameError) },
    )
    if (nameError == null) {
        // The counter is its own node, reachable by swiping, and not a live region (not spoken on every keystroke).
        Text(
            stringResource(R.string.spaces_name_counter, count, rules.nameMaxGraphemes),
            style = MaterialTheme.typography.bodySmall,
            modifier = Modifier.padding(start = 16.dp),
        )
    }

    SectionHeading(stringResource(R.string.spaces_intention_heading))
    Column(Modifier.selectableGroup()) {
        IntentionChoice(stringResource(R.string.spaces_intention_none), form.intentionId == null) { controller.onIntentionPick(null) }
        options.forEach { option ->
            IntentionChoice(option.text, form.intentionId == option.id) { controller.onIntentionPick(option.id) }
        }
    }
    Text(stringResource(R.string.spaces_intention_note), style = MaterialTheme.typography.bodySmall)
    if (otherError != null) {
        Text(otherError, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite })
    }
    PrimaryAction(stringResource(R.string.spaces_continue), controller::continueRegistration)
    SecondaryAction(stringResource(R.string.spaces_cancel), controller::cancelForm)
}

/** One radio row. The row is the only node with the text (it merges its children), so a reader says the name once (F-TB-2). */
@Composable
private fun IntentionChoice(text: String, selected: Boolean, onSelect: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .selectable(selected = selected, role = Role.RadioButton, onClick = onSelect),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        RadioButton(selected = selected, onClick = null)
        Text(text, style = MaterialTheme.typography.bodyLarge)
    }
}

@Composable
private fun WaitingCard(waiting: RegistrationUi.Waiting, onCancel: () -> Unit) {
    Card(modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            // Polite live region: announced once when the wait starts, not on every tick.
            Text(
                stringResource(R.string.spaces_waiting_title),
                style = MaterialTheme.typography.titleMedium,
                modifier = Modifier.semantics {
                    heading()
                    liveRegion = LiveRegionMode.Polite
                },
            )
            Text(stringResource(R.string.spaces_waiting_name, waiting.name), style = MaterialTheme.typography.bodyLarge)
            Text(stringResource(R.string.spaces_help_position), style = MaterialTheme.typography.bodyMedium)
            if (waiting.holdStill) {
                Text(
                    stringResource(R.string.spaces_hold_still),
                    style = MaterialTheme.typography.bodyMedium,
                    modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
                )
            }
            SecondaryAction(stringResource(R.string.spaces_cancel), onCancel)
        }
    }
}

@Composable
private fun OutcomeCard(outcome: RegistrationUi.Outcome, controller: SpacesController) {
    Card(modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
                outcome.message.text(),
                style = MaterialTheme.typography.bodyLarge,
                modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
            )
            when (outcome.action) {
                OutcomeAction.RETRY -> PrimaryAction(stringResource(R.string.spaces_action_retry), controller::retry)
                OutcomeAction.TRY_ANOTHER -> PrimaryAction(stringResource(R.string.spaces_action_try_another), controller::tryAnotherTag)
                OutcomeAction.NONE -> Unit
            }
            SecondaryAction(stringResource(R.string.spaces_action_close), controller::dismissOutcome)
        }
    }
}
