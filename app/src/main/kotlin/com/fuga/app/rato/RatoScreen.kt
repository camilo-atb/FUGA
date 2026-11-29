package com.fuga.app.rato

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.fuga.domain.rato.Rato
import app.fuga.domain.rato.RatoDisplay
import app.fuga.domain.rato.RatoDuration
import com.fuga.app.R
import com.fuga.app.core.AppContainer
import com.fuga.app.core.theme.fugaColors
import com.fuga.app.core.theme.fugaText
import com.fuga.app.core.ui.Claro
import com.fuga.app.core.ui.PrimaryAction
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.time.Instant
import java.time.LocalTime

/** The active-Rato screen is a route, not a destination of the bar (D32-N17, D30: five destinations stay). */
const val RATO_ROUTE = "rato"

const val RATO_SCREEN_TAG = "rato_screen"
const val RATO_TIME_TAG = "rato_time"

/** What the active-Rato screen and Home show. Texts are the copies taken at the start; they are never printed. */
class RatoActiveUi(
    val intentionText: String,
    val spaceName: String?,
    val startedAtLabel: String,
    val display: RatoDisplay,
) {
    override fun toString(): String = "RatoActiveUi(display=$display)"
}

/** The whole-minute time of [rato] at [nowMs]. A clock that went back gives 0 (18.9). Never seconds. */
fun ratoActiveUi(rato: Rato, nowMs: Long, startedAt: (Long) -> String): RatoActiveUi = RatoActiveUi(
    intentionText = rato.intentionTextSnapshot,
    spaceName = rato.spaceNameSnapshot,
    startedAtLabel = startedAt(rato.startedAtMs),
    display = RatoDuration.display(RatoDuration.seconds(rato.startedAtMs, nowMs)),
)

/**
 * The wall time to draw, refreshed at most once a minute while a Rato is active (18.8): the next refresh waits for the next
 * whole minute of the Rato, then [onMinute] runs (it applies the 12-hour close). There is no per-second work and no animation.
 */
@Composable
fun rememberRatoNow(rato: Rato?, nowMs: () -> Long, onMinute: suspend () -> Unit): State<Long> =
    produceState(initialValue = nowMs(), rato?.id, rato?.startedAtMs) {
        val active = rato ?: return@produceState
        while (true) {
            value = nowMs()
            val sinceStart = maxOf(0L, value - active.startedAtMs)
            delay(MINUTE_MS - sinceStart % MINUTE_MS)
            onMinute()
        }
    }

private const val MINUTE_MS = 60_000L

/** The route has nothing to show once the state was read and there is no active Rato (ended elsewhere, or closed by the 12-hour cap). */
fun shouldCloseRatoRoute(rato: Rato?, loaded: Boolean): Boolean = loaded && rato == null

/** Closes the active-Rato route when [shouldCloseRatoRoute] holds. It draws nothing: the route simply goes back (empty state of 20.13). */
@Composable
fun RatoRouteGuard(rato: Rato?, loaded: Boolean, onClose: () -> Unit) {
    LaunchedEffect(rato, loaded) { if (shouldCloseRatoRoute(rato, loaded)) onClose() }
}

/**
 * The active-Rato screen (D32, 18.6 to 18.9, 5.2). It is opened from Home and closes when the Rato is gone (ended by the button,
 * by the same tag, or by the 12-hour cap). Leaving it does not end the Rato.
 */
@Composable
fun RatoScreen(container: AppContainer, onClose: () -> Unit) {
    val controller = container.ratoController
    val rato by controller.active.collectAsState()
    var loaded by remember { mutableStateOf(false) }
    // After a process restart the route is restored before the state: read Room first, then decide whether there is a Rato.
    LaunchedEffect(Unit) {
        controller.refresh()
        loaded = true
    }
    RatoRouteGuard(rato, loaded, onClose)
    val now by rememberRatoNow(rato, { container.clock.nowWallMs() }) { controller.refresh() }
    val scope = rememberCoroutineScope()
    rato?.let { current ->
        RatoContent(
            ui = ratoActiveUi(current, now, container.historyTimeFormatter::timeOnly),
            onEnd = { scope.launch { controller.endManual() } },
            localTime = { Instant.ofEpochMilli(container.clock.nowWallMs()).atZone(container.clock.zone()).toLocalTime() },
        )
    }
}

/**
 * Stateless content (JVM-testable): a small Claro with the light on and no animation, the Intention in Fraunces, one line with
 * the Space and the start time, the time in whole minutes (not a live region: its description is updated for whoever focuses it)
 * and one primary action. No pause, no goal, no note, no eye, no padlock.
 */
@Composable
fun RatoContent(ui: RatoActiveUi, onEnd: () -> Unit, localTime: () -> LocalTime = { LocalTime.NOON }) {
    val colors = MaterialTheme.fugaColors
    Column(
        modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).testTag(RATO_SCREEN_TAG),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Claro(active = true, height = 140.dp, localTime = localTime, reduceMotion = true)
        Column(
            modifier = Modifier.widthIn(max = 560.dp).fillMaxWidth().padding(horizontal = 20.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Text(
                ui.intentionText,
                style = MaterialTheme.fugaText.intencionDisplay,
                color = colors.texto,
                modifier = Modifier.semantics { heading() },
            )
            val since = if (ui.spaceName != null) {
                stringResource(R.string.rato_since_space, ui.spaceName, ui.startedAtLabel)
            } else {
                stringResource(R.string.rato_since_manual, ui.startedAtLabel)
            }
            Text(since, style = MaterialTheme.typography.bodyMedium, color = colors.textoSuave)
            Text(stringResource(R.string.rato_in_progress), style = MaterialTheme.typography.labelLarge, color = colors.textoSuave)
            val description = ratoActiveDescriptionText(ui.display)
            Text(
                ratoTimeText(ui.display),
                style = MaterialTheme.typography.titleLarge.copy(fontSize = 48.sp, lineHeight = 56.sp),
                color = colors.texto,
                // Not a live region: a screen reader would repeat it every minute. The description is current for whoever focuses it.
                modifier = Modifier.testTag(RATO_TIME_TAG).semantics { contentDescription = description },
            )
            PrimaryAction(stringResource(R.string.rato_end), onEnd)
        }
    }
}
