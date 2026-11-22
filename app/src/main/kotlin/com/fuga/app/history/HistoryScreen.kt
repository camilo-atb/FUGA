package com.fuga.app.history

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.AlertDialog
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import app.fuga.domain.history.HistoryApp
import app.fuga.domain.history.HistoryEntry
import app.fuga.domain.history.HistoryIntention
import app.fuga.domain.history.HistorySpace
import app.fuga.domain.model.UserResponse
import com.fuga.app.R
import com.fuga.app.core.ui.EmptyState
import com.fuga.app.core.ui.FugaCard
import com.fuga.app.core.ui.NoticeCard
import com.fuga.app.core.ui.QuietAction
import com.fuga.app.core.ui.ScreenHeading

/** Test tag of the list (stable across languages). */
const val HISTORY_LIST_TAG = "history_list"

/**
 * The local History (R10, task 10.2): ONE list, newest first, of Invitation records and visits (Arrivals). Neutral words
 * only. No counts, charts, trends or scores (10.13). Every state is text, never colour alone (14.7). Each row is one
 * accessibility node that reads its whole sentence (time, kind, response, Space or Intention). A lazy list, so a long
 * History stays cheap; the list is capped by the repository.
 */
@Composable
fun HistoryScreen(controller: HistoryController, formatTime: (Long) -> String) {
    val state by controller.state.collectAsState()
    // A message belongs to the visit that caused it.
    DisposableEffect(controller) { onDispose { controller.clearNotice() } }

    LazyColumn(
        modifier = Modifier.fillMaxSize().testTag(HISTORY_LIST_TAG),
        contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 24.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                ScreenHeading(stringResource(R.string.title_history))
                Text(stringResource(R.string.body_history), style = MaterialTheme.typography.bodyLarge)
            }
        }
        state.notice?.let { notice ->
            item {
                Text(
                    text = stringResource(
                        if (notice == HistoryNotice.DELETED) R.string.history_deleted else R.string.history_delete_failed,
                    ),
                    style = MaterialTheme.typography.bodyMedium,
                    modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
                )
            }
        }
        when (val load = state.load) {
            HistoryLoad.Loading -> item {
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
                    // Decorative: the text next to it says what is happening.
                    CircularProgressIndicator(Modifier.size(24.dp))
                    Text(stringResource(R.string.history_loading), style = MaterialTheme.typography.bodyMedium)
                }
            }
            HistoryLoad.Failed -> item {
                NoticeCard(
                    title = stringResource(R.string.history_load_failed_title),
                    body = stringResource(R.string.history_load_failed_body),
                    actionText = stringResource(R.string.history_retry),
                    onAction = controller::load,
                )
            }
            is HistoryLoad.Ready -> {
                if (load.entries.isEmpty()) {
                    item {
                        EmptyState(
                            icon = Icons.Filled.DateRange,
                            title = stringResource(R.string.history_empty_title),
                            body = stringResource(R.string.history_empty_body),
                        )
                    }
                } else {
                    item { QuietAction(stringResource(R.string.history_delete_action), controller::requestDelete) }
                    items(load.entries, key = { rowKey(it) }) { entry -> HistoryRow(entry, formatTime) }
                }
            }
        }
    }

    if (state.confirmingDelete) {
        // Exactly two options (10.6). Dismissing (back, outside tap) is the same as cancel (10.15).
        AlertDialog(
            onDismissRequest = controller::cancelDelete,
            title = { Text(stringResource(R.string.history_delete_title)) },
            text = { Text(stringResource(R.string.history_delete_body)) },
            confirmButton = {
                TextButton(onClick = controller::confirmDelete) { Text(stringResource(R.string.history_delete_confirm)) }
            },
            dismissButton = {
                TextButton(onClick = controller::cancelDelete) { Text(stringResource(R.string.history_delete_cancel)) }
            },
        )
    }
}

/** A stable list key per kind: an Invitation and an Arrival can share an id. */
private fun rowKey(entry: HistoryEntry): String = (if (entry is HistoryEntry.Arrival) "a" else "i") + entry.id

@Composable
private fun responseText(response: UserResponse): String = stringResource(
    when (response) {
        UserResponse.ACCEPTED -> R.string.history_response_accepted
        UserResponse.LATER -> R.string.history_response_later
        UserResponse.NOT_NOW -> R.string.history_response_not_now
        UserResponse.IGNORED -> R.string.history_response_ignored
        UserResponse.NOT_DELIVERED -> R.string.history_response_not_delivered
        UserResponse.CLOSED_NO_INTENTION -> R.string.history_response_closed_no_intention
    },
)

/**
 * The lines of a row, in reading order, after the time. An Invitation: the response, the app (a label or "an observed
 * app", never a package name) and the chosen Intention or "Intention deleted". A visit: the Space or "Space removed" and,
 * when it is linked, "After an Invitation" (never "completed" or "achieved").
 */
@Composable
private fun rowLines(entry: HistoryEntry): List<String> = when (entry) {
    is HistoryEntry.Invitation -> buildList {
        add(stringResource(R.string.history_invitation_line, responseText(entry.response)))
        val app = when (val a = entry.app) {
            is HistoryApp.Known -> a.label
            HistoryApp.Unknown -> stringResource(R.string.history_app_unknown)
        }
        add(stringResource(R.string.history_app_line, app))
        when (val i = entry.intention) {
            HistoryIntention.None -> Unit
            HistoryIntention.Deleted -> add(stringResource(R.string.history_intention_deleted))
            is HistoryIntention.Present -> add(stringResource(R.string.history_intention_line, i.text))
        }
    }
    is HistoryEntry.Arrival -> buildList {
        when (val s = entry.space) {
            HistorySpace.Removed -> add(stringResource(R.string.history_space_removed))
            is HistorySpace.Named -> add(stringResource(R.string.history_arrival_line, s.name))
        }
        if (entry.afterInvitation) add(stringResource(R.string.history_after_invitation))
    }
}

@Composable
private fun HistoryRow(entry: HistoryEntry, formatTime: (Long) -> String) {
    val time = formatTime(entry.atMs)
    val kind = stringResource(if (entry is HistoryEntry.Arrival) R.string.history_kind_arrival else R.string.history_kind_invitation)
    val lines = rowLines(entry)
    val demo = stringResource(R.string.history_demo)
    // One sentence for a screen reader: time, kind, then the lines; "Demo" first when the record was made in Demo_Mode.
    val sentence = (listOfNotNull(demo.takeIf { entry.demo }, time, kind) + lines).joinToString(". ")
    FugaCard(
        modifier = Modifier
            .fillMaxWidth()
            .semantics(mergeDescendants = true) { contentDescription = sentence },
    ) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            if (entry.demo) Text(demo, style = MaterialTheme.typography.labelLarge)
            Text(time, style = MaterialTheme.typography.titleSmall)
            Text(kind, style = MaterialTheme.typography.labelMedium)
            lines.forEach { Text(it, style = MaterialTheme.typography.bodyMedium) }
        }
    }
}
