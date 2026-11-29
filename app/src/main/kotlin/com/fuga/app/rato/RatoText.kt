package com.fuga.app.rato

import android.content.res.Resources
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import app.fuga.domain.rato.RatoDisplay
import com.fuga.app.R

/**
 * Words for a Rato time (D32, 18.8). The domain gives a value ([RatoDisplay]); the strings live in resources and are never
 * glued together here: each shape has one string with its own slots. No seconds, ever.
 */
fun Resources.ratoTime(display: RatoDisplay): String = when (display) {
    RatoDisplay.LessThanOneMinute -> getString(R.string.rato_duration_less)
    is RatoDisplay.Minutes -> getString(R.string.rato_duration_minutes, display.minutes)
    is RatoDisplay.HoursMinutes -> getString(R.string.rato_duration_hours_minutes, display.hours.toInt(), display.minutes)
}

/** What a screen reader says for the time of an active Rato ("In progress, 42 minutes"). Whole minutes only. */
fun Resources.ratoActiveDescription(display: RatoDisplay): String = when (display) {
    RatoDisplay.LessThanOneMinute -> getString(R.string.rato_active_cd_less)
    is RatoDisplay.Minutes -> getQuantityString(R.plurals.rato_active_cd, display.minutes, display.minutes)
    is RatoDisplay.HoursMinutes -> {
        val total = (display.hours * 60 + display.minutes).toInt()
        getQuantityString(R.plurals.rato_active_cd, total, total)
    }
}

@Composable
fun ratoTimeText(display: RatoDisplay): String {
    LocalConfiguration.current // a language change recomposes
    return LocalContext.current.resources.ratoTime(display)
}

@Composable
fun ratoActiveDescriptionText(display: RatoDisplay): String {
    LocalConfiguration.current
    return LocalContext.current.resources.ratoActiveDescription(display)
}
