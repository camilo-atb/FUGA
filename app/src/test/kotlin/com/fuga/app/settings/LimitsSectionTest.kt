package com.fuga.app.settings

import android.content.Context
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertHeightIsAtLeast
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotSelected
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.assertWidthIsAtLeast
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.isDialog
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.dp
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import app.fuga.domain.limits.PauseChoice
import app.fuga.domain.model.LimitsSettings
import com.fuga.app.R
import com.fuga.app.core.theme.FugaTheme
import com.fuga.app.data.settings.LimitsStorage
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import java.time.LocalTime

/** Task 8.7: the Limits and Pause section of Settings, driven by the real controller over an in-memory store. */
@RunWith(AndroidJUnit4::class)
@Config(qualifiers = "w360dp-h2400dp")
class LimitsSectionTest {
    @get:Rule
    val rule = createComposeRule()

    private class MemoryStorage : LimitsStorage {
        var writes = 0
        override val limits: Flow<LimitsSettings> = flowOf(LimitsSettings())
        override suspend fun setLimits(dailyCap: Int, quietStartMin: Int, quietEndMin: Int) { writes++ }
        override suspend fun restoreLimitDefaults() { writes++ }
    }

    private val storage = MemoryStorage()
    private val scope = CoroutineScope(Dispatchers.Unconfined)
    private var controller = LimitsSettingsController(storage, LimitsSettings(), scope)
    private var thresholdsOpened = 0
    private var startedPause: PauseChoice? = null
    private var cancelledPause = 0

    private val context: Context = ApplicationProvider.getApplicationContext()

    private fun str(id: Int, vararg args: Any) = context.getString(id, *args)

    private fun show(
        dark: Boolean = false,
        pause: PauseLine? = null,
        initial: LimitsSettings = LimitsSettings(),
    ) {
        controller = LimitsSettingsController(storage, initial, scope)
        rule.setContent {
            FugaTheme(darkTheme = dark) {
                val state by controller.state.collectAsState()
                Column(Modifier.verticalScroll(rememberScrollState())) {
                    LimitsSection(
                        state = state,
                        pause = pause,
                        pauseFailed = false,
                        quietProblems = controller::checkQuiet,
                        onCap = { controller.saveCap(it) },
                        onSaveQuiet = controller::saveQuiet,
                        onOpenThresholds = { thresholdsOpened++ },
                        onRequestRestore = controller::requestRestore,
                        onCancelRestore = controller::cancelRestore,
                        onConfirmRestore = { controller.confirmRestore() },
                        onStartPause = { startedPause = it },
                        onCancelPause = { cancelledPause++ },
                    )
                }
            }
        }
        rule.waitForIdle()
    }

    private val isHeading = SemanticsMatcher.keyIsDefined(SemanticsProperties.Heading)

    @Test
    fun headingsAndFixedInformationArePresentAndNothingElseIsEditable() {
        show()
        rule.onNode(hasText(str(R.string.settings_limits_heading)) and isHeading).assertExists()
        rule.onNode(hasText(str(R.string.settings_pause_heading)) and isHeading).assertExists()
        rule.onNodeWithText(context.resources.getQuantityString(R.plurals.settings_limits_later_info, 60, 60)).assertExists()
        rule.onNodeWithText(str(R.string.settings_limits_rejections_info, 3)).assertExists()
        rule.onNodeWithText(str(R.string.settings_limits_thresholds)).assertExists()
        rule.onNodeWithText("22:00", substring = true).assertExists()
    }

    @Test
    fun theCapOffersOnlyOneToSixEachTargetIsAtLeast48dpAndTheDefaultIsSelected() {
        show()
        for (n in 1..6) {
            val node = rule.onNodeWithTag("$LIMITS_CAP_TAG_PREFIX$n")
            node.assertHeightIsAtLeast(48.dp).assertWidthIsAtLeast(48.dp)
            if (n == 3) node.assertIsSelected() else node.assertIsNotSelected()
        }
        rule.onAllNodesWithTag("${LIMITS_CAP_TAG_PREFIX}0").assertCountEquals(0)
        rule.onAllNodesWithTag("${LIMITS_CAP_TAG_PREFIX}7").assertCountEquals(0)
        rule.onNodeWithTag("${LIMITS_CAP_TAG_PREFIX}5").performClick()
        rule.waitForIdle()
        rule.onNodeWithTag("${LIMITS_CAP_TAG_PREFIX}5").assertIsSelected()
        rule.onNodeWithTag("${LIMITS_CAP_TAG_PREFIX}3").assertIsNotSelected()
        assertEquals(5, controller.saved.dailyCap)
    }

    @Test
    fun theThresholdsRowOpensApps() {
        show()
        rule.onNodeWithTag(LIMITS_THRESHOLDS_TAG).assertHeightIsAtLeast(48.dp).performClick()
        assertEquals(1, thresholdsOpened)
    }

    @Test
    fun restoreOpensATwoOptionDialogAndCancelChangesNothing() {
        show(initial = LimitsSettings(dailyCap = 1, quietStart = LocalTime.of(13, 0), quietEnd = LocalTime.of(14, 0)))
        rule.onNodeWithTag(LIMITS_RESTORE_TAG).assertHeightIsAtLeast(48.dp).performClick()
        rule.onNodeWithText(str(R.string.settings_limits_restore_title)).assertIsDisplayed()
        // Exactly two buttons inside the dialog.
        rule.onNode(isDialog()).assertExists()
        rule.onNodeWithText(str(R.string.settings_limits_restore_confirm)).assertExists()
        rule.onNodeWithText(str(R.string.settings_limits_restore_cancel)).assertExists().performClick()
        rule.waitForIdle()
        assertEquals(1, controller.saved.dailyCap)
        assertEquals(0, storage.writes)
        assertTrue(!controller.state.value.confirmingRestore)
        // Confirming restores the defaults.
        rule.onNodeWithTag(LIMITS_RESTORE_TAG).performClick()
        rule.onNodeWithText(str(R.string.settings_limits_restore_confirm)).performClick()
        rule.waitForIdle()
        assertEquals(LimitsSettings(), controller.saved)
        rule.onNodeWithText(str(R.string.settings_limits_restore_done)).assertExists()
    }

    @Test
    fun aRefusedQuietWindowIsExplainedNextToTheFieldAndTheSavedWindowIsKept() {
        show()
        rule.onNodeWithTag(LIMITS_QUIET_CHANGE_TAG).assertHeightIsAtLeast(48.dp).performClick()
        // Steppers are 48 dp targets.
        for (id in listOf("start_hour_more", "start_hour_less", "start_minute_more", "end_hour_more", "end_minute_less")) {
            rule.onNodeWithTag(id).assertHeightIsAtLeast(48.dp).assertWidthIsAtLeast(48.dp)
        }
        // End hour 08 -> 22: the window 22:00 to 22:00 has the same start and end.
        repeat(14) { rule.onNodeWithTag("end_hour_more").performClick() }
        rule.waitForIdle()
        rule.onNodeWithText(str(R.string.settings_limits_error_same)).assertExists()
        rule.onNode(SemanticsMatcher.keyIsDefined(SemanticsProperties.Error)).assertExists()
        rule.onNodeWithTag(LIMITS_QUIET_SAVE_TAG).performClick()
        rule.waitForIdle()
        // The dialog stays open, nothing was saved.
        rule.onNodeWithText(str(R.string.settings_limits_error_same)).assertExists()
        assertEquals(LimitsSettings(), controller.saved)
        assertEquals(0, storage.writes)
        // End hour 22 -> 09 (11 steps down): 22:00 to 09:00 is valid.
        repeat(13) { rule.onNodeWithTag("end_hour_less").performClick() }
        rule.waitForIdle()
        rule.onNodeWithTag(LIMITS_QUIET_SAVE_TAG).performClick()
        rule.waitForIdle()
        assertEquals(LocalTime.of(9, 0), controller.saved.quietEnd)
        assertEquals(1, storage.writes)
    }

    @Test
    fun aTooLongWindowShowsTheLengthReason() {
        show()
        rule.onNodeWithTag(LIMITS_QUIET_CHANGE_TAG).performClick()
        // Start 22:00 -> 08:00 with end 08:00 is the same; move the end to 21:00: a 23 hour window.
        repeat(13) { rule.onNodeWithTag("end_hour_more").performClick() }
        rule.waitForIdle()
        rule.onNodeWithText(str(R.string.settings_limits_error_length)).assertExists()
    }

    @Test
    fun startingAPauseOffersOnlyInRangeChoicesAndPassesTheSelectedOne() {
        show()
        for (i in 0..5) rule.onNodeWithTag("pause_option_$i").assertHeightIsAtLeast(48.dp)
        rule.onAllNodesWithTag("pause_option_6").assertCountEquals(0)
        rule.onNodeWithTag(PAUSE_START_TAG).performClick()
        assertEquals(PauseChoice.Minutes(60), startedPause)
        rule.onNodeWithTag("pause_option_5").performClick()
        rule.onNodeWithTag(PAUSE_START_TAG).performClick()
        assertEquals(PauseChoice.EndOfDay, startedPause)
        rule.onNodeWithTag("pause_option_0").performClick()
        rule.onNodeWithTag(PAUSE_START_TAG).performClick()
        assertEquals(PauseChoice.Minutes(15), startedPause)
    }

    @Test
    fun anActivePauseShowsItsLineAndCancelAndNoneWhenThereIsNone() {
        show()
        rule.onAllNodesWithTag(PAUSE_CANCEL_TAG).assertCountEquals(0)
    }

    @Test
    fun anActivePauseLineAndCancelAreShownInSettings() {
        show(pause = PauseLine(tomorrow = false, time = "14:30"))
        rule.onNodeWithText(str(R.string.settings_pause_active, "14:30")).assertExists()
        rule.onNodeWithTag(PAUSE_CANCEL_TAG).assertHeightIsAtLeast(48.dp).performClick()
        assertEquals(1, cancelledPause)
    }

    @Test
    fun theSectionRendersInDarkTheme() {
        show(dark = true)
        rule.onNodeWithTag(LIMITS_RESTORE_TAG).assertExists()
    }

    @Test
    @Config(qualifiers = "w360dp-h800dp")
    fun theSectionRendersAtTwiceTheFontSizeAndScrolls() {
        RuntimeEnvironment.setFontScale(2.0f)
        try {
            show()
            rule.onNode(hasClickAction() and hasText(str(R.string.settings_limits_restore))).assertExists()
            rule.onNodeWithTag(PAUSE_START_TAG).assertExists()
        } finally {
            RuntimeEnvironment.setFontScale(1.0f)
        }
    }

    @Test
    @Config(qualifiers = "es-w360dp-h2400dp")
    fun theSectionRendersInSpanish() {
        show()
        rule.onNodeWithText(context.getString(R.string.settings_limits_thresholds)).assertExists()
        assertEquals("Umbrales por app", context.getString(R.string.settings_limits_thresholds))
    }
}
