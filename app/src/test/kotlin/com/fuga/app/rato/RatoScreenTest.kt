package com.fuga.app.rato

import android.content.Context
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertHeightIsAtLeast
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isHeading
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.unit.dp
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import app.fuga.domain.rato.Rato
import app.fuga.domain.rato.RatoDisplay
import app.fuga.domain.rato.RatoEndedBy
import app.fuga.domain.rato.RatoStartedBy
import com.fuga.app.R
import com.fuga.app.core.theme.FugaTheme
import com.fuga.app.core.theme.Landscape
import com.fuga.app.core.ui.PRIMARY_ACTION_TAG
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

/**
 * The active-Rato screen, the Rato message and the time words (tasks 20.12 and 20.13; requirements 18.5 to 18.9, 14.1 to 14.6;
 * D32-N5, N9, N16, N17): one primary action, whole minutes, no live region on the time, a current description for focus,
 * 200 % font, light and dark, Bosque and Mar, EN and ES, and the messages with no praise and no 12 hours.
 */
@RunWith(AndroidJUnit4::class)
@Config(qualifiers = "w360dp-h2400dp")
class RatoScreenTest {
    @get:Rule
    val rule = createComposeRule()

    private val context: Context = ApplicationProvider.getApplicationContext()
    private fun s(id: Int, vararg args: Any) = context.getString(id, *args)
    private var ended = 0

    private fun ui(space: String? = "Desk", display: RatoDisplay = RatoDisplay.Minutes(42), intention: String = "Read") =
        RatoActiveUi(intention, space, "6:24 PM", display)

    private fun show(ui: RatoActiveUi = ui(), dark: Boolean = false, landscape: Landscape = Landscape.BOSQUE) {
        rule.setContent { FugaTheme(darkTheme = dark, landscape = landscape) { RatoContent(ui, onEnd = { ended++ }) } }
        rule.waitForIdle()
    }

    // ---- the screen

    @Test
    fun theScreenShowsTheIntentionAsHeadingTheSpaceLineAndOnePrimaryEndAction() {
        show()
        rule.onNode(hasText("Read") and isHeading()).assertIsDisplayed()
        rule.onNode(hasText(s(R.string.rato_since_space, "Desk", "6:24 PM"))).assertIsDisplayed()
        rule.onNode(hasText(s(R.string.rato_in_progress))).assertIsDisplayed()
        rule.onNodeWithTag(RATO_TIME_TAG).assert(hasText(s(R.string.rato_duration_minutes, 42)))
        rule.onAllNodesWithTag(PRIMARY_ACTION_TAG).assertCountEquals(1)
        rule.onNodeWithTag(PRIMARY_ACTION_TAG).assert(hasText(s(R.string.rato_end))).assertHeightIsAtLeast(56.dp)
        rule.onNodeWithTag(PRIMARY_ACTION_TAG).performClick()
        assertEquals(1, ended)
    }

    @Test
    fun aManualRatoSaysOnlyTheStartTime() {
        show(ui(space = null))
        rule.onNode(hasText(s(R.string.rato_since_manual, "6:24 PM"))).assertIsDisplayed()
    }

    @Test
    fun theTimeHasACurrentDescriptionForFocusAndIsNotALiveRegion() {
        show(ui(display = RatoDisplay.Minutes(42)))
        rule.onNodeWithTag(RATO_TIME_TAG).assert(hasContentDescription(context.resources.getQuantityString(R.plurals.rato_active_cd, 42, 42)))
        rule.onNodeWithTag(RATO_TIME_TAG).assert(SemanticsMatcher.keyNotDefined(SemanticsProperties.LiveRegion))
    }

    @Test
    fun theTimeWordsAreWholeMinutesOnly() {
        assertEquals("Less than 1 min", context.resources.ratoTime(RatoDisplay.LessThanOneMinute))
        assertEquals("42 min", context.resources.ratoTime(RatoDisplay.Minutes(42)))
        assertEquals("1 h 05 min", context.resources.ratoTime(RatoDisplay.HoursMinutes(1, 5)))
        assertEquals("In progress, less than a minute", context.resources.ratoActiveDescription(RatoDisplay.LessThanOneMinute))
        assertEquals("In progress, 1 minute", context.resources.ratoActiveDescription(RatoDisplay.Minutes(1)))
        assertEquals("In progress, 65 minutes", context.resources.ratoActiveDescription(RatoDisplay.HoursMinutes(1, 5)))
    }

    @Test
    fun at200PercentFontTheTimeWrapsAndTheEndActionIsReachable() {
        RuntimeEnvironment.setFontScale(2.0f)
        show(ui(display = RatoDisplay.HoursMinutes(11, 59), intention = "Read a few pages of a book"))
        rule.onNode(hasText("Read a few pages of a book")).performScrollTo().assertIsDisplayed()
        rule.onNodeWithTag(RATO_TIME_TAG).performScrollTo().assertIsDisplayed()
        rule.onNodeWithTag(PRIMARY_ACTION_TAG).performScrollTo().assertIsDisplayed()
    }

    @Test
    fun theSameScreenWorksInDarkAndInMar() {
        val theme = androidx.compose.runtime.mutableStateOf(false to Landscape.BOSQUE)
        rule.setContent { FugaTheme(darkTheme = theme.value.first, landscape = theme.value.second) { RatoContent(ui(), onEnd = {}) } }
        for (dark in listOf(false, true)) for (landscape in Landscape.entries) {
            theme.value = dark to landscape
            rule.waitForIdle()
            rule.onAllNodesWithTag(PRIMARY_ACTION_TAG).assertCountEquals(1)
            rule.onNodeWithTag(RATO_TIME_TAG).assertIsDisplayed()
        }
    }

    @Test
    @Config(qualifiers = "es-w360dp-h2400dp")
    fun inSpanishTheScreenUsesRato() {
        show()
        rule.onNode(hasText("En Desk desde las 6:24 PM")).assertIsDisplayed()
        rule.onNode(hasText("En curso")).assertIsDisplayed()
        rule.onNodeWithTag(PRIMARY_ACTION_TAG).assert(hasText("Terminar el rato"))
        rule.onNodeWithTag(RATO_TIME_TAG).assert(hasContentDescription("En curso, 42 minutos"))
    }

    @Test
    fun theScreenHasNoPauseGoalNoteOrSecondAction() {
        show()
        rule.onAllNodesWithTag(PRIMARY_ACTION_TAG).assertCountEquals(1)
        val clickable = rule.onAllNodes(androidx.compose.ui.test.hasClickAction()).fetchSemanticsNodes()
        assertEquals(1, clickable.size)
    }

    @Test
    fun theActiveUiFromARatoCountsWholeMinutesAndNeverNegative() {
        val r = rato(startedAt = 1_000_000)
        assertEquals(RatoDisplay.Minutes(42), ratoActiveUi(r, 1_000_000 + 42 * 60_000 + 59_000) { "t" }.display)
        assertEquals(RatoDisplay.LessThanOneMinute, ratoActiveUi(r, 1_000_000 + 59_000) { "t" }.display)
        assertEquals(RatoDisplay.LessThanOneMinute, ratoActiveUi(r, 1_000_000 - 5 * 60_000) { "t" }.display)
        assertEquals(RatoDisplay.HoursMinutes(1, 5), ratoActiveUi(r, 1_000_000 + 65 * 60_000) { "t" }.display)
        assertFalse(ratoActiveUi(r, 5_000_000) { "t" }.toString().contains("Read"))
    }

    // ---- the message

    private fun rato(
        startedAt: Long = 0, seconds: Long? = null, space: String? = "Desk", intention: String = "Read",
        unclosed: Boolean = false,
    ) = Rato(
        id = 1, startedAtMs = startedAt, endedAtMs = seconds?.let { startedAt + it * 1000 }, durationSeconds = seconds,
        startedBy = if (space != null) RatoStartedBy.NFC else RatoStartedBy.MANUAL,
        endedBy = if (seconds == null) null else if (unclosed) RatoEndedBy.AUTO_CAP else RatoEndedBy.MANUAL,
        unclosed = unclosed, intentionId = 1, spaceId = null, arrivalId = null, intentionTextSnapshot = intention,
        spaceNameSnapshot = space, demo = false,
    )

    private fun text(notice: RatoNotice) = context.resources.ratoNoticeText(notice)

    @Test
    fun theEndMessageNamesTheTimeAndTheSpaceOrTheIntention() {
        assertEquals("Stay ended: 42 min at Desk", text(RatoNotice.Ended(rato(seconds = 42 * 60))))
        assertEquals("Stay ended: 42 min with Read", text(RatoNotice.Ended(rato(seconds = 42 * 60, space = null))))
        assertEquals("Stay ended: less than 1 min at Desk", text(RatoNotice.Ended(rato(seconds = 59))))
        assertEquals("Stay ended: less than 1 min with Read", text(RatoNotice.Ended(rato(seconds = 59, space = null))))
        assertEquals("Stay ended: 1 h 05 min at Desk", text(RatoNotice.Ended(rato(seconds = 65 * 60))))
    }

    @Test
    fun anUnfinishedStayNeverShowsTheTwelveHours() {
        val t = text(RatoNotice.Ended(rato(seconds = 12 * 3600, unclosed = true)))
        assertEquals("Unfinished stay", t)
        assertFalse(t.contains("12"))
    }

    @Test
    fun theStartAndFailureMessagesAreNeutral() {
        assertEquals("Stay started", text(RatoNotice.Started))
        assertTrue(text(RatoNotice.StartFailed).contains("Nothing was changed"))
    }

    @Test
    @Config(qualifiers = "es-w360dp-h2400dp")
    fun theSpanishMessagesUseRato() {
        assertEquals("Rato terminado: 42 min en Desk", text(RatoNotice.Ended(rato(seconds = 42 * 60))))
        assertEquals("Rato terminado: 42 min con Read", text(RatoNotice.Ended(rato(seconds = 42 * 60, space = null))))
        assertEquals("Rato terminado: menos de 1 min en Desk", text(RatoNotice.Ended(rato(seconds = 10))))
        assertEquals("Rato sin cerrar", text(RatoNotice.Ended(rato(seconds = 12 * 3600, unclosed = true))))
        assertEquals("Rato empezado", text(RatoNotice.Started))
    }

    @Test
    fun theNoticeCardIsAPoliteLiveRegionWithNoButton() {
        rule.setContent { FugaTheme(darkTheme = false) { RatoNoticeCard(RatoNotice.Started) } }
        rule.waitForIdle()
        rule.onNodeWithTag(RATO_NOTICE_TAG).assertIsDisplayed()
        val node = rule.onNode(hasText("Stay started")).fetchSemanticsNode()
        assertEquals(androidx.compose.ui.semantics.LiveRegionMode.Polite, node.config[SemanticsProperties.LiveRegion])
        assertEquals(0, rule.onAllNodes(androidx.compose.ui.test.hasClickAction()).fetchSemanticsNodes().size)
    }
}
