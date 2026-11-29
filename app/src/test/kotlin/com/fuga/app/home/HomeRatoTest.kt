package com.fuga.app.home

import android.content.Context
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertHeightIsAtLeast
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isHeading
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.unit.dp
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import app.fuga.domain.detection.DetectionStatus
import app.fuga.domain.home.HomeInputs
import app.fuga.domain.home.HomeNotice
import app.fuga.domain.home.HomeStateReducer
import app.fuga.domain.home.PermissionsState
import app.fuga.domain.rato.RatoDisplay
import com.fuga.app.A11yAsserts
import com.fuga.app.R
import com.fuga.app.core.theme.FugaTheme
import com.fuga.app.core.theme.Landscape
import com.fuga.app.core.ui.PRIMARY_ACTION_TAG
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

/**
 * Home with and without a Rato (task 20.12; requirements 18.4 to 18.9; D32-N8, N16, N17, D16): one PRIMARY action per state,
 * the tonal "Start a stay" that is never primary, the outlined "Stop detection" kept, "Start detection" quiet during a Rato,
 * the one-line summary (no concatenation), the sheet for several Intentions, light and dark, Bosque and Mar, ES and EN,
 * 200 % font. Running it on the Motorola is still pending.
 */
@RunWith(AndroidJUnit4::class)
@Config(qualifiers = "w360dp-h2400dp")
class HomeRatoTest {
    @get:Rule
    val rule = createComposeRule()

    private val context: Context = ApplicationProvider.getApplicationContext()
    private fun s(id: Int, vararg args: Any) = context.getString(id, *args)

    private val started = mutableListOf<Long>()
    private var ended = 0
    private var opened = 0
    private val permissions = PermissionsState(true, true, true, false)

    private fun notices(status: DetectionStatus, rato: Boolean = false, apps: Int = 1, intentions: Int = 1) =
        HomeStateReducer.reduce(HomeInputs(permissions, apps, intentions, status, onboardingPending = false, ratoActive = rato))

    private fun one() = HomeIntentions("Read", null, emptyList(), listOf(RatoChoice(1, "Read")))
    private fun several() = HomeIntentions("Walk", null, listOf("Read"), listOf(RatoChoice(2, "Walk"), RatoChoice(1, "Read")))
    private fun rato(space: String? = "Desk", display: RatoDisplay = RatoDisplay.Minutes(42), intention: String = "Read") =
        HomeRato(intention, space, "6:24 PM", display)

    private fun show(
        list: List<HomeNotice>,
        intentions: HomeIntentions? = one(),
        rato: HomeRato? = null,
        dark: Boolean = false,
        landscape: Landscape = Landscape.BOSQUE,
    ) {
        rule.setContent {
            FugaTheme(darkTheme = dark, landscape = landscape) {
                Box(Modifier.fillMaxSize()) {
                    HomeContent(
                        notices = list,
                        exitExplanation = null,
                        startOutcome = null,
                        openFailed = false,
                        onContinueSetup = {},
                        onNavigate = {},
                        onOpenSettings = {},
                        onStartDetection = {},
                        onStopDetection = {},
                        intentions = intentions,
                        rato = rato,
                        onStartRato = { started += it },
                        onEndRato = { ended++ },
                        onOpenRato = { opened++ },
                    )
                }
            }
        }
        rule.waitForIdle()
    }

    private fun top(text: String) = rule.onNode(hasText(text) and hasClickAction()).getUnclippedBoundsInRoot().top

    // ---- no Rato: "Start a stay" is a visible tonal secondary action, never the primary one (D32-N8)

    @Test
    fun withDetectionActiveThereIsNoPrimaryStopKeepsItsOutlineAndStartIsTonal() {
        show(notices(DetectionStatus.ACTIVE))
        rule.onAllNodesWithTag(PRIMARY_ACTION_TAG).assertCountEquals(0)
        rule.onNode(hasText(s(R.string.home_detection_stop_action)) and hasClickAction()).assertIsDisplayed().assertHeightIsAtLeast(56.dp)
        rule.onNode(hasText(s(R.string.rato_start)) and hasClickAction()).assertIsDisplayed().assertHeightIsAtLeast(56.dp)
    }

    @Test
    fun withDetectionStoppedStartDetectionIsThePrimaryAndTheTonalStartSitsBelowIt() {
        show(notices(DetectionStatus.DETECTION_STOPPED))
        rule.onAllNodesWithTag(PRIMARY_ACTION_TAG).assertCountEquals(1)
        rule.onNodeWithTag(PRIMARY_ACTION_TAG).assert(hasText(s(R.string.home_detection_start_action)))
        assertTrue(top(s(R.string.home_detection_start_action)) < top(s(R.string.rato_start)))
    }

    @Test
    fun theTonalStartIsNeverTheOnePrimaryEvenWhenNothingElseLeads() {
        show(notices(DetectionStatus.ACTIVE))
        rule.onAllNodesWithTag(PRIMARY_ACTION_TAG).assertCountEquals(0)
        // The tonal start carries its own tag, never the primary one.
        rule.onNodeWithTag(HOME_RATO_START_TAG).assert(hasText(s(R.string.rato_start)))
    }

    @Test
    fun oneActiveIntentionStartsAtOnceWithoutASheet() {
        show(notices(DetectionStatus.ACTIVE))
        rule.onNode(hasText(s(R.string.rato_start))).performScrollTo().performClick()
        rule.waitForIdle()
        assertEquals(listOf(1L), started)
        rule.onAllNodesWithTag(HOME_RATO_SHEET_TAG).assertCountEquals(0)
    }

    @Test
    fun severalIntentionsOpenASheetWithOneRowEachAndChoosingStartsThatOne() {
        show(notices(DetectionStatus.ACTIVE), intentions = several())
        rule.onNode(hasText(s(R.string.rato_start))).performScrollTo().performClick()
        rule.waitForIdle()
        rule.onNodeWithTag(HOME_RATO_SHEET_TAG).assertIsDisplayed()
        rule.onNode(hasText(s(R.string.rato_choose_title)) and isHeading()).assertIsDisplayed()
        rule.onNode(hasText("Read") and hasClickAction()).assertHeightIsAtLeast(64.dp)
        assertTrue(started.isEmpty()) // opening the sheet starts nothing
        rule.onNode(hasText("Read") and hasClickAction()).performClick()
        rule.waitForIdle()
        assertEquals(listOf(1L), started)
        rule.onAllNodesWithTag(HOME_RATO_SHEET_TAG).assertCountEquals(0)
    }

    @Test
    fun withoutAnActiveIntentionThereIsNoOffer() {
        show(notices(DetectionStatus.ACTIVE, intentions = 0), intentions = null)
        rule.onAllNodesWithTag(HOME_RATO_START_TAG).assertCountEquals(0)
        rule.onAllNodesWithText(s(R.string.rato_start)).assertCountEquals(0)
    }

    // ---- active Rato: "End the stay" is the only primary

    @Test
    fun withARatoEndTheStayIsTheOnlyPrimaryAndStartIsGone() {
        show(notices(DetectionStatus.ACTIVE, rato = true), rato = rato())
        rule.onAllNodesWithTag(PRIMARY_ACTION_TAG).assertCountEquals(1)
        rule.onNodeWithTag(PRIMARY_ACTION_TAG).assert(hasText(s(R.string.rato_end))).assertHeightIsAtLeast(56.dp)
        rule.onAllNodesWithText(s(R.string.rato_start)).assertCountEquals(0)
        rule.onNode(hasText(s(R.string.home_detection_stop_action)) and hasClickAction()).assertIsDisplayed() // keeps its outline
        rule.onNodeWithTag(PRIMARY_ACTION_TAG).performClick()
        assertEquals(1, ended)
    }

    @Test
    fun withARatoAndDetectionStoppedStartDetectionIsQuietAndNotPrimary() {
        show(notices(DetectionStatus.DETECTION_STOPPED, rato = true), rato = rato())
        rule.onAllNodesWithTag(PRIMARY_ACTION_TAG).assertCountEquals(1)
        rule.onNodeWithTag(PRIMARY_ACTION_TAG).assert(hasText(s(R.string.rato_end)))
        rule.onNode(hasText(s(R.string.home_detection_start_action)) and hasClickAction()).assertIsDisplayed().assertHeightIsAtLeast(48.dp)
    }

    @Test
    fun withARatoNoOtherNoticeTakesThePrimary() {
        show(notices(DetectionStatus.PERMISSION_MISSING, rato = true, apps = 0), rato = rato())
        rule.onAllNodesWithTag(PRIMARY_ACTION_TAG).assertCountEquals(1)
        rule.onNodeWithTag(PRIMARY_ACTION_TAG).assert(hasText(s(R.string.rato_end)))
    }

    @Test
    fun theSummaryLineIsOneStringWithSpaceStartAndWholeMinutes() {
        show(notices(DetectionStatus.ACTIVE, rato = true), rato = rato())
        val line = s(R.string.home_rato_line_space, "Desk", "6:24 PM", s(R.string.rato_duration_minutes, 42))
        rule.onNodeWithTag(HOME_RATO_LINE_TAG).assert(hasText(line)).assertHeightIsAtLeast(48.dp).assert(hasClickAction())
        rule.onNodeWithTag(HOME_RATO_LINE_TAG).performClick()
        assertEquals(1, opened)
    }

    @Test
    fun aManualRatoHasNoSpaceInItsLine() {
        show(notices(DetectionStatus.ACTIVE, rato = true), rato = rato(space = null, display = RatoDisplay.HoursMinutes(1, 5)))
        val line = s(R.string.home_rato_line_manual, "6:24 PM", s(R.string.rato_duration_hours_minutes, 1, 5))
        rule.onNodeWithTag(HOME_RATO_LINE_TAG).assert(hasText(line))
    }

    @Test
    fun lessThanAMinuteIsWrittenAndThereAreNeverSeconds() {
        show(notices(DetectionStatus.ACTIVE, rato = true), rato = rato(display = RatoDisplay.LessThanOneMinute))
        rule.onNodeWithTag(HOME_RATO_LINE_TAG).assert(hasText(s(R.string.rato_duration_less), substring = true))
    }

    @Test
    fun theTimeIsNotALiveRegionAndTheIntentionIsTheScreenHeading() {
        show(notices(DetectionStatus.ACTIVE, rato = true), rato = rato())
        rule.onNodeWithTag(HOME_RATO_LINE_TAG).assert(SemanticsMatcher.keyNotDefined(SemanticsProperties.LiveRegion))
        rule.onNode(hasText("Read") and isHeading()).assertIsDisplayed()
    }

    @Test
    fun theActiveRatoShowsItsOwnIntentionNotTheNewestOne() {
        show(notices(DetectionStatus.ACTIVE, rato = true), intentions = several(), rato = rato(intention = "Read"))
        rule.onNode(hasText("Read") and isHeading()).assertIsDisplayed()
    }

    // ---- appearance

    @Test
    fun theSamePrimaryRuleHoldsInDarkAndInMar() {
        val theme = mutableStateOf(false to Landscape.BOSQUE)
        rule.setContent {
            FugaTheme(darkTheme = theme.value.first, landscape = theme.value.second) {
                HomeContent(
                    notices = notices(DetectionStatus.ACTIVE, rato = true), exitExplanation = null, startOutcome = null,
                    openFailed = false, onContinueSetup = {}, onNavigate = {}, onOpenSettings = {}, onStartDetection = {},
                    onStopDetection = {}, intentions = one(), rato = rato(),
                )
            }
        }
        for (dark in listOf(false, true)) {
            for (landscape in Landscape.entries) {
                theme.value = dark to landscape
                rule.waitForIdle()
                rule.onAllNodesWithTag(PRIMARY_ACTION_TAG).assertCountEquals(1)
                rule.onNodeWithTag(PRIMARY_ACTION_TAG).assert(hasText(s(R.string.rato_end)))
            }
        }
    }

    @Test
    fun at200PercentFontTheEndActionIsReachableByScrolling() {
        RuntimeEnvironment.setFontScale(2.0f)
        show(notices(DetectionStatus.ACTIVE, rato = true), rato = rato())
        rule.onNodeWithTag(PRIMARY_ACTION_TAG).performScrollTo().assertIsDisplayed()
        rule.onNodeWithTag(HOME_RATO_LINE_TAG).performScrollTo().assertIsDisplayed()
    }

    @Test
    @Config(qualifiers = "es-w360dp-h2400dp")
    fun inSpanishTheActionsAndTheLineUseRato() {
        show(notices(DetectionStatus.ACTIVE, rato = true), rato = rato())
        rule.onNode(hasText("Terminar el rato") and hasClickAction()).assertIsDisplayed()
        rule.onNodeWithTag(HOME_RATO_LINE_TAG).assert(hasText("En Desk desde 6:24 PM", substring = true))
        rule.onNodeWithTag(HOME_RATO_LINE_TAG).assert(hasText("42 min", substring = true))
    }

    @Test
    @Config(qualifiers = "es-w360dp-h2400dp")
    fun inSpanishTheStartActionIsEmpezarUnRato() {
        show(notices(DetectionStatus.ACTIVE))
        rule.onNode(hasText("Empezar un rato") and hasClickAction()).assertIsDisplayed()
    }

    @Test
    fun theRatoNoticeLeadsInTheRanking() {
        assertEquals(0, leadRank(HomeNotice.RatoActive))
        val others = listOf(
            HomeNotice.ContinueSetup, HomeNotice.Detection(DetectionStatus.ACTIVE), HomeNotice.Detection(DetectionStatus.DETECTION_STOPPED),
            HomeNotice.Detection(DetectionStatus.RESTRICTED), HomeNotice.Detection(DetectionStatus.PERMISSION_MISSING),
            HomeNotice.NoApps, HomeNotice.NotificationsMissing, HomeNotice.BatteryHint, HomeNotice.NoIntention,
        )
        assertTrue(others.all { leadRank(it) > leadRank(HomeNotice.RatoActive) })
    }

    // ---- accessibility pass (task 20.14): focus order = visual order, targets, one primary per state, empty state

    private fun assertOrderAndTargets(label: String) {
        val units = A11yAsserts.units(rule)
        A11yAsserts.assertVisualOrder(label, units)
        A11yAsserts.assertTargets(label, units, rule.density)
    }

    @Test
    fun homeWithARatoReadsInVisualOrderIntentionSummaryThenTheActions() {
        show(notices(DetectionStatus.ACTIVE, rato = true), rato = rato())
        assertOrderAndTargets("home with a Rato")
        val words = A11yAsserts.units(rule).map { A11yAsserts.words(it) }
        val intention = words.indexOf("Read")
        val summary = words.indexOfFirst { it.startsWith("At Desk since") }
        val end = words.indexOf(s(R.string.rato_end))
        assertTrue("$words", intention in 0 until summary && summary < end)
    }

    private fun assertNoRatoOrder(status: DetectionStatus) {
        show(notices(status))
        assertOrderAndTargets("home $status")
        val words = A11yAsserts.units(rule).map { A11yAsserts.words(it) }
        assertTrue("$words", words.indexOf("Read") in 0 until words.indexOf(s(R.string.rato_start)))
    }

    @Test
    fun homeWithoutARatoAndDetectionActiveReadsInVisualOrder() = assertNoRatoOrder(DetectionStatus.ACTIVE)

    @Test
    fun homeWithoutARatoAndDetectionStoppedReadsInVisualOrder() = assertNoRatoOrder(DetectionStatus.DETECTION_STOPPED)

    @Test
    fun theIntentionSheetReadsInVisualOrderWithRowsOf64dpAndNoPrimary() {
        show(notices(DetectionStatus.ACTIVE), intentions = several())
        rule.onNode(hasText(s(R.string.rato_start))).performScrollTo().performClick()
        rule.waitForIdle()
        val inSheet = hasAnyAncestor(androidx.compose.ui.test.hasTestTag(HOME_RATO_SHEET_TAG))
        val units = A11yAsserts.units(rule, inSheet)
        assertEquals(listOf(s(R.string.rato_choose_title), "Walk", "Read"), units.map { A11yAsserts.words(it) })
        A11yAsserts.assertVisualOrder("sheet", units)
        A11yAsserts.assertTargets("sheet", units, rule.density)
        units.filter { it.config.contains(androidx.compose.ui.semantics.SemanticsActions.OnClick) }
            .forEach { assertTrue(A11yAsserts.minHeightDp(it, rule.density) >= 63.5f) }
    }

    @Test
    fun theSheetKeepsItsRowsReachableAtFontScale2() {
        RuntimeEnvironment.setFontScale(2.0f)
        show(notices(DetectionStatus.ACTIVE), intentions = several())
        rule.onNode(hasText(s(R.string.rato_start))).performScrollTo().performClick()
        rule.waitForIdle()
        val inSheet = hasAnyAncestor(androidx.compose.ui.test.hasTestTag(HOME_RATO_SHEET_TAG))
        val units = A11yAsserts.units(rule, inSheet)
        A11yAsserts.assertVisualOrder("sheet 200%", units)
        assertEquals(3, units.size)
    }

    @Test
    @Config(qualifiers = "es-w360dp-h2400dp")
    fun withoutAnIntentionHomeInSpanishOffersNoRatoAndLeadsToWritingOne() {
        show(notices(DetectionStatus.ACTIVE, intentions = 0), intentions = null)
        rule.onAllNodesWithText("Empezar un rato").assertCountEquals(0)
        assertOrderAndTargets("home without an Intention")
        val primaries = rule.onAllNodesWithTag(PRIMARY_ACTION_TAG).fetchSemanticsNodes()
        assertTrue(primaries.size <= 1)
        primaries.forEach { assertTrue(A11yAsserts.words(it).contains("intención", ignoreCase = true)) }
    }

    private fun androidx.compose.ui.test.junit4.ComposeContentTestRule.onAllNodesWithText(text: String) =
        onAllNodes(hasText(text))
}
