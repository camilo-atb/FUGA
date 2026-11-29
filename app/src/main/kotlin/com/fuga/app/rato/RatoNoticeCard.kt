package com.fuga.app.rato

import android.content.res.Resources
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import app.fuga.domain.rato.RatoDisplay
import app.fuga.domain.rato.RatoDuration
import com.fuga.app.R
import com.fuga.app.core.theme.fugaColors

const val RATO_NOTICE_TAG = "rato_notice"

/**
 * The words of a Rato message (D32-N16): "Stay ended: 42 min at Desk" (or "with <Intention>" when the stay had no Space), "Stay
 * started", or the neutral failure. A stay the 12-hour cap closed says "Unfinished stay" and never the 12 hours. The texts come
 * from the copies taken at the start (D32-N14). No praise, no counts, no activity.
 */
fun Resources.ratoNoticeText(notice: RatoNotice): String = when (notice) {
    RatoNotice.Started -> getString(R.string.rato_started)
    RatoNotice.StartFailed -> getString(R.string.rato_start_failed)
    is RatoNotice.Ended -> {
        val rato = notice.rato
        val space = rato.spaceNameSnapshot
        if (rato.unclosed) {
            getString(R.string.rato_unfinished)
        } else {
            val display = RatoDuration.display(rato.durationSeconds ?: 0L)
            if (display == RatoDisplay.LessThanOneMinute) {
                if (space != null) getString(R.string.rato_ended_space_short, space)
                else getString(R.string.rato_ended_intention_short, rato.intentionTextSnapshot)
            } else {
                if (space != null) getString(R.string.rato_ended_space, ratoTime(display), space)
                else getString(R.string.rato_ended_intention, ratoTime(display), rato.intentionTextSnapshot)
            }
        }
    }
}

/**
 * The start or end message: a short card at the bottom (tonal `superficieElevada`, 20 dp, no shadow), a polite live region,
 * no button, no sound and no new motion. The controller removes it after about 3 s. It is announced once.
 */
@Composable
fun RatoNoticeCard(notice: RatoNotice, modifier: Modifier = Modifier) {
    val colors = MaterialTheme.fugaColors
    val text = LocalResources.current.ratoNoticeText(notice) // a language change recomposes
    Surface(
        modifier = modifier.widthIn(max = 560.dp).fillMaxWidth().testTag(RATO_NOTICE_TAG),
        shape = RoundedCornerShape(20.dp),
        color = colors.superficieElevada,
        contentColor = colors.texto,
        tonalElevation = 0.dp,
        shadowElevation = 0.dp,
    ) {
        Text(
            text,
            style = MaterialTheme.typography.bodyLarge,
            modifier = Modifier.padding(20.dp).semantics { liveRegion = LiveRegionMode.Polite },
        )
    }
}
