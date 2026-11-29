package com.fuga.app.spaces

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import com.fuga.app.core.theme.fugaColors
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import com.fuga.app.core.theme.fugaText
import com.fuga.app.core.ui.FugaIcons
import androidx.compose.material3.TextButton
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
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import com.fuga.app.platform.haptics.HapticArrivalFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.error
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp
import com.fuga.app.R
import com.fuga.app.core.ui.EmptyState
import com.fuga.app.core.ui.BaseSurface
import com.fuga.app.core.ui.DestructiveDialogButton
import com.fuga.app.core.ui.FieldErrorMessage
import com.fuga.app.core.ui.ListRow
import com.fuga.app.core.ui.OverflowItem
import com.fuga.app.core.ui.OverflowMenu
import com.fuga.app.core.ui.fugaFieldShape
import com.fuga.app.core.ui.fugaTextFieldColors
import com.fuga.app.core.ui.NoticeCard
import app.fuga.domain.spaces.SpaceRules
import com.fuga.app.core.ui.PrimaryAction
import com.fuga.app.core.ui.ScreenHeading
import com.fuga.app.core.ui.ScrollableScreen
import com.fuga.app.core.ui.SecondaryAction
import com.fuga.app.platform.nfc.NfcAvailability

/**
 * Spaces screen (R9, tasks 3.6 and 9.4, Increments F1 and F2): what NFC can do on this phone, registering a Space with
 * a tag (form, wait, outcome), how to hold a tag, what a Space does and does not mean, and the stored Spaces. A read of a
 * registered tag shows a short "arrival noted" message (B3). The NFC state is text, never color alone (14.7). The whole screen scrolls (200 % font).
 */
@Composable
fun SpacesScreen(controller: SpacesController, haptics: HapticArrivalFeedback? = null) {
    val state by controller.state.collectAsState()
    val context = LocalContext.current
    // The haptic confirmation of a recorded Arrival is delivered through this view, once (see HapticArrivalFeedback).
    val view = LocalView.current
    DisposableEffect(haptics, view) {
        haptics?.attach(view)
        onDispose { haptics?.detach(view) }
    }
    LaunchedEffect(controller) { controller.load() }
    // The reader is wanted only while this screen is shown; leaving it cancels a wait (nothing was written).
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    DisposableEffect(controller) {
        controller.onScreenShown()
        onDispose {
            // A disposal caused by the Activity being destroyed must not wipe a tag result meant for a newer instance.
            controller.onScreenHidden(activityGoingAway = lifecycle.currentState == Lifecycle.State.DESTROYED)
            controller.clearNotice()
        }
    }

    // F10: the Arrival card is an overlay at the bottom of the content area, so showing it never moves the list.
    Box(Modifier.fillMaxSize()) {
    ScrollableScreen {
        ScreenHeading(stringResource(R.string.title_spaces))
        Text(stringResource(R.string.body_spaces), style = MaterialTheme.typography.bodyLarge)
        NfcStateCard(state.nfc) { controller.openNfcSettings(context) }
        if (state.settingsNotOpened) {
            Text(stringResource(R.string.spaces_settings_not_opened), style = MaterialTheme.typography.bodyMedium)
        }
        state.readResult?.let { ReadResultCard(it, controller::dismissReadResult) }
        RegistrationSection(state, controller)
        SpacesList(state, controller)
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
    state.arrivalNotice?.let {
        ArrivalNotice(
            message = it,
            offerRato = state.ratoOffer != null,
            onStartRato = controller::acceptRatoOffer,
            onSkipRato = controller::declineRatoOffer,
            modifier = Modifier.align(Alignment.BottomCenter).padding(horizontal = 20.dp, vertical = 20.dp),
        )
    }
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
        // F9: nothing to act on, so no card: one quiet line keeps the information without taking space.
        NfcAvailability.Available -> Text(
            stringResource(R.string.spaces_nfc_on),
            style = MaterialTheme.fugaText.nota,
            color = MaterialTheme.fugaColors.textoSuave,
            modifier = Modifier.testTag(NFC_ON_LINE_TAG),
        )
    }
}

@Composable
private fun SpacesList(state: SpacesUiState, controller: SpacesController) {
    val load = state.load
    val onRetry = controller::load
    SectionHeading(stringResource(R.string.spaces_list_heading))
    // A notice about a Space that still exists is shown in its card. This one is about a Space that is gone (deleted)
    // or a delete that was not completed, so it is shown where the list starts, still as a polite live region.
    if (state.noticeSpaceId == null) state.notice?.let { Notice(it) }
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
                EmptyState(stringResource(R.string.spaces_empty_title), stringResource(R.string.spaces_empty_body))
            } else {
                load.spaces.forEachIndexed { index, row ->
                    if (index > 0) SpaceDivider()
                    SpaceItem(row, state, controller)
                }
            }
    }
    if (state.edit is SpaceEdit.ConfirmDelete) DeleteDialog(controller)
}

/** The result of an edit, in a polite live region. */
@Composable
private fun Notice(message: SpaceMessage) {
    Text(
        message.text(),
        style = MaterialTheme.typography.bodyMedium,
        modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
    )
}

@Composable
private fun SectionHeading(text: String) {
    Text(text, style = MaterialTheme.typography.titleMedium, modifier = Modifier.semantics { heading() })
}

/** Test tag of the Arrival confirmation card (overlay). */
const val ARRIVAL_NOTICE_TAG = "arrival_notice"

/** Test tags of the two actions of the Arrival card offer (D32-N2). */
const val ARRIVAL_OFFER_START_TAG = "arrival_offer_start"
const val ARRIVAL_OFFER_SKIP_TAG = "arrival_offer_skip"

/** Test tag of the Space name field. */
const val SPACE_NAME_FIELD_TAG = "space_name_field"

/** Test tag of a Space card: this prefix followed by the Space id. */
const val SPACE_CARD_TAG_PREFIX = "space_card_"

/** Test tag of the quiet "NFC is on" line (F9). */
const val NFC_ON_LINE_TAG = "nfc_on_line"

/** Test tag of the divider between two Space rows (decorative, F9). */
const val SPACE_DIVIDER_TAG = "space_divider"

/** Test tag of the sprout glyph shown only when a Space has a linked Intention (F9). */
const val SPACE_INTENTION_ICON_TAG = "space_intention_icon"

/** Test tag of the Intention line of a Space row. */
const val SPACE_INTENTION_LINE_TAG = "space_intention_line"

/** Test tag of the rename field of a Space row. */
const val SPACE_RENAME_FIELD_TAG = "space_rename_field"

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
                state.nfc == NfcAvailability.Available -> {
                    PrimaryAction(stringResource(R.string.spaces_register), controller::startRegistering)
                    // At the maximum the action stays, but it only says why nothing opened.
                    state.limitMessage?.let {
                        Text(
                            it.text(),
                            style = MaterialTheme.typography.bodyMedium,
                            modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun RegisterFormSection(form: RegisterForm, options: List<IntentionOption>, controller: SpacesController) {
    val nameError = form.error?.takeIf { it.onNameField }?.message?.text()
    val otherError = form.error?.takeIf { !it.onNameField }?.message?.text()
    SectionHeading(stringResource(R.string.spaces_form_heading))
    NameField(form.name, nameError, controller.rules, SPACE_NAME_FIELD_TAG, controller::onNameChange, controller::continueRegistration)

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

/**
 * Name field with its grapheme counter. A refusal replaces the counter by the message in a polite live region and sets
 * the field's error semantics (F-TB-1); the typed text stays. The counter is its own node and not a live region.
 */
@Composable
private fun NameField(
    name: String,
    nameError: String?,
    rules: SpaceRules,
    tag: String,
    onChange: (String) -> Unit,
    onDone: () -> Unit,
) {
    // Same domain function the validation uses: visible characters = extended grapheme clusters.
    val count = remember(name, rules) { rules.visibleNameLength(name) }
    OutlinedTextField(
        value = name,
        onValueChange = onChange,
        label = { Text(stringResource(R.string.spaces_name_label)) },
        supportingText = nameError?.let { message -> { FieldErrorMessage(message) } },
        isError = nameError != null,
        shape = fugaFieldShape(),
        colors = fugaTextFieldColors(),
        singleLine = true,
        keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences, imeAction = ImeAction.Done),
        keyboardActions = KeyboardActions(onDone = { onDone() }),
        modifier = Modifier
            .fillMaxWidth()
            .testTag(tag)
            // Replaces the generic "invalid input" that the field announces by default (F-TB-1).
            .semantics { if (nameError != null) error(nameError) },
    )
    if (nameError == null) {
        Text(
            stringResource(R.string.spaces_name_counter, count, rules.nameMaxGraphemes),
            style = MaterialTheme.typography.bodySmall,
            modifier = Modifier.padding(start = 16.dp),
        )
    }
}

/**
 * The confirmation of a Recognized read (9.4): a short message in a polite live region. Not a notification, no action,
 * nothing to dismiss: the controller removes it after about 3 s (F10, owner-approved 28 Nov 2026). It is drawn over the
 * content at the bottom (tonal `superficieElevada`, no shadow, not clickable) and says the arrival was noted, never that
 * anything was done.
 */
@Composable
private fun ArrivalNotice(
    message: SpaceMessage,
    offerRato: Boolean,
    onStartRato: () -> Unit,
    onSkipRato: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = MaterialTheme.fugaColors
    Surface(
        modifier = modifier.widthIn(max = 560.dp).fillMaxWidth().testTag(ARRIVAL_NOTICE_TAG),
        shape = RoundedCornerShape(20.dp),
        color = colors.superficieElevada,
        contentColor = colors.texto,
        tonalElevation = 0.dp,
        shadowElevation = 0.dp,
    ) {
        Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
            Row(horizontalArrangement = Arrangement.spacedBy(16.dp), verticalAlignment = Alignment.CenterVertically) {
                // Keyed to the notice: the ring plays once per shown notice (never on a plain recomposition).
                key(message) { ArrivalRing() }
                Text(
                    message.text(),
                    style = MaterialTheme.typography.bodyLarge,
                    modifier = Modifier.weight(1f).semantics { liveRegion = LiveRegionMode.Polite },
                )
            }
            if (offerRato) {
                // D32-N2: two actions of the same size and weight, neither primary and neither required.
                SecondaryAction(stringResource(R.string.rato_start), onStartRato, Modifier.testTag(ARRIVAL_OFFER_START_TAG))
                SecondaryAction(stringResource(R.string.rato_skip_start), onSkipRato, Modifier.testTag(ARRIVAL_OFFER_SKIP_TAG))
            }
        }
    }
}

/** The result of a tag read outside a registration (F3). Neutral wording, polite live region, no action but Close. */
@Composable
private fun ReadResultCard(message: SpaceMessage, onClose: () -> Unit) {
    BaseSurface(modifier = Modifier.fillMaxWidth()) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
                message.text(),
                style = MaterialTheme.typography.bodyLarge,
                modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
            )
            SecondaryAction(stringResource(R.string.spaces_action_close), onClose)
        }
    }
}

/** One Space with its actions. The text block is one node (name spoken once); each action says the name once. */
@Composable
private fun SpaceItem(row: SpaceRow, state: SpacesUiState, controller: SpacesController) {
    val edit = state.edit?.takeIf { it.spaceId == row.id }
    val noticeHere = state.notice?.takeIf { state.noticeSpaceId == row.id }
    val renamedHere = noticeHere?.resId == R.string.spaces_renamed
    val focusManager = LocalFocusManager.current
    val keyboard = LocalSoftwareKeyboardController.current
    // After a valid rename the field gives up the input focus and the keyboard closes (as F-TB-5). A refusal keeps both.
    LaunchedEffect(renamedHere) {
        if (renamedHere) {
            focusManager.clearFocus()
            keyboard?.hide()
        }
    }
    val colors = MaterialTheme.fugaColors
    val renameCd = stringResource(R.string.spaces_action_rename_desc, row.name)
    val relinkCd = stringResource(R.string.spaces_action_relink_desc, row.name)
    val deleteCd = stringResource(R.string.spaces_action_delete_desc, row.name)
    val moreCd = stringResource(R.string.more_actions_for_cd, row.name)
    ListRow(modifier = Modifier.testTag(SPACE_CARD_TAG_PREFIX + row.id).padding(vertical = 12.dp)) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                // The three actions live in the overflow menu and are also custom actions of the name block (TalkBack).
                Column(
                    Modifier.weight(1f).semantics(mergeDescendants = true) {
                        customActions = listOf(
                            CustomAccessibilityAction(renameCd) { controller.startRename(row.id); true },
                            CustomAccessibilityAction(relinkCd) { controller.startRelink(row.id); true },
                            CustomAccessibilityAction(deleteCd) { controller.askDelete(row.id); true },
                        )
                    },
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    // Written by the person: Fraunces, in full (no maxLines, no ellipsis).
                    Text(row.name, style = MaterialTheme.fugaText.intencionMedia, color = colors.texto)
                    if (row.intentionText != null) {
                        // Violet only for the Intention: sprout glyph and text in `intencion`.
                        Row(
                            Modifier.testTag(SPACE_INTENTION_LINE_TAG),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(
                                FugaIcons.SproutOutlined,
                                contentDescription = null,
                                tint = colors.intencion,
                                modifier = Modifier.size(18.dp).testTag(SPACE_INTENTION_ICON_TAG),
                            )
                            Text(
                                stringResource(R.string.spaces_linked, row.intentionText),
                                style = MaterialTheme.typography.bodyMedium,
                                color = colors.intencion,
                            )
                        }
                    } else {
                        Text(
                            stringResource(R.string.spaces_not_linked),
                            style = MaterialTheme.typography.bodyMedium,
                            color = colors.textoSuave,
                        )
                    }
                }
                OverflowMenu(
                    contentDescription = moreCd,
                    items = listOf(
                        OverflowItem(
                            label = stringResource(R.string.spaces_action_rename),
                            onClick = { controller.startRename(row.id) },
                            description = renameCd,
                        ),
                        OverflowItem(
                            label = stringResource(R.string.spaces_action_relink),
                            onClick = { controller.startRelink(row.id) },
                            description = relinkCd,
                        ),
                        OverflowItem(
                            label = stringResource(R.string.spaces_action_delete),
                            onClick = { controller.askDelete(row.id) },
                            description = deleteCd,
                            destructive = true,
                        ),
                    ),
                )
            }
            when (edit) {
                is SpaceEdit.Rename -> RenamePanel(edit, controller)
                is SpaceEdit.Relink -> RelinkPanel(edit, row, state.options, controller)
                is SpaceEdit.ConfirmDelete, null -> Unit
            }
            if (noticeHere != null) Notice(noticeHere)
        }
    }
}

/** A 1 dp `contorno` line between two rows. Decorative: no semantics beyond the test tag. */
@Composable
private fun SpaceDivider() {
    HorizontalDivider(thickness = 1.dp, color = MaterialTheme.fugaColors.contorno, modifier = Modifier.testTag(SPACE_DIVIDER_TAG))
}

@Composable
private fun RenamePanel(edit: SpaceEdit.Rename, controller: SpacesController) {
    val nameError = edit.error?.takeIf { it.onNameField }?.message?.text()
    val otherError = edit.error?.takeIf { !it.onNameField }?.message?.text()
    SectionHeading(stringResource(R.string.spaces_rename_heading))
    NameField(edit.name, nameError, controller.rules, SPACE_RENAME_FIELD_TAG, controller::onRenameChange, controller::saveRename)
    if (otherError != null) {
        Text(otherError, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite })
    }
    PrimaryAction(stringResource(R.string.spaces_rename_save), controller::saveRename)
    SecondaryAction(stringResource(R.string.spaces_cancel), controller::cancelEdit)
}

/** "No Intention", the active Intentions without a Space, and the one linked now (selected). Choosing writes at once. */
@Composable
private fun RelinkPanel(edit: SpaceEdit.Relink, row: SpaceRow, free: List<IntentionOption>, controller: SpacesController) {
    val choices = listOfNotNull(row.intentionId?.let { IntentionOption(it, row.intentionText.orEmpty()) }) + free
    SectionHeading(stringResource(R.string.spaces_intention_heading))
    Column(Modifier.selectableGroup()) {
        IntentionChoice(stringResource(R.string.spaces_intention_none), row.intentionId == null) { controller.chooseIntention(null) }
        choices.forEach { option ->
            IntentionChoice(option.text, row.intentionId == option.id) { controller.chooseIntention(option.id) }
        }
    }
    edit.error?.let {
        Text(it.text(), style = MaterialTheme.typography.bodyMedium, modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite })
    }
    SecondaryAction(stringResource(R.string.spaces_action_close), controller::cancelEdit)
}

@Composable
private fun DeleteDialog(controller: SpacesController) {
    AlertDialog(
        onDismissRequest = controller::cancelEdit,
        title = { Text(stringResource(R.string.spaces_delete_title)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(stringResource(R.string.spaces_delete_body))
                // A6, 9.8: the Arrivals already noted stay.
                Text(stringResource(R.string.spaces_delete_arrivals_kept))
            }
        },
        confirmButton = { DestructiveDialogButton(stringResource(R.string.spaces_delete_confirm), controller::confirmDelete) },
        dismissButton = { TextButton(onClick = controller::cancelEdit) { Text(stringResource(R.string.spaces_cancel)) } },
    )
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
    BaseSurface(modifier = Modifier.fillMaxWidth()) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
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
    BaseSurface(modifier = Modifier.fillMaxWidth()) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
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
