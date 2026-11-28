package com.fuga.app.intentions

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.error
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp
import app.fuga.domain.intentions.Intention
import app.fuga.domain.model.TextRules
import app.fuga.domain.validation.IntentionValidator
import com.fuga.app.R
import com.fuga.app.core.ui.EmptyState
import com.fuga.app.core.ui.NoticeCard
import com.fuga.app.core.ui.PrimaryAction
import com.fuga.app.core.ui.ScreenHeading
import com.fuga.app.core.ui.ScrollableScreen
import com.fuga.app.core.ui.DestructiveDialogButton
import com.fuga.app.core.ui.FieldErrorMessage
import com.fuga.app.core.ui.ListRow
import com.fuga.app.core.ui.OverflowItem
import com.fuga.app.core.ui.OverflowMenu
import com.fuga.app.core.ui.TertiaryAction
import com.fuga.app.core.ui.fugaFieldShape
import com.fuga.app.core.ui.fugaTextFieldColors

/** Test tag of the text field (the label text is also unique, but the tag is stable across languages). */
const val INTENTION_FIELD_TAG = "intention_field"

/**
 * Intentions screen (R5, task 6.4): create, archive, reactivate and delete with confirmation, at most 5 active and
 * 80 characters (D19). Every state is text (loading, error, empty, list, results), never colour alone (14.7).
 * Not here yet: editing (5.5), associations with Observed_Apps and Spaces (Increments E and F).
 */
@Composable
fun IntentionsScreen(controller: IntentionsController, rules: TextRules = TextRules()) {
    val state by controller.state.collectAsState()
    val focus = remember { FocusRequester() }
    // A message belongs to the visit that caused it.
    DisposableEffect(controller) { onDispose { controller.clearNotice() } }

    ScrollableScreen {
        ScreenHeading(stringResource(R.string.title_intentions))
        Text(stringResource(R.string.body_intentions), style = MaterialTheme.typography.bodyLarge)

        when (val load = state.load) {
            IntentionsLoad.Loading -> Row(
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                // Decorative: the text next to it says what is happening.
                CircularProgressIndicator(Modifier.size(24.dp))
                Text(stringResource(R.string.intentions_loading), style = MaterialTheme.typography.bodyMedium)
            }
            IntentionsLoad.Failed -> NoticeCard(
                title = stringResource(R.string.intentions_load_failed_title),
                body = stringResource(R.string.intentions_load_failed_body),
                actionText = stringResource(R.string.intentions_retry),
                onAction = controller::load,
            )
            is IntentionsLoad.Ready -> {
                CreateSection(state, controller, rules, focus)
                StatusLine(state.notice, rules)
                if (load.active.isEmpty()) {
                    EmptyState(
                        icon = Icons.Filled.Favorite,
                        title = stringResource(R.string.intentions_empty_title),
                        body = stringResource(R.string.intentions_empty_body),
                        actionText = stringResource(R.string.intentions_empty_action),
                        onAction = { focus.requestFocus() },
                    )
                } else {
                    SectionHeading(stringResource(R.string.intentions_active_heading, load.active.size, rules.activeIntentionsMax))
                    load.active.forEach { IntentionItem(it, controller, state.busy) }
                }
                if (load.archived.isNotEmpty()) {
                    SectionHeading(stringResource(R.string.intentions_archived_heading, load.archived.size))
                    load.archived.forEach { IntentionItem(it, controller, state.busy) }
                }
            }
        }
    }

    state.pendingDelete?.let { target ->
        AlertDialog(
            onDismissRequest = controller::cancelDelete,
            title = { Text(stringResource(R.string.intentions_delete_title)) },
            text = { Text(stringResource(R.string.intentions_delete_body, target.text)) },
            confirmButton = {
                DestructiveDialogButton(stringResource(R.string.intentions_delete_confirm), controller::confirmDelete)
            },
            dismissButton = {
                TextButton(onClick = controller::cancelDelete) { Text(stringResource(R.string.intentions_delete_cancel)) }
            },
        )
    }
}

@Composable
private fun CreateSection(state: IntentionsUiState, controller: IntentionsController, rules: TextRules, focus: FocusRequester) {
    val fieldNotice = state.notice?.takeIf { it.belongsToField }
    // Same domain function the validator uses (D19-N1): visible characters = extended grapheme clusters.
    val errorMessage = fieldNotice?.let { noticeText(it, rules) }
    val count = remember(state.draft, rules) { IntentionValidator(rules).visibleLength(state.draft) }

    SectionHeading(stringResource(R.string.intentions_new_heading))
    OutlinedTextField(
        value = state.draft,
        onValueChange = controller::onDraftChange,
        label = { Text(stringResource(R.string.intentions_field_label)) },
        // On a refusal the message replaces the counter and the typed text stays (5.3).
        supportingText = errorMessage?.let { message -> { FieldErrorMessage(message) } },
        isError = errorMessage != null,
        shape = fugaFieldShape(),
        colors = fugaTextFieldColors(),
        keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences, imeAction = ImeAction.Done),
        keyboardActions = KeyboardActions(onDone = { controller.create() }),
        modifier = Modifier
            .fillMaxWidth()
            .focusRequester(focus)
            .testTag(INTENTION_FIELD_TAG)
            // Replaces the generic "invalid input" that the field announces by default.
            .semantics { if (errorMessage != null) error(errorMessage) },
    )
    if (errorMessage == null) {
        // F-TB-7: the counter is its own node, so a screen reader can reach it by swiping. It is not a live region,
        // so it is not spoken on every keystroke. The padding matches the field's supporting text.
        Text(
            stringResource(R.string.intentions_counter, count, rules.intentionMaxGraphemes),
            style = MaterialTheme.typography.bodySmall,
            modifier = Modifier.padding(start = 16.dp),
        )
    }
    PrimaryAction(stringResource(R.string.intentions_save), controller::create)
}

/** Results and errors that are not about the text field. Announced politely by screen readers. */
@Composable
private fun StatusLine(notice: IntentionNotice?, rules: TextRules) {
    if (notice == null || notice.belongsToField) return
    Text(
        text = noticeText(notice, rules),
        style = MaterialTheme.typography.bodyMedium,
        modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
    )
}

@Composable
private fun noticeText(notice: IntentionNotice, rules: TextRules): String = when (notice) {
    IntentionNotice.TEXT_REQUIRED -> stringResource(R.string.intentions_error_required)
    IntentionNotice.TEXT_TOO_LONG -> stringResource(R.string.intentions_error_too_long, rules.intentionMaxGraphemes)
    IntentionNotice.ACTIVE_LIMIT_CREATE -> stringResource(R.string.intentions_error_limit_create, rules.activeIntentionsMax)
    IntentionNotice.ACTIVE_LIMIT_REACTIVATE -> stringResource(R.string.intentions_error_limit_reactivate, rules.activeIntentionsMax)
    IntentionNotice.NOT_COMPLETED -> stringResource(R.string.intentions_error_not_completed)
    IntentionNotice.CREATED -> stringResource(R.string.intentions_created)
    IntentionNotice.ARCHIVED -> stringResource(R.string.intentions_archived)
    IntentionNotice.REACTIVATED -> stringResource(R.string.intentions_reactivated)
    IntentionNotice.DELETED -> stringResource(R.string.intentions_deleted)
}

@Composable
private fun SectionHeading(text: String) {
    Text(text, style = MaterialTheme.typography.titleMedium, modifier = Modifier.semantics { heading() })
}

/**
 * One Intention, as a row (no surface). The section heading above says whether it is active or archived. Each action names
 * the Intention for screen readers. Archive and Reactivate are tertiary actions. Delete is destructive, so it lives in the
 * overflow menu and is also exposed as a custom action of the Intention text for screen readers.
 */
@Composable
private fun IntentionItem(intention: Intention, controller: IntentionsController, busy: Boolean) {
    val archiveCd = stringResource(R.string.intentions_archive_cd, intention.text)
    val reactivateCd = stringResource(R.string.intentions_reactivate_cd, intention.text)
    val deleteCd = stringResource(R.string.intentions_delete_cd, intention.text)
    val moreCd = stringResource(R.string.more_actions_for_cd, intention.text)
    val requestDelete = { if (!busy) controller.requestDelete(intention) }
    ListRow(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                intention.text,
                style = MaterialTheme.typography.bodyLarge,
                modifier = Modifier.weight(1f).semantics {
                    customActions = listOf(CustomAccessibilityAction(deleteCd) { requestDelete(); true })
                },
            )
            OverflowMenu(
                contentDescription = moreCd,
                items = listOf(
                    OverflowItem(
                        label = stringResource(R.string.intentions_delete),
                        onClick = { requestDelete() },
                        description = deleteCd,
                        destructive = true,
                    ),
                ),
            )
        }
        if (intention.isActive) {
            TertiaryAction(
                stringResource(R.string.intentions_archive),
                { if (!busy) controller.archive(intention.id) },
                Modifier.semantics { contentDescription = archiveCd },
            )
        } else {
            TertiaryAction(
                stringResource(R.string.intentions_reactivate),
                { if (!busy) controller.reactivate(intention.id) },
                Modifier.semantics { contentDescription = reactivateCd },
            )
        }
    }
}