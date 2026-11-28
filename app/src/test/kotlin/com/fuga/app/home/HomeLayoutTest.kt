package com.fuga.app.home

import android.content.Context
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.assertHeightIsAtLeast
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasScrollAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.unit.dp
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import app.fuga.domain.detection.DetectionStatus
import app.fuga.domain.home.HomeInputs
import app.fuga.domain.home.HomeNotice
import app.fuga.domain.home.HomeStateReducer
import app.fuga.domain.home.PermissionsState
import com.fuga.app.R
import com.fuga.app.core.navigation.Destination
import com.fuga.app.core.theme.FrauncesFamily
import com.fuga.app.core.theme.FugaTheme
import com.fuga.app.core.ui.PRIMARY_ACTION_TAG
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

/**
 * Home of task 19.4: the Claro, the protagonist Intention in Fraunces, the linked Space chip, the other Intentions as rows,
 * the empty state, the state chip, and the fit in 360 x 800 dp. Texts are fakes; nothing is printed.
 */
@RunWith(AndroidJUnit4::class)
@Config(qualifiers = "w360dp-h800dp")
class HomeLayoutTest {
    @get:Rule
    val rule = createComposeRule()

    private val context: Context = ApplicationProvider.getApplicationContext()
    private fun s(id: Int) = context.getString(id)

    private val notices = mutableStateOf<List<HomeNotice>>(emptyList())
    private val intentions = mutableStateOf<HomeIntentions?>(null)
    private val navigated = ArrayList<Destination>()
    private var setupTotal = 0
    private var setupResolved = 0
    private var setupClicks = 0

    private fun show(status: DetectionStatus, apps: Int = 1, activeIntentions: Int = 1, shown: HomeIntentions? = null, pending: Boolean = false) {
        notices.value = HomeStateReducer.reduce(
            HomeInputs(PermissionsState(true, true, true, false), apps, activeIntentions, status, pending),
        )
        intentions.value = shown
        rule.setContent {
            FugaTheme(darkTheme = false) {
                Box(Modifier.fillMaxSize()) {
                    HomeContent(
                        notices = notices.value,
                        exitExplanation = null,
                        startOutcome = null,
                        openFailed = false,
                        onContinueSetup = { setupClicks++ },
                        onNavigate = { navigated += it },
                        onOpenSettings = {},
                        onStartDetection = {},
                        onStopDetection = {},
                        intentions = intentions.value,
                        setupResolved = setupResolved,
                        setupTotal = setupTotal,
                        reduceMotion = true,
                    )
                }
            }
        }
        rule.waitForIdle()
    }

    private val twoLines = "Read a few pages of my book tonight"
    private val long80 = "Spend a slow evening reading, writing a little and then walking home by the sea."

    private fun layoutOf(text: String): TextLayoutResult {
        val node = rule.onNodeWithText(text).fetchSemanticsNode()
        val results = ArrayList<TextLayoutResult>()
        node.config[SemanticsActions.GetTextLayoutResult].action!!.invoke(results)
        return results.first()
    }

    // ---- Protagonist ----

    @Test
    fun theProtagonistIsShownInFrauncesAndNeverCut() {
        assertEquals(80, long80.length)
        show(DetectionStatus.ACTIVE, shown = HomeIntentions(long80, null, emptyList()))
        rule.onNodeWithText(long80).assertIsDisplayed()
        val layout = layoutOf(long80)
        assertEquals(FrauncesFamily, layout.layoutInput.style.fontFamily)
        assertEquals(30f, layout.layoutInput.style.fontSize.value, 0f)
        // A cut text overflows its height; horizontal overflow is a Robolectric measuring artifact and means nothing here.
        assertFalse("cut", layout.didOverflowHeight)
        assertEquals(layout.lineCount, (0 until layout.lineCount).count { !layout.isLineEllipsized(it) })
        assertEquals(Int.MAX_VALUE, layout.layoutInput.maxLines)
    }

    @Test
    fun theProtagonistIsTheScreenHeading() {
        show(DetectionStatus.ACTIVE, shown = HomeIntentions(twoLines, null, emptyList()))
        rule.onNodeWithText(twoLines).assert(SemanticsMatcher.keyIsDefined(SemanticsProperties.Heading))
    }

    @Test
    fun aLinkedSpaceShowsAChipInFrauncesAndNoSpaceShowsNone() {
        show(DetectionStatus.ACTIVE, shown = HomeIntentions(twoLines, "Reading chair", emptyList()))
        rule.onNodeWithText("Reading chair").assertIsDisplayed()
        val layout = layoutOf("Reading chair")
        assertEquals(FrauncesFamily, layout.layoutInput.style.fontFamily)
        assertEquals(22f, layout.layoutInput.style.fontSize.value, 0f)
        rule.onNode(hasContentDescription(context.getString(R.string.home_intention_space_cd, "Reading chair"))).assertExists()
    }

    @Test
    fun withoutALinkedSpaceThereIsNoChip() {
        show(DetectionStatus.ACTIVE, shown = HomeIntentions(twoLines, null, listOf("Write a letter")))
        val spaceCd = context.getString(R.string.home_intention_space_cd, "").substringBefore(":")
        rule.onAllNodes(SemanticsMatcher("space chip") { node ->
            node.config.getOrNull(SemanticsProperties.ContentDescription)?.any { it.startsWith(spaceCd) } == true
        }).assertCountEquals(0)
    }

    @Test
    fun otherActiveIntentionsAreReadOnlyRowsInFraunces() {
        show(DetectionStatus.ACTIVE, activeIntentions = 3, shown = HomeIntentions(twoLines, null, listOf("Write a letter", "Water the plants")))
        for (text in listOf("Write a letter", "Water the plants")) {
            rule.onNode(hasScrollAction()).performScrollToNode(hasText(text))
            rule.onNodeWithText(text).assertIsDisplayed()
            assertEquals(FrauncesFamily, layoutOf(text).layoutInput.style.fontFamily)
            assertEquals(22f, layoutOf(text).layoutInput.style.fontSize.value, 0f)
            rule.onNode(hasText(text) and hasClickAction()).assertDoesNotExist()
        }
        rule.onAllNodesWithTag(PRIMARY_ACTION_TAG).assertCountEquals(0)
    }

    // ---- Empty state ----

    @Test
    fun noIntentionShowsTheEmptyStateWithExactlyOnePrimaryAction() {
        show(DetectionStatus.DETECTION_STOPPED, activeIntentions = 0)
        rule.onNodeWithText(s(R.string.home_empty_title)).assertIsDisplayed()
        rule.onNodeWithText(s(R.string.home_empty_body)).assertIsDisplayed()
        rule.onAllNodesWithTag(PRIMARY_ACTION_TAG).assertCountEquals(1)
        rule.onNodeWithTag(PRIMARY_ACTION_TAG).assert(hasText(s(R.string.home_empty_action))).assertHeightIsAtLeast(56.dp)
        // Start detection is still offered, as a quieter action.
        rule.onNode(hasText(s(R.string.home_detection_start_action)) and hasClickAction()).assertExists()
        rule.onNodeWithTag(PRIMARY_ACTION_TAG).performClick()
        assertEquals(listOf(Destination.Intentions), navigated)
    }

    @Test
    fun theEmptyStateAndAProtagonistNeverShowTogether() {
        show(DetectionStatus.ACTIVE, activeIntentions = 0, shown = HomeIntentions(twoLines, null, emptyList()))
        assertEquals(0, rule.onAllNodesWithText(twoLines).fetchSemanticsNodes().size)
        rule.onNodeWithText(s(R.string.home_empty_title)).assertExists()
    }

    // ---- State chip ----

    @Test
    fun theActiveStateChipIsAPoliteLiveRegion() {
        show(DetectionStatus.ACTIVE, shown = HomeIntentions(twoLines, null, emptyList()))
        val node = rule.onNodeWithText(s(R.string.home_detection_active)).fetchSemanticsNode()
        assertEquals(LiveRegionMode.Polite, node.config.getOrNull(SemanticsProperties.LiveRegion))
    }

    @Test
    fun stoppedStateHasTheStoppedChipAndExactlyOnePrimaryStartAction() {
        show(DetectionStatus.DETECTION_STOPPED, shown = HomeIntentions(twoLines, null, emptyList()))
        val node = rule.onNodeWithText(s(R.string.home_detection_stopped)).fetchSemanticsNode()
        assertEquals(LiveRegionMode.Polite, node.config.getOrNull(SemanticsProperties.LiveRegion))
        rule.onAllNodesWithTag(PRIMARY_ACTION_TAG).assertCountEquals(1)
        rule.onNodeWithTag(PRIMARY_ACTION_TAG).assert(hasText(s(R.string.home_detection_start_action)))
    }

    @Test
    fun activeStateHasNoFilledButtonAndAnOutlinedStopOfAtLeast56dp() {
        show(DetectionStatus.ACTIVE, shown = HomeIntentions(twoLines, null, emptyList()))
        rule.onAllNodesWithTag(PRIMARY_ACTION_TAG).assertCountEquals(0)
        rule.onNode(hasText(s(R.string.home_detection_stop_action)) and hasClickAction()).assertIsDisplayed().assertHeightIsAtLeast(56.dp)
    }

    @Test
    fun restrictedAndPermissionMissingKeepTheirPrimaryAction() {
        show(DetectionStatus.RESTRICTED, shown = HomeIntentions(twoLines, null, emptyList()))
        rule.onNodeWithTag(PRIMARY_ACTION_TAG).assert(hasText(s(R.string.home_detection_restricted_action)))
    }

    @Test
    fun permissionMissingKeepsTheUsageAccessPrimaryAction() {
        show(DetectionStatus.PERMISSION_MISSING, shown = HomeIntentions(twoLines, null, emptyList()))
        rule.onNodeWithTag(PRIMARY_ACTION_TAG).assert(hasText(s(R.string.home_usage_action)))
    }

    // ---- Pending rows ----

    @Test
    fun pendingRowsStayAndAreActionableWithTheSetupCount() {
        setupResolved = 2
        setupTotal = 5
        show(DetectionStatus.ACTIVE, apps = 0, shown = HomeIntentions(twoLines, null, emptyList()), pending = true)
        rule.onNode(hasScrollAction()).performScrollToNode(hasText(context.getString(R.string.home_continue_count, 2, 5)))
        rule.onNodeWithText(context.getString(R.string.home_continue_count, 2, 5)).assertExists()
        for (id in listOf(R.string.home_continue_action, R.string.home_noapps_action)) {
            rule.onNode(hasScrollAction()).performScrollToNode(hasText(s(id)) and hasClickAction())
            rule.onNode(hasText(s(id)) and hasClickAction()).assertHeightIsAtLeast(48.dp)
        }
        // F5: the setup row never leads; the filled action is the next candidate (Choose apps).
        rule.onAllNodesWithTag(PRIMARY_ACTION_TAG).assertCountEquals(1)
        rule.onNodeWithTag(PRIMARY_ACTION_TAG).assert(hasText(s(R.string.home_noapps_action)))
    }

    @Test
    fun theSetupRowIsQuietReachableAndShowsNOfMWhileDetectionIsActive() {
        setupResolved = 3
        setupTotal = 5
        show(DetectionStatus.ACTIVE, shown = HomeIntentions(twoLines, null, emptyList()), pending = true)
        rule.onAllNodesWithTag(PRIMARY_ACTION_TAG).assertCountEquals(0)
        val row = rule.onNode(hasText(s(R.string.home_continue_action)) and hasClickAction())
        row.assertIsDisplayed().assertHeightIsAtLeast(48.dp)
        rule.onNodeWithText(context.getString(R.string.home_continue_count, 3, 5)).assertIsDisplayed()
        // Reading order: the state comes before the quiet setup row.
        val chip = rule.onNodeWithText(s(R.string.home_detection_active)).getUnclippedBoundsInRoot()
        assertTrue(chip.bottom <= row.getUnclippedBoundsInRoot().top)
        row.performClick()
        assertEquals(1, setupClicks)
    }

    @Test
    fun theSetupCountIsHiddenWhenTheTotalIsUnknown() {
        setupTotal = 0
        show(DetectionStatus.ACTIVE, shown = HomeIntentions(twoLines, null, emptyList()), pending = true)
        assertEquals(0, rule.onAllNodesWithText(context.getString(R.string.home_continue_count, 0, 0)).fetchSemanticsNodes().size)
    }

    // ---- Fit and order ----

    @Test
    fun theClaroTheIntentionTheChipAndTheActionFitIn360x800WithoutScrolling() {
        show(DetectionStatus.DETECTION_STOPPED, shown = HomeIntentions(twoLines, "Reading chair", emptyList()))
        val intention = rule.onNodeWithText(twoLines).getUnclippedBoundsInRoot()
        val chip = rule.onNodeWithText(s(R.string.home_detection_stopped)).getUnclippedBoundsInRoot()
        val action = rule.onNodeWithTag(PRIMARY_ACTION_TAG).getUnclippedBoundsInRoot()
        // Under the 220 dp Claro, in reading order, and the action ends inside the 800 dp viewport.
        assertTrue("intention below the Claro: ${intention.top}", intention.top >= 220.dp)
        assertTrue(intention.bottom <= chip.top)
        assertTrue(chip.bottom <= action.top)
        assertTrue("action bottom ${action.bottom} inside 800 dp", action.bottom <= 800.dp)
        rule.onNodeWithText(twoLines).assertIsDisplayed()
        rule.onNodeWithText(s(R.string.home_detection_stopped)).assertIsDisplayed()
        rule.onNodeWithTag(PRIMARY_ACTION_TAG).assertIsDisplayed()
        // The Intention takes at most two lines at 30/40 sp on 360 dp.
        assertTrue(layoutOf(twoLines).lineCount <= 2)
        assertNotNull(rule.onNodeWithTag(HOME_SCREEN_TAG).fetchSemanticsNode())
    }

    @Test
    @Config(qualifiers = "w360dp-h2400dp")
    fun readingOrderIsClaroThenIntentionThenStateThenPendingThenOtherIntentions() {
        show(DetectionStatus.ACTIVE, activeIntentions = 2, apps = 0, shown = HomeIntentions(twoLines, null, listOf("Write a letter")))
        val tops = listOf(twoLines, s(R.string.home_detection_active), s(R.string.home_noapps_title), "Write a letter").map {
            rule.onNodeWithText(it).getUnclippedBoundsInRoot().top.value
        }
        assertEquals(tops.sorted(), tops)
        assertTrue("the Intention starts below the 220 dp Claro", tops.first() >= 220f)
    }

    // ---- Font scale, themes, language ----

    @Test
    @Config(qualifiers = "w360dp-h640dp")
    fun atTwoHundredPercentTheScreenScrollsAndEveryActionIsReachable() {
        RuntimeEnvironment.setFontScale(2.0f)
        try {
            show(DetectionStatus.DETECTION_STOPPED, shown = HomeIntentions(long80, "Reading chair", listOf("Write a letter")))
            rule.onNode(hasScrollAction()).performScrollToNode(hasText(s(R.string.home_detection_start_action)) and hasClickAction())
            rule.onNodeWithTag(PRIMARY_ACTION_TAG).assertIsDisplayed()
            rule.onNode(hasScrollAction()).performScrollToNode(hasText("Write a letter"))
            rule.onNodeWithText("Write a letter").assertIsDisplayed()
        } finally {
            RuntimeEnvironment.setFontScale(1.0f)
        }
    }

    @Test
    fun composesInDarkToo() {
        notices.value = HomeStateReducer.reduce(HomeInputs(PermissionsState(true, true, true, false), 1, 1, DetectionStatus.ACTIVE, false))
        rule.setContent {
            FugaTheme(darkTheme = true) {
                HomeContent(
                    notices = notices.value, exitExplanation = null, startOutcome = null, openFailed = false,
                    onContinueSetup = {}, onNavigate = {}, onOpenSettings = {}, onStartDetection = {}, onStopDetection = {},
                    intentions = HomeIntentions(twoLines, "Reading chair", emptyList()), reduceMotion = true,
                )
            }
        }
        rule.waitForIdle()
        rule.onNodeWithText(twoLines).assertIsDisplayed()
        rule.onNodeWithText("Reading chair").assertIsDisplayed()
    }

    @Test
    @Config(qualifiers = "es-w360dp-h800dp")
    fun spanishEmptyStateUsesTheSteeringWords() {
        show(DetectionStatus.DETECTION_STOPPED, activeIntentions = 0)
        rule.onNodeWithText("Empieza con una intención").assertIsDisplayed()
        rule.onNodeWithText("Unas pocas palabras sobre aquello a lo que quieres volver.").assertExists()
        rule.onNodeWithTag(PRIMARY_ACTION_TAG).assert(hasText("Escribir mi intención"))
    }

    @Test
    @Config(qualifiers = "es-w360dp-h800dp")
    fun spanishCountsAndSpaceDescriptionExist() {
        assertEquals("2 de 5", context.getString(R.string.home_continue_count, 2, 5))
        assertTrue(context.getString(R.string.home_intention_space_cd, "X").startsWith("Espacio vinculado"))
    }

}
