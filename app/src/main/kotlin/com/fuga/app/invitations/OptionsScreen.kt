package com.fuga.app.invitations

import androidx.activity.compose.LocalActivity
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import app.fuga.domain.model.IntentionRef
import app.fuga.domain.model.UserResponse
import com.fuga.app.R
import com.fuga.app.core.ui.PrimaryAction
import com.fuga.app.core.ui.ScreenHeading
import com.fuga.app.core.ui.ScrollableScreen
import com.fuga.app.core.ui.SecondaryAction

const val OPTIONS_ROUTE_PATTERN = "options/{recordId}"
const val OPTIONS_ARG = "recordId"
const val OPTIONS_RESULT_TAG = "options_result"

fun optionsRoute(recordId: Long): String = "options/$recordId"

/**
 * Options screen (R7 7.5 to 7.7, 7.15, 14.6). Reached from the notification or "View options", with the record id in the
 * route. It shows the controller's state and starts nothing after a choice. [onClose] leaves the screen.
 */
@Composable
fun OptionsScreen(controller: OptionsController, recordId: Long, onClose: () -> Unit) {
    val state by controller.state.collectAsState()
    val activity = LocalActivity.current
    // After a process restart the screen is restored with the route but the controller is empty: read the record again.
    LaunchedEffect(recordId) {
        if (controller.state.value is OptionsUiState.Idle) controller.open(recordId)
    }
    // Leaving the screen with no response keeps the record pending (the reconciliation closes it as ignored). A rotation
    // is not leaving.
    DisposableEffect(recordId) {
        onDispose { if (activity?.isChangingConfigurations != true) controller.leave() }
    }
    OptionsContent(
        state = state,
        onChoose = controller::choose,
        onOther = controller::showOtherOptions,
        onLater = controller::later,
        onNotNow = controller::notNow,
        onRetry = controller::retry,
        onClose = {
            controller.leave()
            onClose()
        },
    )
}

/** Stateless content (JVM-testable). Labels name each control once; results are polite live regions. */
@Composable
fun OptionsContent(
    state: OptionsUiState,
    onChoose: (Long) -> Unit,
    onOther: () -> Unit,
    onLater: () -> Unit,
    onNotNow: () -> Unit,
    onRetry: () -> Unit,
    onClose: () -> Unit,
) {
    ScrollableScreen {
        ScreenHeading(stringResource(R.string.options_title))
        when (state) {
            OptionsUiState.Idle, OptionsUiState.Loading -> Text(stringResource(R.string.options_loading), style = MaterialTheme.typography.bodyLarge)
            is OptionsUiState.Choose -> Choices(state, onChoose, onOther, onLater, onNotNow)
            is OptionsUiState.Accepted -> Result(stringResource(R.string.options_accepted, state.text), onClose)
            is OptionsUiState.Dismissed -> Result(
                stringResource(if (state.response == UserResponse.LATER) R.string.options_later_done else R.string.options_not_now_done),
                onClose,
            )
            OptionsUiState.Closed -> Result(stringResource(R.string.options_closed), onClose)
            OptionsUiState.NoIntention -> Result(stringResource(R.string.options_no_intention), onClose)
            OptionsUiState.Failed -> {
                Text(
                    stringResource(R.string.options_failed),
                    style = MaterialTheme.typography.bodyLarge,
                    modifier = Modifier.testTag(OPTIONS_RESULT_TAG).semantics { liveRegion = LiveRegionMode.Polite },
                )
                PrimaryAction(stringResource(R.string.intentions_retry), onRetry)
                SecondaryAction(stringResource(R.string.options_close), onClose)
            }
        }
    }
}

@Composable
private fun Choices(
    state: OptionsUiState.Choose,
    onChoose: (Long) -> Unit,
    onOther: () -> Unit,
    onLater: () -> Unit,
    onNotNow: () -> Unit,
) {
    val all = state.others
    if (all == null) {
        Text(stringResource(R.string.options_message), style = MaterialTheme.typography.bodyLarge)
        state.options.forEach { OptionButton(it, onChoose) }
        SecondaryAction(stringResource(R.string.options_other), onOther)
    } else {
        Text(stringResource(R.string.options_other_heading), style = MaterialTheme.typography.titleMedium)
        all.forEach { OptionButton(it, onChoose) }
    }
    // "Later" and "Not now" weigh the same: neither is hidden or made smaller (14.6).
    SecondaryAction(stringResource(R.string.options_later), onLater)
    SecondaryAction(stringResource(R.string.options_not_now), onNotNow)
}

/** The Intention text is the button's only label, so a screen reader names it once. */
@Composable
private fun OptionButton(intention: IntentionRef, onChoose: (Long) -> Unit) {
    PrimaryAction(intention.text, { onChoose(intention.id) })
}

@Composable
private fun Result(text: String, onClose: () -> Unit) {
    Text(
        text,
        style = MaterialTheme.typography.bodyLarge,
        modifier = Modifier.testTag(OPTIONS_RESULT_TAG).semantics { liveRegion = LiveRegionMode.Polite },
    )
    SecondaryAction(stringResource(R.string.options_close), onClose)
}
