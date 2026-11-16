package com.fuga.app.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.fuga.app.R
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

/**
 * Demo_Mode state (R11). [enabled] is read by the Monitor loop and the coordinator on every tick, so a change applies from
 * the next evaluation without restarting the service or losing Sessions (11.1, 11.3). The stored per-app Thresholds are never
 * touched: the Demo Threshold is a separate domain value (11.4, 11.9).
 *
 * A change is persisted first; if the write fails the previous state is kept and [changeFailed] is raised (11.6).
 */
class DemoModeHolder(initial: Boolean = false, private val persist: suspend (Boolean) -> Unit = {}) {
    private val state = MutableStateFlow(initial)
    private val failed = MutableStateFlow(false)

    val enabled: StateFlow<Boolean> = state

    /** True after a change that could not be saved, until the next successful change or [clearFailure]. */
    val changeFailed: StateFlow<Boolean> = failed

    /** Returns true if the new state is now in effect. */
    suspend fun set(enabled: Boolean): Boolean {
        if (enabled == state.value) return true
        return try {
            persist(enabled)
            state.value = enabled
            failed.value = false
            true
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            failed.value = true
            false
        }
    }

    fun clearFailure() {
        failed.value = false
    }
}

/**
 * Demo_Mode switch with a short neutral explanation (11.5). The whole row is one 48 dp toggle target with a role, so a screen
 * reader announces its name and state.
 */
@Composable
fun DemoModeSetting(enabled: Boolean, demoThresholdSeconds: Long, changeFailed: Boolean, onChange: (Boolean) -> Unit) {
    Column(Modifier.fillMaxWidth().padding(top = 24.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            text = stringResource(R.string.settings_demo_heading),
            style = MaterialTheme.typography.titleLarge,
            modifier = Modifier.semantics { heading() },
        )
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 48.dp)
                .toggleable(value = enabled, onValueChange = onChange, role = Role.Switch),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(
                text = stringResource(R.string.settings_demo_switch),
                style = MaterialTheme.typography.bodyLarge,
                modifier = Modifier.weight(1f),
            )
            // The row handles the click; the switch is only the visual indicator inside the same node.
            Switch(checked = enabled, onCheckedChange = null)
        }
        Text(stringResource(R.string.settings_demo_explanation, demoThresholdSeconds.toInt()), style = MaterialTheme.typography.bodyMedium)
        if (changeFailed) {
            Text(stringResource(R.string.settings_demo_failed), style = MaterialTheme.typography.bodyMedium)
        }
    }
}

/**
 * The Demo_Mode indicator (11.2, 11.5): visible while the mode is on, text only (not color alone), and it cannot be hidden.
 * Shown at the top of every main screen by the app scaffold.
 */
@Composable
fun DemoBanner(modifier: Modifier = Modifier) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        color = MaterialTheme.colorScheme.secondaryContainer,
        contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
    ) {
        Text(
            text = stringResource(R.string.demo_banner),
            style = MaterialTheme.typography.labelLarge,
            modifier = Modifier.padding(horizontal = 24.dp, vertical = 8.dp),
        )
    }
}
