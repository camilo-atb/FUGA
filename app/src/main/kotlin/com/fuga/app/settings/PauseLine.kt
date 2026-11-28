package com.fuga.app.settings

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import app.fuga.domain.model.Clock
import kotlinx.coroutines.delay
import androidx.compose.ui.res.stringResource
import com.fuga.app.R
import java.time.Instant
import java.time.LocalTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import java.util.Locale

/**
 * What the active Pause says (8.13): "until tomorrow" when it ends at the next local midnight, otherwise the local time it
 * ends, in the device's time format. Pure, so it is tested without a screen.
 */
data class PauseLine(val tomorrow: Boolean, val time: String)

/**
 * The line for a Pause ending at [untilMs], or null when there is none or it has passed at [nowMs]. The zone is the one the
 * injected Clock reports; the time follows [locale].
 */
fun pauseLineOf(untilMs: Long?, nowMs: Long, zone: ZoneId, locale: Locale): PauseLine? {
    if (untilMs == null || nowMs >= untilMs) return null
    val end = Instant.ofEpochMilli(untilMs).atZone(zone)
    val today = Instant.ofEpochMilli(nowMs).atZone(zone).toLocalDate()
    val tomorrow = end.toLocalDate().isAfter(today) && end.toLocalTime() == LocalTime.MIDNIGHT
    return PauseLine(tomorrow, DateTimeFormatter.ofLocalizedTime(FormatStyle.SHORT).withLocale(locale).format(end))
}

@Composable
fun pauseLineText(line: PauseLine): String =
    if (line.tomorrow) stringResource(R.string.settings_pause_active_tomorrow) else stringResource(R.string.settings_pause_active, line.time)

/**
 * The active Pause line of the normal state, or null. It follows the stored Pause and is re-evaluated against the injected
 * [clock] when the Pause ends, so the line disappears on its own without any polling.
 */
@Composable
fun rememberPauseLine(pauses: PauseController, clock: Clock): PauseLine? {
    val state by pauses.state.collectAsState()
    var now by remember { mutableLongStateOf(clock.nowWallMs()) }
    LaunchedEffect(state.activeUntilMs) {
        now = clock.nowWallMs()
        val until = state.activeUntilMs ?: return@LaunchedEffect
        val wait = until - now
        if (wait > 0) {
            delay(wait)
            now = clock.nowWallMs()
        }
    }
    return pauseLineOf(state.activeUntilMs, now, clock.zone(), Locale.getDefault())
}
