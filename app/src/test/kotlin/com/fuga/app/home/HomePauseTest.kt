package com.fuga.app.home

import android.content.Context
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertHeightIsAtLeast
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.assert
import androidx.compose.ui.unit.dp
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import app.fuga.domain.detection.DetectionStatus
import app.fuga.domain.home.HomeNotice
import com.fuga.app.R
import com.fuga.app.core.theme.FugaTheme
import com.fuga.app.core.ui.PRIMARY_ACTION_TAG
import com.fuga.app.settings.PauseLine
import com.fuga.app.settings.pauseLineOf
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import java.time.Instant
import java.time.ZoneId
import java.util.Locale

/** Task 8.7 (8.13): Home shows an active Pause as one quiet line with a text cancel action, and only then. */
@RunWith(AndroidJUnit4::class)
@Config(qualifiers = "w360dp-h2400dp")
class HomePauseTest {
    @get:Rule
    val rule = createComposeRule()
    private val context: Context = ApplicationProvider.getApplicationContext()
    private var cancelled = 0

    private fun show(pause: PauseLine?, dark: Boolean = false) {
        rule.setContent {
            FugaTheme(darkTheme = dark) {
                Column(Modifier.fillMaxSize()) {
                    HomeContent(
                        notices = listOf(HomeNotice.Detection(DetectionStatus.ACTIVE)),
                        exitExplanation = null,
                        startOutcome = null,
                        openFailed = false,
                        onContinueSetup = {},
                        onNavigate = {},
                        onOpenSettings = {},
                        onStartDetection = {},
                        onStopDetection = {},
                        pause = pause,
                        onCancelPause = { cancelled++ },
                    )
                }
            }
        }
        rule.waitForIdle()
    }

    @Test
    fun noPauseNoLine() {
        show(null)
        rule.onAllNodesWithTag(HOME_PAUSE_TAG).assertCountEquals(0)
        rule.onAllNodesWithTag(HOME_PAUSE_CANCEL_TAG).assertCountEquals(0)
    }

    @Test
    fun anActivePauseShowsTheTimeAndACancelActionOf48dpThatIsNotFilled() {
        show(PauseLine(tomorrow = false, time = "14:30"))
        rule.onNodeWithText(context.getString(R.string.settings_pause_active, "14:30")).assertExists()
        rule.onNodeWithTag(HOME_PAUSE_CANCEL_TAG).assertHeightIsAtLeast(48.dp).assert(hasClickAction()).performClick()
        assertEquals(1, cancelled)
        rule.onAllNodesWithTag(PRIMARY_ACTION_TAG).assertCountEquals(0)
    }

    @Test
    fun theEndOfTheDayReadsUntilTomorrowAlsoInDarkTheme() {
        show(PauseLine(tomorrow = true, time = "00:00"), dark = true)
        rule.onNodeWithText(context.getString(R.string.settings_pause_active_tomorrow)).assertExists()
    }

    @Test
    fun pauseLineFollowsTheClockZoneAndLocale() {
        val utc = ZoneId.of("UTC")
        val now = Instant.parse("2026-06-01T12:00:00Z").toEpochMilli()
        val inHalfHour = now + 30 * 60_000L
        assertEquals(PauseLine(false, "12:30"), pauseLineOf(inHalfHour, now, utc, Locale.GERMANY))
        assertEquals(PauseLine(false, "14:30"), pauseLineOf(inHalfHour, now, ZoneId.of("Europe/Madrid"), Locale.GERMANY))
        val midnight = Instant.parse("2026-06-02T00:00:00Z").toEpochMilli()
        assertEquals(true, pauseLineOf(midnight, now, utc, Locale.ROOT)!!.tomorrow)
        // Ending at 00:30 tomorrow is a time, not "tomorrow".
        assertEquals(false, pauseLineOf(midnight + 30 * 60_000L, now, utc, Locale.ROOT)!!.tomorrow)
        // A past or missing end is no line.
        assertNull(pauseLineOf(now, now, utc, Locale.ROOT))
        assertNull(pauseLineOf(null, now, utc, Locale.ROOT))
    }
}
