package com.fuga.app.home

import android.content.Context
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.test.assertHeightIsAtLeast
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasScrollAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onFirst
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
import com.fuga.app.R
import com.fuga.app.core.navigation.Destination
import com.fuga.app.core.theme.FugaTheme
import com.fuga.app.monitor.StartOutcome
import com.fuga.app.platform.detection.ExitExplanation
import com.fuga.app.platform.permissions.SettingsTarget
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

/** The Home detection card in each of its four states (4.35, 7.4, 7.11, 7.12) and its actions, on Robolectric. */
@RunWith(AndroidJUnit4::class)
class HomeContentTest {
    @get:Rule
    val rule = createComposeRule()

    private val context: Context = ApplicationProvider.getApplicationContext()
    private fun s(id: Int) = context.getString(id)

    private class Calls {
        var start = 0
        var stop = 0
        val settings = ArrayList<SettingsTarget>()
        val navigated = ArrayList<Destination>()
    }

    private data class Args(
        val notices: List<HomeNotice>,
        val exit: ExitExplanation? = null,
        val outcome: StartOutcome? = null,
    )

    private val args = mutableStateOf(Args(emptyList()))
    private val calls = Calls()

    /** Composes once (a Compose rule allows one `setContent`); later [update] calls change the state. */
    private fun show(first: Args) {
        args.value = first
        rule.setContent {
            val a = args.value
            FugaTheme(darkTheme = false) {
                HomeContent(
                    notices = a.notices,
                    exitExplanation = a.exit,
                    startOutcome = a.outcome,
                    openFailed = false,
                    onContinueSetup = {},
                    onNavigate = { calls.navigated += it },
                    onOpenSettings = { calls.settings += it },
                    onStartDetection = { calls.start++ },
                    onStopDetection = { calls.stop++ },
                )
            }
        }
        rule.waitForIdle()
    }

    private fun update(next: Args) {
        args.value = next
        rule.waitForIdle()
    }

    private fun count(text: String, substring: Boolean = false) = rule.onAllNodesWithText(text, substring = substring).fetchSemanticsNodes().size

    private fun detection(status: DetectionStatus) = listOf<HomeNotice>(HomeNotice.Detection(status))

    @Test
    fun activeShowsTheStateAndAStopAction() {
        show(Args(detection(DetectionStatus.ACTIVE)))
        rule.onNodeWithText(s(R.string.home_detection_active)).assertIsDisplayed()
        rule.onNodeWithText(s(R.string.home_detection_active_body)).assertIsDisplayed()
        assertEquals(0, count(s(R.string.home_detection_start_action)))
        rule.onNodeWithText(s(R.string.home_detection_stop_action)).performClick()
        assertEquals(1, calls.stop)
    }

    @Test
    fun stoppedShowsTheStateAndAStartAction() {
        show(Args(detection(DetectionStatus.DETECTION_STOPPED)))
        rule.onNodeWithText(s(R.string.home_detection_stopped)).assertIsDisplayed()
        assertEquals(0, count(s(R.string.home_detection_stop_action)))
        rule.onNodeWithText(s(R.string.home_detection_start_action)).performClick()
        assertEquals(1, calls.start)
        assertEquals(0, calls.stop)
    }

    @Test
    fun stoppedExplainsTheExitInNeutralWordsWhenItIsKnown() {
        val stopped = detection(DetectionStatus.DETECTION_STOPPED)
        show(Args(stopped))
        for (id in listOf(R.string.home_exit_system, R.string.home_exit_settings, R.string.home_exit_unexpected)) {
            assertEquals(0, count(s(id), substring = true)) // an unknown exit claims nothing
        }
        for ((reason, text) in listOf(
            ExitExplanation.SYSTEM_STOPPED to R.string.home_exit_system,
            ExitExplanation.CLOSED_FROM_SETTINGS to R.string.home_exit_settings,
            ExitExplanation.CLOSED_UNEXPECTEDLY to R.string.home_exit_unexpected,
        )) {
            update(Args(stopped, exit = reason))
            assertEquals("$reason", 1, count(s(text), substring = true))
        }
    }

    @Test
    fun stoppedExplainsWhatIsMissingOrThatTheStartWasRefused() {
        val stopped = detection(DetectionStatus.DETECTION_STOPPED)
        show(Args(stopped))
        for ((outcome, text) in listOf(
            StartOutcome.NO_APPS to R.string.home_detection_start_needs_apps,
            StartOutcome.PERMISSION_MISSING to R.string.home_detection_start_needs_usage,
            StartOutcome.REFUSED to R.string.home_detection_start_refused,
        )) {
            update(Args(stopped, outcome = outcome))
            assertEquals("$outcome", 1, count(s(text), substring = true))
            // The title and the start offer stay: a refusal never replaces "Detection stopped".
            rule.onNodeWithText(s(R.string.home_detection_stopped)).assertIsDisplayed()
            rule.onNodeWithText(s(R.string.home_detection_start_action)).assertIsDisplayed()
        }
    }

    @Test
    fun restrictedExplainsAndOpensTheAppDetailsSettings() {
        show(Args(detection(DetectionStatus.RESTRICTED)))
        rule.onNodeWithText(s(R.string.home_detection_restricted)).assertIsDisplayed()
        rule.onNodeWithText(s(R.string.home_detection_restricted_body)).assertIsDisplayed()
        assertEquals(0, count(s(R.string.home_detection_start_action)))
        rule.onNodeWithText(s(R.string.home_detection_restricted_action)).performClick()
        assertEquals(listOf(SettingsTarget.APP_DETAILS), calls.settings)
    }

    @Test
    fun permissionMissingKeepsTheUsageAccessCardAndAction() {
        show(Args(detection(DetectionStatus.PERMISSION_MISSING)))
        rule.onNodeWithText(s(R.string.home_detection_inactive)).assertIsDisplayed()
        rule.onNodeWithText(s(R.string.home_usage_action)).performClick()
        assertEquals(listOf(SettingsTarget.USAGE_ACCESS), calls.settings)
    }

    @Test
    fun exactlyOneDetectionCardIsShownForEveryStateAndOtherCardsStay() {
        val titles = mapOf(
            DetectionStatus.ACTIVE to R.string.home_detection_active,
            DetectionStatus.DETECTION_STOPPED to R.string.home_detection_stopped,
            DetectionStatus.RESTRICTED to R.string.home_detection_restricted,
            DetectionStatus.PERMISSION_MISSING to R.string.home_detection_inactive,
        )
        fun noticesFor(status: DetectionStatus) = HomeStateReducer.reduce(
            HomeInputs(
                PermissionsState(true, false, false, false),
                observedAppCount = 0,
                activeIntentionCount = 0,
                detection = status,
                onboardingPending = true,
            ),
        )
        show(Args(noticesFor(DetectionStatus.ACTIVE)))
        for (status in titles.keys) {
            update(Args(noticesFor(status)))
            for ((other, id) in titles) {
                assertEquals("$status vs $other", if (other == status) 1 else 0, count(s(id)))
            }
            // The existing cards stay next to the detection card.
            for (id in listOf(R.string.home_continue_title, R.string.home_noapps_title, R.string.home_notif_title, R.string.home_battery_title, R.string.home_nointention_title)) {
                rule.onNode(hasScrollAction()).performScrollToNode(hasText(s(id)))
                // Some titles equal their action text ("Continue setup"), so take the first match.
                rule.onAllNodesWithText(s(id)).onFirst().assertIsDisplayed()
            }
        }
    }

    @Test
    @Config(qualifiers = "w320dp-h300dp-land")
    fun theActionKeepsA48dpTargetInAShortWindow() {
        show(Args(detection(DetectionStatus.DETECTION_STOPPED)))
        rule.onNode(hasScrollAction()).performScrollToNode(hasText(s(R.string.home_detection_start_action)))
        rule.onNodeWithText(s(R.string.home_detection_start_action)).assertHeightIsAtLeast(48.dp)
    }

    @Test
    @Config(qualifiers = "w360dp-h640dp")
    fun aLargeFontScaleStillShowsTheStateAndTheAction() {
        RuntimeEnvironment.setFontScale(2.0f)
        try {
            show(Args(detection(DetectionStatus.DETECTION_STOPPED)))
            rule.onNode(hasScrollAction()).performScrollToNode(hasText(s(R.string.home_detection_start_action)))
            rule.onNodeWithText(s(R.string.home_detection_start_action)).assertIsDisplayed()
        } finally {
            RuntimeEnvironment.setFontScale(1.0f)
        }
    }
}
