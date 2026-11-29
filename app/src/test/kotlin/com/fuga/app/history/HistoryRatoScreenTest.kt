package com.fuga.app.history

import android.content.Context
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performScrollToNode
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import app.fuga.domain.history.HistoryEntry
import app.fuga.domain.history.HistoryRatoTime
import app.fuga.domain.history.HistorySpace
import app.fuga.domain.rato.RatoDisplay
import com.fuga.app.R
import com.fuga.app.core.theme.FugaTheme
import com.fuga.app.core.theme.Landscape
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import org.junit.After
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

/**
 * The Rato in the History screen (task 20.9; requirements 18.14, 18.15, 18.18, 10.16; D32-N7, N9, N14): the Arrival row gains the
 * time, a manual Rato is its own row, one sentence per row for a screen reader, "Demo" first, no seconds and no 12 hours.
 */
@RunWith(AndroidJUnit4::class)
@Config(qualifiers = "w360dp-h2400dp")
class HistoryRatoScreenTest {
    @get:Rule
    val rule = createComposeRule()

    private val context: Context = ApplicationProvider.getApplicationContext()
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    @After
    fun tearDown() = scope.cancel()

    private fun s(id: Int, vararg args: Any) = context.getString(id, *args)

    private fun arrival(id: Long, at: Long, time: HistoryRatoTime?, demo: Boolean = false, linked: Boolean = false) =
        HistoryEntry.Arrival(id, at, demo, HistorySpace.Named("Desk"), linked, time)

    private fun rato(id: Long, at: Long, time: HistoryRatoTime, intention: String = "Read", space: String? = null, demo: Boolean = false) =
        HistoryEntry.RatoEntry(id, at, demo, intention, space, time)

    private fun show(vararg entries: HistoryEntry, dark: Boolean = false, landscape: Landscape = Landscape.BOSQUE) {
        val controller = HistoryController(FakeHistoryRepository(entries.toList()), scope)
        rule.setContent { FugaTheme(darkTheme = dark, landscape = landscape) { HistoryScreen(controller, TestHistoryFormats()) } }
        rule.waitForIdle()
    }

    private fun minutes(n: Int) = HistoryRatoTime.Closed(RatoDisplay.Minutes(n))

    @Test
    fun theArrivalRowGainsTheTimeInTheSameSentenceAndThereIsNoSecondRow() {
        show(arrival(1, 5_000, minutes(42), linked = true))
        val sentence = "T5000. ${s(R.string.history_kind_arrival)}. ${s(R.string.history_arrival_line, "Desk")}. " +
            "${s(R.string.history_after_invitation)}. ${s(R.string.history_rato_duration, s(R.string.rato_duration_minutes, 42))}"
        rule.onNode(hasContentDescription(sentence)).assertIsDisplayed()
        rule.onAllNodesWithTag(HISTORY_RATO_GLYPH_TAG, useUnmergedTree = true).assertCountEquals(0)
    }

    @Test
    fun aManualRatoIsItsOwnRowWithTheIntentionAndDemoFirst() {
        show(rato(1, 6_000, minutes(42), demo = true))
        val sentence = "${s(R.string.history_demo)}. T6000. ${s(R.string.history_kind_rato)}. " +
            "${s(R.string.history_intention_line, "Read")}. ${s(R.string.history_rato_duration, s(R.string.rato_duration_minutes, 42))}"
        rule.onNode(hasContentDescription(sentence)).assertIsDisplayed()
        rule.onAllNodesWithTag(HISTORY_RATO_GLYPH_TAG, useUnmergedTree = true).assertCountEquals(1)
    }

    @Test
    fun aRatoWhoseArrivalWasRemovedShowsTheSpaceName() {
        show(rato(1, 6_000, minutes(5), space = "Desk"))
        val sentence = "T6000. ${s(R.string.history_kind_rato)}. ${s(R.string.history_arrival_line, "Desk")}. " +
            s(R.string.history_rato_duration, s(R.string.rato_duration_minutes, 5))
        rule.onNode(hasContentDescription(sentence)).assertIsDisplayed()
    }

    @Test
    fun underAMinuteAndHoursUseTheirOwnWords() {
        show(
            rato(2, 7_000, HistoryRatoTime.Closed(RatoDisplay.LessThanOneMinute)),
            rato(1, 6_000, HistoryRatoTime.Closed(RatoDisplay.HoursMinutes(1, 5))),
        )
        rule.onNode(hasContentDescription("T7000. ${s(R.string.history_kind_rato)}. ${s(R.string.history_intention_line, "Read")}. " +
            s(R.string.history_rato_duration, s(R.string.rato_duration_less)))).assertIsDisplayed()
        rule.onNode(hasContentDescription("T6000. ${s(R.string.history_kind_rato)}. ${s(R.string.history_intention_line, "Read")}. " +
            s(R.string.history_rato_duration, s(R.string.rato_duration_hours_minutes, 1, 5)))).assertIsDisplayed()
    }

    @Test
    fun anUnfinishedRatoSaysSoAndNeverShowsTwelveHours() {
        show(rato(1, 6_000, HistoryRatoTime.Unfinished), arrival(2, 7_000, HistoryRatoTime.Unfinished))
        val own = "T6000. ${s(R.string.history_kind_rato)}. ${s(R.string.history_intention_line, "Read")}. ${s(R.string.rato_unfinished)}"
        rule.onNode(hasContentDescription(own)).assertIsDisplayed()
        rule.onNode(hasContentDescription("T7000. ${s(R.string.history_kind_arrival)}. ${s(R.string.history_arrival_line, "Desk")}. ${s(R.string.rato_unfinished)}"))
            .assertIsDisplayed()
        assertNoText("12")
    }

    @Test
    fun noRowShowsSecondsOrATotalOrACounter() {
        show(arrival(1, 5_000, minutes(42)), rato(2, 6_000, minutes(3)), rato(3, 7_000, HistoryRatoTime.Unfinished))
        val shown = rule.onRoot().fetchSemanticsNode().let { collectTexts(it) }
        assertFalse(shown.any { Regex("\\d+\\s?s\\b|seconds|×|total", RegexOption.IGNORE_CASE).containsMatchIn(it) })
    }

    @Test
    fun twoRatosAreTwoRowsAndNeverCollapsed() {
        show(rato(2, 6_000, minutes(3)), rato(1, 5_000, minutes(3)))
        rule.onAllNodesWithTag(HISTORY_RATO_GLYPH_TAG, useUnmergedTree = true).assertCountEquals(2)
    }

    @Test
    fun theDarkThemeShowsTheSameRows() {
        show(arrival(1, 5_000, minutes(42)), dark = true)
        rule.onNode(hasContentDescription("T5000. ${s(R.string.history_kind_arrival)}. ${s(R.string.history_arrival_line, "Desk")}. " +
            s(R.string.history_rato_duration, s(R.string.rato_duration_minutes, 42)))).assertIsDisplayed()
    }

    @Test
    @Config(qualifiers = "es-w360dp-h2400dp")
    fun spanishRowsUseRatoAndTheTimeWords() {
        show(rato(1, 6_000, minutes(42)), arrival(2, 7_000, HistoryRatoTime.Unfinished))
        rule.onNode(hasText("Rato")).assertIsDisplayed()
        rule.onNode(hasText("Rato sin cerrar")).assertIsDisplayed()
        rule.onNode(hasText("Tiempo: 42 min")).assertIsDisplayed()
    }

    @Test
    fun marShowsTheSameRatoRowsInLightAndDark() {
        show(rato(1, 6_000, minutes(42), demo = true), arrival(2, 7_000, HistoryRatoTime.Unfinished), landscape = Landscape.MAR, dark = true)
        rule.onNode(hasContentDescription("${s(R.string.history_demo)}. T6000. ${s(R.string.history_kind_rato)}. ${s(R.string.history_intention_line, "Read")}. " +
            s(R.string.history_rato_duration, s(R.string.rato_duration_minutes, 42)))).assertIsDisplayed()
        rule.onNode(hasContentDescription("T7000. ${s(R.string.history_kind_arrival)}. ${s(R.string.history_arrival_line, "Desk")}. ${s(R.string.rato_unfinished)}"))
            .assertIsDisplayed()
    }

    @Test
    fun at200PercentFontALongIntentionOfARatoReadsInFull() {        RuntimeEnvironment.setFontScale(2.0f)
        show(rato(1, 6_000, minutes(42), intention = "Read a few pages of a book"))
        rule.onNodeWithTag(HISTORY_LIST_TAG).performScrollToNode(hasText("Read a few pages of a book"))
        rule.onNode(hasText("Read a few pages of a book")).assertIsDisplayed()
    }

    private fun assertNoText(fragment: String) {
        assertTrue("found $fragment", collectTexts(rule.onRoot().fetchSemanticsNode()).none { it.contains(fragment) })
    }

    private fun collectTexts(node: androidx.compose.ui.semantics.SemanticsNode): List<String> {
        val own = node.config.getOrNull(SemanticsProperties.Text)?.map { it.text }.orEmpty() +
            node.config.getOrNull(SemanticsProperties.ContentDescription).orEmpty()
        return own + node.children.flatMap { collectTexts(it) }
    }
}
