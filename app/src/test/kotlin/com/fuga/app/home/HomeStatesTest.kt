package com.fuga.app.home

import android.content.Context
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertHeightIsAtLeast
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasScrollAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.unit.dp
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import app.fuga.domain.detection.DetectionStatus
import app.fuga.domain.home.HomeInputs
import app.fuga.domain.home.HomeNotice
import app.fuga.domain.home.HomeStateReducer
import app.fuga.domain.home.PermissionsState
import app.fuga.domain.model.Language
import app.fuga.domain.templates.ForbiddenSet
import app.fuga.domain.templates.ForbiddenTerms
import com.fuga.app.R
import com.fuga.app.core.theme.FugaTheme
import com.fuga.app.core.ui.PRIMARY_ACTION_TAG
import com.fuga.app.platform.detection.ExitExplanation
import com.fuga.app.settings.DemoBanner
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

/**
 * Home states of visual pass 1 on Robolectric: each state has its icon-and-text card, exactly ONE filled (primary) action
 * with the expected label, quieter secondary actions, the Demo marker on top, light and dark themes, 200 % font.
 */
@RunWith(AndroidJUnit4::class)
@Config(qualifiers = "w360dp-h2400dp")
class HomeStatesTest {
    @get:Rule
    val rule = createComposeRule()

    private val context: Context = ApplicationProvider.getApplicationContext()
    private fun s(id: Int) = context.getString(id)

    private val notices = mutableStateOf<List<HomeNotice>>(emptyList())
    private val dark = mutableStateOf(false)
    private val exit = mutableStateOf<ExitExplanation?>(null)

    private fun show(first: List<HomeNotice>, demo: Boolean = false, darkTheme: Boolean = false) {
        notices.value = first
        dark.value = darkTheme
        rule.setContent {
            FugaTheme(darkTheme = dark.value) {
                Column(Modifier.fillMaxSize()) {
                    if (demo) DemoBanner()
                    Box(Modifier.weight(1f)) { HomeUnderTest() }
                }
            }
        }
        rule.waitForIdle()
    }

    @androidx.compose.runtime.Composable
    private fun HomeUnderTest() = HomeContent(
        notices = notices.value,
        exitExplanation = exit.value,
        startOutcome = null,
        openFailed = false,
        onContinueSetup = { setupClicks++ },
        onNavigate = {},
        onOpenSettings = {},
        onStartDetection = {},
        onStopDetection = {},
        setupResolved = 2,
        setupTotal = 5,
    )

    private var setupClicks = 0

    private fun detection(status: DetectionStatus) = listOf<HomeNotice>(HomeNotice.Detection(status))

    private fun inputs(
        status: DetectionStatus,
        apps: Int = 1,
        intentions: Int = 1,
        notifications: Boolean = true,
        battery: Boolean = true,
        onboardingPending: Boolean = false,
    ) = HomeStateReducer.reduce(
        HomeInputs(PermissionsState(true, notifications, battery, false), apps, intentions, status, onboardingPending),
    )

    private fun assertOnePrimary(label: Int) {
        rule.onAllNodesWithTag(PRIMARY_ACTION_TAG).assertCountEquals(1)
        rule.onNodeWithTag(PRIMARY_ACTION_TAG).assert(hasText(s(label))).assertHeightIsAtLeast(48.dp).assert(hasClickAction())
    }

    /** The state has no filled button at all: no empty filled slot either. */
    private fun assertNoPrimary() {
        rule.onAllNodesWithTag(PRIMARY_ACTION_TAG).assertCountEquals(0)
    }

    /** Stop detection is present as the outlined exception: clickable, at least 56 dp high, never the tagged primary action. */
    private fun assertStopIsSecondary() {
        rule.onNode(hasText(s(R.string.home_detection_stop_action)) and hasClickAction())
            .assertIsDisplayed()
            .assertHeightIsAtLeast(56.dp)
        rule.onAllNodesWithTag(PRIMARY_ACTION_TAG).assertCountEquals(0)
    }

    // ---- one test per state ----

    @Test
    fun readyAndActiveHasNoFilledButtonAndAStopSecondaryAction() {
        show(inputs(DetectionStatus.ACTIVE))
        rule.onNodeWithText(s(R.string.home_detection_active)).assertIsDisplayed()
        rule.onNodeWithText(s(R.string.home_detection_active_body)).assertIsDisplayed()
        assertNoPrimary()
        assertStopIsSecondary()
    }

    @Test
    fun theDetectionChipHasNoDotInAnyState() {
        show(inputs(DetectionStatus.ACTIVE))
        for (status in listOf(DetectionStatus.ACTIVE, DetectionStatus.DETECTION_STOPPED, DetectionStatus.RESTRICTED, DetectionStatus.PERMISSION_MISSING)) {
            notices.value = inputs(status)
            rule.waitForIdle()
            rule.onAllNodesWithTag(com.fuga.app.core.ui.STATE_DOT_TAG, useUnmergedTree = true).assertCountEquals(0)
        }
    }

    @Test
    fun stoppedOffersStartAsThePrimaryAction() {
        show(inputs(DetectionStatus.DETECTION_STOPPED))
        rule.onNodeWithText(s(R.string.home_detection_stopped)).assertIsDisplayed()
        assertOnePrimary(R.string.home_detection_start_action)
    }

    @Test
    fun restrictedOffersTheAppSettingsAsThePrimaryAction() {
        show(inputs(DetectionStatus.RESTRICTED))
        rule.onNodeWithText(s(R.string.home_detection_restricted)).assertIsDisplayed()
        assertOnePrimary(R.string.home_detection_restricted_action)
    }

    @Test
    fun permissionMissingOffersUsageAccessAsThePrimaryAction() {
        show(inputs(DetectionStatus.PERMISSION_MISSING))
        rule.onNodeWithText(s(R.string.home_detection_inactive)).assertIsDisplayed()
        assertOnePrimary(R.string.home_usage_action)
    }

    @Test
    fun continueSetupNeverLeadsAndTheRestOfTheHighestRankedStillDoes() {
        show(inputs(DetectionStatus.DETECTION_STOPPED, apps = 0, intentions = 0, notifications = false, battery = false, onboardingPending = true))
        // F5: the setup row is quiet; the filled action is the next candidate by rank (Choose apps).
        assertOnePrimary(R.string.home_noapps_action)
        // The other actions are still there, as non-primary buttons.
        for (id in listOf(R.string.home_continue_action, R.string.home_detection_start_action, R.string.home_notif_action, R.string.home_empty_action)) {
            rule.onNode(hasText(s(id)) and hasClickAction()).assertExists()
        }
    }

    @Test
    fun activeDetectionWithPendingSetupHasNoFilledButtonAndAReachableSetupRow() {
        show(inputs(DetectionStatus.ACTIVE, onboardingPending = true, battery = true))
        assertNoPrimary()
        assertStopIsSecondary()
        val row = rule.onNode(hasText(s(R.string.home_continue_action)) and hasClickAction())
        row.assertIsDisplayed().assertHeightIsAtLeast(48.dp)
        rule.onNodeWithText(context.getString(R.string.home_continue_count, 2, 5)).assertExists()
        row.performClick()
        assertEquals(1, setupClicks)
    }

    @Test
    fun stoppedWithPendingSetupHasExactlyOnePrimaryStartDetection() {
        show(inputs(DetectionStatus.DETECTION_STOPPED, onboardingPending = true))
        assertOnePrimary(R.string.home_detection_start_action)
        rule.onNode(hasText(s(R.string.home_continue_action)) and hasClickAction()).assertIsDisplayed()
    }

    @Test
    fun restrictedWithPendingSetupKeepsTheRecoveryAsThePrimaryAction() {
        show(inputs(DetectionStatus.RESTRICTED, onboardingPending = true))
        assertOnePrimary(R.string.home_detection_restricted_action)
    }

    @Test
    fun theSetupRowIsNeverAHeadingBlockOrTheFilledAction() {
        show(inputs(DetectionStatus.ACTIVE, onboardingPending = true))
        assertEquals(0, rule.onAllNodesWithText(s(R.string.home_continue_body)).fetchSemanticsNodes().size)
        rule.onNode(hasText(s(R.string.home_continue_action)) and hasClickAction())
            .assert(SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.Button))
    }

    @Test
    fun noIntentionLeadsWithCreateAnIntentionWhenDetectionIsRunning() {
        show(inputs(DetectionStatus.ACTIVE, intentions = 0))
        assertOnePrimary(R.string.home_empty_action)
    }

    @Test
    fun noAppsLeadsWithChooseApps() {
        show(inputs(DetectionStatus.ACTIVE, apps = 0))
        assertOnePrimary(R.string.home_noapps_action)
    }

    @Test
    fun notificationsOffLeadsWithTheNotificationsAction() {
        show(inputs(DetectionStatus.ACTIVE, notifications = false))
        rule.onNodeWithText(s(R.string.home_notif_title)).assertIsDisplayed()
        assertOnePrimary(R.string.home_notif_action)
    }

    @Test
    fun activeDetectionWithOnlyTheOptionalBatteryHintHasNoFilledButton() {
        show(inputs(DetectionStatus.ACTIVE, battery = false))
        assertNoPrimary()
        assertStopIsSecondary()
        rule.onNode(hasText(s(R.string.home_battery_action)) and hasClickAction()).assertHeightIsAtLeast(48.dp)
        // F6: detection is fine, so the notice is one short line and the action: no title, no long explanation.
        rule.onNodeWithText(s(R.string.home_battery_short)).assertIsDisplayed()
        assertEquals(0, rule.onAllNodesWithText(s(R.string.home_battery_title)).fetchSemanticsNodes().size)
        assertEquals(0, rule.onAllNodesWithText(s(R.string.home_battery_body)).fetchSemanticsNodes().size)
    }

    @Test
    fun batteryIsEmphasizedOnlyWhenAndroidRestrictedOrStoppedDetection() {
        show(inputs(DetectionStatus.RESTRICTED, battery = false))
        for ((status, reason, emphasized) in listOf(
            Triple(DetectionStatus.RESTRICTED, null, true),
            Triple(DetectionStatus.DETECTION_STOPPED, ExitExplanation.SYSTEM_STOPPED, true),
            Triple(DetectionStatus.DETECTION_STOPPED, ExitExplanation.CLOSED_FROM_SETTINGS, false),
            Triple(DetectionStatus.DETECTION_STOPPED, null, false),
            Triple(DetectionStatus.ACTIVE, ExitExplanation.SYSTEM_STOPPED, false),
        )) {
            exit.value = reason
            notices.value = inputs(status, battery = false)
            rule.waitForIdle()
            val label = "$status $reason"
            assertEquals(label, if (emphasized) 1 else 0, rule.onAllNodesWithText(s(R.string.home_battery_body)).fetchSemanticsNodes().size)
            assertEquals(label, if (emphasized) 1 else 0, rule.onAllNodesWithText(s(R.string.home_battery_title)).fetchSemanticsNodes().size)
            assertEquals(label, if (emphasized) 0 else 1, rule.onAllNodesWithText(s(R.string.home_battery_short)).fetchSemanticsNodes().size)
            // The action is always there, and never filled.
            rule.onNode(hasText(s(R.string.home_battery_action)) and hasClickAction()).assertHeightIsAtLeast(48.dp)
        }
    }

    @Test
    fun batteryEmphasisIsPureAndNeverAppliesWhenTheExemptionIsGranted() {
        for (status in DetectionStatus.entries) {
            for (reason in listOf<ExitExplanation?>(null) + ExitExplanation.entries) {
                assertEquals(false, batteryNoticeEmphasized(status, reason, exemptionGranted = true))
                val expected = status == DetectionStatus.RESTRICTED ||
                    (status == DetectionStatus.DETECTION_STOPPED && reason == ExitExplanation.SYSTEM_STOPPED)
                assertEquals("$status $reason", expected, batteryNoticeEmphasized(status, reason, exemptionGranted = false))
            }
        }
        assertEquals(false, batteryNoticeEmphasized(null, ExitExplanation.SYSTEM_STOPPED, exemptionGranted = false))
    }

    // ---- Demo marker, headings, targets ----

    @Test
    fun theDemoMarkerIsAboveTheHomeContent() {
        show(inputs(DetectionStatus.ACTIVE), demo = true)
        val banner = rule.onNodeWithText(s(R.string.demo_banner)).getUnclippedBoundsInRoot()
        val title = rule.onNodeWithTag(HOME_SCREEN_TAG).getUnclippedBoundsInRoot()
        assertTrue("banner ${banner.bottom} must end before the heading ${title.top}", banner.bottom <= title.top)
        assertNoPrimary()
        assertStopIsSecondary()
    }

    @Test
    fun everyActionIsAtLeast48dpHighAndEveryCardTitleIsAHeading() {
        show(inputs(DetectionStatus.DETECTION_STOPPED, apps = 0, intentions = 0, notifications = false, battery = false, onboardingPending = true))
        val actions = rule.onAllNodes(hasClickAction())
        val count = actions.fetchSemanticsNodes().size
        assertTrue(count >= 5)
        for (i in 0 until count) actions[i].assertHeightIsAtLeast(48.dp)
        for (id in listOf(R.string.home_empty_title, R.string.home_noapps_title, R.string.home_notif_title)) {
            rule.onNode(hasScrollAction()).performScrollToNode(hasText(s(id)))
            rule.onNodeWithText(s(id)).assert(heading())
        }
    }

    @Test
    fun readingOrderIsIntentionThenStateThenAppsThenNotificationsThenHint() {
        show(inputs(DetectionStatus.ACTIVE, apps = 0, intentions = 0, notifications = false, battery = false))
        val tops = listOf(
            R.string.home_empty_title, R.string.home_detection_active, R.string.home_noapps_title,
            R.string.home_notif_title, R.string.home_battery_short,
        ).map { rule.onNodeWithText(s(it)).getUnclippedBoundsInRoot().top.value }
        assertEquals(tops.sorted(), tops)
    }

    // ---- themes, font, wording ----

    @Test
    fun everyStateComposesInLightAndDark() {
        show(inputs(DetectionStatus.ACTIVE))
        for (darkTheme in listOf(false, true)) {
            dark.value = darkTheme
            for (status in DetectionStatus.entries) {
                notices.value = inputs(status, apps = 0, intentions = 0, notifications = false, battery = false, onboardingPending = true)
                rule.waitForIdle()
                rule.onNodeWithTag(HOME_SCREEN_TAG).assertExists()
                rule.onAllNodesWithTag(PRIMARY_ACTION_TAG).assertCountEquals(1)
                // Only running detection has no filled action; every other state keeps exactly one.
                notices.value = inputs(status)
                rule.waitForIdle()
                rule.onAllNodesWithTag(PRIMARY_ACTION_TAG).assertCountEquals(if (status == DetectionStatus.ACTIVE) 0 else 1)
            }
        }
    }

    @Test
    fun noShownTextUsesAForbiddenOrJudgingTerm() {
        show(inputs(DetectionStatus.DETECTION_STOPPED, apps = 0, intentions = 0, notifications = false, battery = false, onboardingPending = true))
        val texts = rule.onAllNodes(SemanticsMatcher.keyIsDefined(SemanticsProperties.Text)).fetchSemanticsNodes()
            .flatMap { node -> node.config.getOrNull(SemanticsProperties.Text).orEmpty().map { it.text } }
        assertTrue(texts.isNotEmpty())
        for (text in texts) {
            for (set in ForbiddenSet.entries) assertTrue("$text", ForbiddenTerms.find(Language.EN, set, text).isEmpty())
        }
    }

    @Test
    @Config(qualifiers = "es-w360dp-h2400dp")
    fun spanishHomeKeepsExactlyOnePrimaryAction() {
        show(inputs(DetectionStatus.DETECTION_STOPPED, apps = 0, intentions = 0))
        rule.onNodeWithText("Empieza con una intención").assertExists()
        rule.onAllNodesWithTag(PRIMARY_ACTION_TAG).assertCountEquals(1)
    }

    @Test
    @Config(qualifiers = "w360dp-h640dp")
    fun atTwoHundredPercentFontThePrimaryActionIsStillDisplayed() {
        RuntimeEnvironment.setFontScale(2.0f)
        try {
            show(inputs(DetectionStatus.DETECTION_STOPPED, intentions = 0))
            rule.onNode(hasScrollAction()).performScrollToNode(hasText(s(R.string.home_empty_action)))
            rule.onNodeWithTag(PRIMARY_ACTION_TAG).assertIsDisplayed()
        } finally {
            RuntimeEnvironment.setFontScale(1.0f)
        }
    }

    private fun heading() = SemanticsMatcher.keyIsDefined(SemanticsProperties.Heading)
}
