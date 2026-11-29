package com.fuga.app.history

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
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
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import app.fuga.domain.history.DayGroup
import app.fuga.domain.history.DayRelation
import app.fuga.domain.history.HistoryApp
import app.fuga.domain.history.HistoryEntry
import app.fuga.domain.history.groupByDay
import app.fuga.domain.history.HistoryIntention
import app.fuga.domain.history.HistoryRatoTime
import app.fuga.domain.history.HistorySpace
import app.fuga.domain.model.UserResponse
import com.fuga.app.R
import com.fuga.app.core.ui.EmptyState
import com.fuga.app.core.ui.DestructiveDialogButton
import com.fuga.app.core.ui.ListRow
import com.fuga.app.core.ui.OverflowItem
import com.fuga.app.core.ui.OverflowMenu
import com.fuga.app.core.ui.FugaIcons
import com.fuga.app.core.ui.NoticeCard
import com.fuga.app.core.ui.ScreenHeading
import com.fuga.app.core.theme.fugaColors
import com.fuga.app.core.theme.fugaText
import com.fuga.app.rato.ratoTimeText
import java.time.Instant

/** Test tag of the list (stable across languages). */
const val HISTORY_LIST_TAG = "history_list"

/** Test tags of the row glyphs and of the decorative divider between rows. */
const val HISTORY_ARRIVAL_GLYPH_TAG = "history_arrival_glyph"
const val HISTORY_INVITATION_GLYPH_TAG = "history_invitation_glyph"
const val HISTORY_RATO_GLYPH_TAG = "history_rato_glyph"
const val HISTORY_DIVIDER_TAG = "history_divider"

/**
 * The local History (R10, task 10.2): ONE list, newest first, of Invitation records and Arrivals. Neutral words
 * only. No counts, charts, trends or scores (10.13). Every state is text, never colour alone (14.7). Each row is one
 * accessibility node that reads its whole sentence (time, kind, response, Space or Intention). A lazy list, so a long
 * History stays cheap; the list is capped by the repository.
 */
@Composable
fun HistoryScreen(controller: HistoryController, formats: HistoryFormats) {
    val state by controller.state.collectAsState()
    // A message belongs to the arrival that caused it.
    DisposableEffect(controller) { onDispose { controller.clearNotice() } }

    LazyColumn(
        modifier = Modifier.fillMaxSize().testTag(HISTORY_LIST_TAG),
        contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 24.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                val deleteLabel = stringResource(R.string.history_delete_action)
                val hasEntries = (state.load as? HistoryLoad.Ready)?.entries?.isNotEmpty() == true
                // The delete-all kebab shares the row of the screen title (F11); hidden when there is nothing to delete.
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    ScreenHeading(
                        stringResource(R.string.title_history),
                        Modifier.weight(1f).semantics {
                            if (hasEntries) customActions = listOf(CustomAccessibilityAction(deleteLabel) { controller.requestDelete(); true })
                        },
                    )
                    if (hasEntries) DeleteHistoryMenu(controller::requestDelete)
                }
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
                            title = stringResource(R.string.history_empty_title),
                            body = stringResource(R.string.history_empty_body),
                        )
                    }
                } else {
                    val zone = formats.zone()
                    val today = Instant.ofEpochMilli(formats.nowMs()).atZone(zone).toLocalDate()
                    // Display only: the order of the entries is the one the repository gave.
                    groupByDay(load.entries, zone, today).forEach { group ->
                        item(key = "d" + group.day) { DayHeading(dayTitle(group, formats)) }
                        itemsIndexed(group.entries, key = { _, e -> rowKey(e) }) { index, entry ->
                            Column {
                                if (index > 0) {
                                    HorizontalDivider(
                                        thickness = 1.dp,
                                        color = MaterialTheme.fugaColors.contorno,
                                        modifier = Modifier.testTag(HISTORY_DIVIDER_TAG),
                                    )
                                    Spacer(Modifier.height(12.dp))
                                }
                                HistoryRow(entry, formats)
                            }
                        }
                    }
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
                DestructiveDialogButton(stringResource(R.string.history_delete_confirm), controller::confirmDelete)
            },
            dismissButton = {
                TextButton(onClick = controller::cancelDelete) { Text(stringResource(R.string.history_delete_cancel)) }
            },
        )
    }
}

/**
 * Deleting the whole History is destructive: it is an entry of the overflow menu (not a loose button) and also a custom action of
 * the screen heading for screen readers. The confirmation dialog stays as it was.
 */
@Composable
private fun DeleteHistoryMenu(onRequest: () -> Unit) {
    val label = stringResource(R.string.history_delete_action)
    OverflowMenu(
        contentDescription = stringResource(R.string.more_actions_cd),
        items = listOf(OverflowItem(label = label, onClick = onRequest, destructive = true)),
    )
}

@Composable
private fun dayTitle(group: DayGroup, formats: HistoryFormats): String = when (group.relation) {
    DayRelation.TODAY -> stringResource(R.string.history_day_today)
    DayRelation.YESTERDAY -> stringResource(R.string.history_day_yesterday)
    DayRelation.OTHER -> formats.fullDate(group.day)
}

/** A day heading (a screen-reader heading). The entries below it show only their time. */
@Composable
private fun DayHeading(title: String) {
    Text(
        text = title,
        style = MaterialTheme.typography.titleMedium,
        modifier = Modifier.padding(top = 12.dp).semantics { heading() },
    )
}

/** A stable list key per kind: an Invitation and an Arrival can share an id. */
private fun rowKey(entry: HistoryEntry): String = when (entry) {
    is HistoryEntry.Arrival -> "a"
    is HistoryEntry.RatoEntry -> "r"
    is HistoryEntry.Invitation -> "i"
} + entry.id

/** The time line of a Rato: whole minutes, "Less than 1 min", or "Unfinished stay" (never the 12 hours). */
@Composable
private fun ratoTimeLine(time: HistoryRatoTime): String = when (time) {
    is HistoryRatoTime.Closed -> stringResource(R.string.history_rato_duration, ratoTimeText(time.display))
    HistoryRatoTime.Unfinished -> stringResource(R.string.rato_unfinished)
}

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
 * app", never a package name) and the chosen Intention or "Intention deleted". An Arrival: the Space or "Space removed" and,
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
        entry.rato?.let { add(ratoTimeLine(it)) }
    }
    is HistoryEntry.RatoEntry -> buildList {
        val space = entry.spaceName
        add(if (space != null) stringResource(R.string.history_arrival_line, space) else stringResource(R.string.history_intention_line, entry.intentionText))
        add(ratoTimeLine(entry.time))
    }
}

/**
 * One entry. Visually: a glyph (arrival ring or notification bell, decorative), then the kind with the time at the end of
 * the line (the day heading carries the date) and the content below. The spoken sentence stays self-contained: it keeps the
 * full date and time, then the kind and the lines, with "Demo" first for a Demo record.
 */
@Composable
private fun HistoryRow(entry: HistoryEntry, formats: HistoryFormats) {
    val colors = MaterialTheme.fugaColors
    val kind = stringResource(
        when (entry) {
            is HistoryEntry.Arrival -> R.string.history_kind_arrival
            is HistoryEntry.RatoEntry -> R.string.history_kind_rato
            is HistoryEntry.Invitation -> R.string.history_kind_invitation
        },
    )
    val lines = rowLines(entry)
    val demo = stringResource(R.string.history_demo)
    val sentence = (listOfNotNull(demo.takeIf { entry.demo }, formats.dateTime(entry.atMs), kind) + lines).joinToString(". ")
    ListRow(
        modifier = Modifier.semantics(mergeDescendants = true) { contentDescription = sentence },
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            // Decorative: the kind is also written. Arrival and Invitation have different glyphs.
            if (entry is HistoryEntry.Arrival) {
                Icon(
                    FugaIcons.ArrivalRing,
                    contentDescription = null,
                    tint = colors.primario,
                    modifier = Modifier.size(24.dp).testTag(HISTORY_ARRIVAL_GLYPH_TAG),
                )
            } else if (entry is HistoryEntry.RatoEntry) {
                // The ridges motif: time spent, not an Arrival and not an Invitation. Decorative: the kind is written.
                Icon(
                    FugaIcons.Ridges,
                    contentDescription = null,
                    tint = colors.primario,
                    modifier = Modifier.size(24.dp).testTag(HISTORY_RATO_GLYPH_TAG),
                )
            } else {
                Icon(
                    Icons.Outlined.Notifications,
                    contentDescription = null,
                    tint = colors.primario,
                    modifier = Modifier.size(24.dp).testTag(HISTORY_INVITATION_GLYPH_TAG),
                )
            }
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    if (entry.demo) DemoLabel(demo)
                    Text(kind, style = MaterialTheme.typography.labelLarge, modifier = Modifier.weight(1f))
                    Text(formats.timeOnly(entry.atMs), style = MaterialTheme.typography.bodySmall, color = colors.textoSuave)
                }
                when (entry) {
                    is HistoryEntry.Arrival -> {
                        when (val s = entry.space) {
                            HistorySpace.Removed ->
                                Text(stringResource(R.string.history_space_removed), style = MaterialTheme.typography.bodyMedium, color = colors.textoSuave)
                            // A name the person wrote: Fraunces, like the Spaces screen.
                            is HistorySpace.Named -> Text(s.name, style = MaterialTheme.fugaText.intencionMedia, color = colors.texto)
                        }
                        if (entry.afterInvitation) {
                            Text(stringResource(R.string.history_after_invitation), style = MaterialTheme.typography.bodyMedium, color = colors.textoSuave)
                        }
                        entry.rato?.let {
                            Text(ratoTimeLine(it), style = MaterialTheme.typography.bodyMedium, color = colors.textoSuave)
                        }
                    }
                    is HistoryEntry.RatoEntry -> {
                        // Words the Person wrote: Fraunces. The Space name first when the Rato has one; else the Intention.
                        val space = entry.spaceName
                        if (space != null) {
                            Text(space, style = MaterialTheme.fugaText.intencionMedia, color = colors.texto)
                        } else {
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.Top) {
                                Icon(
                                    FugaIcons.SproutOutlined,
                                    contentDescription = null,
                                    tint = colors.intencion,
                                    modifier = Modifier.padding(top = 3.dp).size(20.dp),
                                )
                                Text(entry.intentionText, style = MaterialTheme.fugaText.intencionMedia, color = colors.intencion)
                            }
                        }
                        Text(ratoTimeLine(entry.time), style = MaterialTheme.typography.bodyMedium, color = colors.textoSuave)
                    }
                    is HistoryEntry.Invitation -> {
                        Text(
                            stringResource(R.string.history_invitation_line, responseText(entry.response)),
                            style = MaterialTheme.typography.bodyMedium,
                        )
                        val app = when (val a = entry.app) {
                            is HistoryApp.Known -> a.label
                            HistoryApp.Unknown -> stringResource(R.string.history_app_unknown)
                        }
                        Text(stringResource(R.string.history_app_line, app), style = MaterialTheme.typography.bodyMedium, color = colors.textoSuave)
                        when (val i = entry.intention) {
                            HistoryIntention.None -> Unit
                            // Never violet: there is no Intention any more.
                            HistoryIntention.Deleted ->
                                Text(stringResource(R.string.history_intention_deleted), style = MaterialTheme.typography.bodyMedium, color = colors.textoSuave)
                            is HistoryIntention.Present -> Row(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.Top,
                            ) {
                                Icon(
                                    FugaIcons.SproutOutlined,
                                    contentDescription = null,
                                    tint = colors.intencion,
                                    modifier = Modifier.padding(top = 3.dp).size(20.dp),
                                )
                                Text(i.text, style = MaterialTheme.fugaText.intencionMedia, color = colors.intencion)
                            }
                        }
                    }
                }
            }
        }
    }
}

/** The small, calm "Demo" label of a record made in Demo_Mode. */
@Composable
private fun DemoLabel(text: String) {
    val colors = MaterialTheme.fugaColors
    Surface(shape = MaterialTheme.shapes.extraSmall, color = colors.primarioSuave, contentColor = colors.sobrePrimarioSuave) {
        Text(text, style = MaterialTheme.typography.labelMedium, modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp))
    }
}
