package com.fuga.app.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.fuga.app.R
import com.fuga.app.data.repo.LimitStateRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import java.util.Locale

/** What the "Reset demo limits" action shows. */
enum class DemoLimitsResetState { IDLE, CONFIRMING, DONE, FAILED }

/**
 * "Reset demo limits" (owner approval 21 Nov 2026). Available only while Demo_Mode is on, only after an explicit action AND a
 * confirmation. It clears ONLY the Demo limit state through [LimitStateRepository.clearDemo]: that call names no other table,
 * so History, Arrivals, Intentions, Spaces, observed apps and the normal limit state cannot be reached from here. A failure is
 * reported and the Demo state is kept (the write is one statement). Nothing here logs.
 */
class DemoLimitsController(
    private val limits: LimitStateRepository,
    private val demoEnabled: () -> Boolean,
    private val scope: CoroutineScope,
) {
    private val flow = MutableStateFlow(DemoLimitsResetState.IDLE)
    val state: StateFlow<DemoLimitsResetState> = flow

    /** The Person tapped "Reset demo limits": ask for confirmation. Ignored when Demo_Mode is off. */
    fun request() {
        if (!demoEnabled()) return
        flow.value = DemoLimitsResetState.CONFIRMING
    }

    /** Cancel, back or an outside tap: nothing changes. Also clears a shown message. */
    fun cancel() {
        flow.value = DemoLimitsResetState.IDLE
    }

    /** The confirmed reset. It runs only from the confirmation and only while Demo_Mode is on. */
    fun confirm(): Job? {
        if (flow.value != DemoLimitsResetState.CONFIRMING) return null
        if (!demoEnabled()) {
            flow.value = DemoLimitsResetState.IDLE
            return null
        }
        return scope.launch {
            flow.value = try {
                limits.clearDemo()
                DemoLimitsResetState.DONE
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                DemoLimitsResetState.FAILED
            }
        }
    }
}

/** "HH:mm" of a quiet-window edge, the same in every language. */
fun quietEdge(hour: Int, minute: Int): String = String.format(Locale.ROOT, "%02d:%02d", hour, minute)

/**
 * The Demo limits profile block of Settings, next to the Demo_Mode switch: always the explanation (the Demo profile has its own
 * limits and counters and they only affect the demonstration); while Demo_Mode is on also the "Reset demo limits" action with
 * its confirmation (exactly two options) and the neutral result message.
 */
@Composable
fun DemoLimitsSection(
    demoEnabled: Boolean,
    dailyCap: Int,
    quietStart: String,
    quietEnd: String,
    state: DemoLimitsResetState,
    onRequest: () -> Unit,
    onCancel: () -> Unit,
    onConfirm: () -> Unit,
) {
    Column(Modifier.fillMaxWidth().padding(top = 8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(stringResource(R.string.settings_demo_limits_explanation, dailyCap, quietStart, quietEnd), style = MaterialTheme.typography.bodyMedium)
        if (demoEnabled) {
            OutlinedButton(onClick = onRequest, modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)) {
                Text(stringResource(R.string.settings_demo_limits_reset))
            }
            val message = when (state) {
                DemoLimitsResetState.DONE -> R.string.settings_demo_limits_reset_done
                DemoLimitsResetState.FAILED -> R.string.settings_demo_limits_reset_failed
                else -> null
            }
            if (message != null) {
                Text(
                    stringResource(message),
                    style = MaterialTheme.typography.bodyMedium,
                    modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
                )
            }
        }
    }
    if (demoEnabled && state == DemoLimitsResetState.CONFIRMING) {
        // Exactly two options. Dismissing (back, outside tap) is the same as Cancel.
        AlertDialog(
            onDismissRequest = onCancel,
            title = { Text(stringResource(R.string.settings_demo_limits_reset_title)) },
            text = { Text(stringResource(R.string.settings_demo_limits_reset_body)) },
            confirmButton = { TextButton(onClick = onConfirm) { Text(stringResource(R.string.settings_demo_limits_reset_confirm)) } },
            dismissButton = { TextButton(onClick = onCancel) { Text(stringResource(R.string.settings_demo_limits_reset_cancel)) } },
        )
    }
}
