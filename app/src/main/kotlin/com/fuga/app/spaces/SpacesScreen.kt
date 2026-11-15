package com.fuga.app.spaces

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Card
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.fuga.app.R
import com.fuga.app.core.ui.NoticeCard
import com.fuga.app.core.ui.ScreenHeading
import com.fuga.app.core.ui.ScrollableScreen
import com.fuga.app.platform.nfc.NfcAvailability

/**
 * Spaces screen (R9, tasks 3.6 and 9.4, Increment F1): what NFC can do on this phone, how to hold a tag, what a Space
 * does and does not mean, and the stored Spaces. There is no register button yet and no NFC result is shown: nothing
 * reads or writes a tag in this increment. The NFC state is text, never color alone (14.7). The whole screen scrolls
 * (200 % font).
 */
@Composable
fun SpacesScreen(controller: SpacesController) {
    val state by controller.state.collectAsState()
    val context = LocalContext.current
    LaunchedEffect(controller) { controller.load() }
    DisposableEffect(controller) { onDispose { controller.clearNotice() } }

    ScrollableScreen {
        ScreenHeading(stringResource(R.string.title_spaces))
        Text(stringResource(R.string.body_spaces), style = MaterialTheme.typography.bodyLarge)
        NfcStateCard(state.nfc) { controller.openNfcSettings(context) }
        if (state.settingsNotOpened) {
            Text(stringResource(R.string.spaces_settings_not_opened), style = MaterialTheme.typography.bodyMedium)
        }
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
