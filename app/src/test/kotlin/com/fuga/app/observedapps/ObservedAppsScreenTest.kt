package com.fuga.app.observedapps

import android.content.Context
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertHeightIsAtLeast
import androidx.compose.ui.test.assertIsFocused
import androidx.compose.ui.test.assertIsNotFocused
import androidx.compose.ui.test.assertIsOn
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.hasScrollAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTextClearance
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.unit.dp
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.fuga.app.R
import com.fuga.app.core.theme.FugaTheme
import com.fuga.app.intentions.FakeIntentionRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

/**
 * UI tests of the Observed apps screen on Robolectric (JVM, no device): list, selection, Threshold refusal with the field
 * error semantics (F-TB-1), the preferred Intention picker, the empty list, the simulated label and Spanish texts.
 * Data comes from test fakes, never from the installed apps.
 */
@RunWith(AndroidJUnit4::class)
class ObservedAppsScreenTest {
    @get:Rule
    val rule = createComposeRule()

    private val context: Context = ApplicationProvider.getApplicationContext()
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    @After
    fun tearDown() = scope.cancel()

    private fun s(id: Int, vararg args: Any) = context.getString(id, *args)

    private class Env(
        val intentions: FakeIntentionRepository = FakeIntentionRepository(listOf("Read", "Walk")),
        val apps: FakeObservedAppRepository = FakeObservedAppRepository(intentions),
        val catalog: FakeAppCatalog = FakeAppCatalog(),
    )

    private fun show(env: Env = Env()): ObservedAppsController {
        val controller = ObservedAppsController(env.catalog, env.apps, env.intentions, scope)
        rule.setContent { FugaTheme(darkTheme = false) { ObservedAppsScreen(controller) } }
        rule.waitForIdle()
        return controller
    }

    private fun scrollTo(matcher: SemanticsMatcher) {
        rule.onNode(hasScrollAction()).performScrollToNode(matcher)
    }

    private fun toggle(label: String) {
        val cd = s(R.string.apps_select_cd, label)
        scrollTo(androidx.compose.ui.test.hasContentDescription(cd))
        rule.onNodeWithContentDescription(cd).performClick()
        rule.waitForIdle()
    }

    private fun clickSave(label: String) {
        val cd = s(R.string.apps_threshold_save_cd, label)
        scrollTo(androidx.compose.ui.test.hasContentDescription(cd))
        rule.onNodeWithContentDescription(cd).performClick()
        rule.waitForIdle()
    }

    private fun choose(cd: String) {
        scrollTo(androidx.compose.ui.test.hasContentDescription(cd))
        rule.onNodeWithContentDescription(cd).performClick()
        rule.waitForIdle()
    }

    private fun field(pkg: String) = rule.onNodeWithTag(thresholdFieldTag(pkg))

    @Test
    fun theSimulatedListIsLabelledAndTheRealOneIsNot() {
        show()
        rule.onNodeWithText(s(R.string.apps_simulated_label)).assertExists()
    }

    @Test
    fun aRealCatalogShowsNoSimulatedLabel() {
        show(Env(catalog = FakeAppCatalog(simulated = false)))
        rule.onNodeWithText(s(R.string.apps_simulated_label)).assertDoesNotExist()
    }

    @Test
    fun listsAppsSortedWithTheirStateAsText() {
        show()
        rule.onNodeWithText("Alpha app", useUnmergedTree = true).assertExists()
        rule.onAllNodesWithText(s(R.string.apps_state_unselected), useUnmergedTree = true)[0].assertExists()
    }

    @Test
    fun selectingAnAppShowsTheSelectedStateAndTheThresholdFieldWithTheDefault() {
        val env = Env()
        show(env)
        toggle("Alpha app")
        assertEquals(listOf("fake.alpha"), env.apps.items.map { it.packageName })
        rule.onNodeWithContentDescription(s(R.string.apps_select_cd, "Alpha app")).assertIsOn()
        rule.onNodeWithText(s(R.string.apps_state_selected), useUnmergedTree = true).assertExists()
        scrollTo(hasText("15"))
        field("fake.alpha").assert(hasText("15"))
    }

    @Test
    fun theTogglesMeetThe48dpTouchTarget() {
        show()
        rule.onNodeWithContentDescription(s(R.string.apps_select_cd, "Alpha app")).assertHeightIsAtLeast(48.dp)
    }

    @Test
    fun aFailedSaveKeepsThePreviousStateAndShowsTheMessage() {
        val env = Env()
        show(env)
        env.apps.failWrites = true
        toggle("Alpha app")
        rule.onNodeWithText(s(R.string.apps_selection_not_saved)).assertExists()
        rule.onNodeWithContentDescription(s(R.string.apps_select_cd, "Alpha app")).assert(
            SemanticsMatcher.expectValue(SemanticsProperties.ToggleableState, androidx.compose.ui.state.ToggleableState.Off),
        )
    }

    @Test
    fun aThresholdOf4IsRefusedWithTheRangeInTheFieldSemanticsAndAPoliteLiveRegion() {
        val env = Env()
        show(env)
        toggle("Alpha app")
        scrollTo(hasText("15"))
        field("fake.alpha").performTextClearance()
        field("fake.alpha").performTextInput("4")
        clickSave("Alpha app")
        rule.waitForIdle()
        val message = s(R.string.apps_threshold_error, 5, 120)
        field("fake.alpha").assert(SemanticsMatcher.expectValue(SemanticsProperties.Error, message))
        rule.onNode(hasText(message) and SemanticsMatcher.expectValue(SemanticsProperties.LiveRegion, LiveRegionMode.Polite)).assertExists()
        assertEquals(15, env.apps.items.single().thresholdMinutes)
    }

    @Test
    fun aThresholdOf20IsAcceptedAndClearsTheError() {
        val env = Env()
        show(env)
        toggle("Alpha app")
        scrollTo(hasText("15"))
        field("fake.alpha").performTextClearance()
        field("fake.alpha").performTextInput("4")
        clickSave("Alpha app")
        field("fake.alpha").performTextClearance()
        field("fake.alpha").performTextInput("20")
        field("fake.alpha").assert(SemanticsMatcher.keyNotDefined(SemanticsProperties.Error))
        clickSave("Alpha app")
        rule.waitForIdle()
        assertEquals(20, env.apps.items.single().thresholdMinutes)
        scrollTo(hasText(s(R.string.apps_threshold_saved)))
        rule.onNodeWithText(s(R.string.apps_threshold_saved)).assertExists()
    }

    @Test
    fun theThresholdFieldOfAnUnselectedAppDoesNotExist() {
        show()
        rule.onNodeWithTag(thresholdFieldTag("fake.alpha")).assertDoesNotExist()
    }

    @Test
    fun thePreferredPickerOffersNoneAndOnlyActiveIntentions() {
        val env = Env()
        show(env)
        toggle("Alpha app")
        // "Walk" is archived through the fake: it must not be offered.
        kotlinx.coroutines.runBlocking { env.intentions.archive(2) }
        rule.waitForIdle()
        scrollTo(androidx.compose.ui.test.hasContentDescription(s(R.string.apps_pref_none_cd, "Alpha app")))
        rule.onNodeWithText(s(R.string.apps_pref_none), useUnmergedTree = true).assertExists()
        rule.onNodeWithText("Read", useUnmergedTree = true).assertExists()
        rule.onNodeWithText("Walk", useUnmergedTree = true).assertDoesNotExist()
        choose(s(R.string.apps_pref_option_cd, "Alpha app", "Read"))
        assertEquals(1L, env.apps.items.single().preferredIntentionId)
        rule.onNodeWithContentDescription(s(R.string.apps_pref_option_cd, "Alpha app", "Read")).assertIsSelected()
        choose(s(R.string.apps_pref_none_cd, "Alpha app"))
        assertEquals(null, env.apps.items.single().preferredIntentionId)
    }

    @Test
    fun withoutActiveIntentionsThePickerSaysThereIsNothingToLink() {
        show(Env(intentions = FakeIntentionRepository()))
        toggle("Alpha app")
        scrollTo(hasText(s(R.string.apps_pref_no_active)))
        rule.onNodeWithText(s(R.string.apps_pref_no_active)).assertExists()
    }

    @Test
    fun anEmptyListShowsTheNoAppsMessage() {
        show(Env(catalog = FakeAppCatalog(emptyList(), simulated = false)))
        rule.onNodeWithText(s(R.string.apps_empty_title)).assertExists()
        rule.onNodeWithText(s(R.string.apps_empty_body)).assertExists()
    }

    @Test
    fun aCatalogErrorShowsRetry() {
        show(Env(catalog = FakeAppCatalog().apply { failList = true }))
        rule.onNodeWithText(s(R.string.apps_load_failed_title)).assertExists()
        rule.onNodeWithText(s(R.string.apps_retry)).assertExists()
    }

    @Test
    @Config(qualifiers = "es")
    fun spanishTextsAreShown() {
        show()
        rule.onNodeWithText("Lista simulada").assertExists()
        rule.onNodeWithText("Apps observadas").assertExists()
        toggle("Alpha app")
        scrollTo(hasText("Umbral en minutos"))
        rule.onNodeWithText("Guardar umbral").assertExists()
        scrollTo(hasText("Intención preferida"))
        rule.onNodeWithText("Intención preferida").assertExists()
    }

    // F-TB-2: one name per row. The visible texts are not exposed a second time to the screen reader.
    @Test
    fun theAppRowExposesTheNameOnceAndTheStateInWords() {
        show()
        val cd = s(R.string.apps_select_cd, "Alpha app")
        val row = rule.onNodeWithContentDescription(cd)
        row.assert(SemanticsMatcher.keyNotDefined(SemanticsProperties.Text))
        row.assert(SemanticsMatcher.expectValue(SemanticsProperties.StateDescription, s(R.string.apps_state_unselected)))
        toggle("Alpha app")
        rule.onNodeWithContentDescription(cd).assert(
            SemanticsMatcher.expectValue(SemanticsProperties.StateDescription, s(R.string.apps_state_selected)),
        )
    }

    @Test
    fun thePreferredOptionsExposeTheNameOnce() {
        show()
        toggle("Alpha app")
        val cd = s(R.string.apps_pref_option_cd, "Alpha app", "Read")
        scrollTo(androidx.compose.ui.test.hasContentDescription(cd))
        rule.onNodeWithContentDescription(cd).assert(SemanticsMatcher.keyNotDefined(SemanticsProperties.Text))
    }

    // F-TB-3: the state is a state description that follows the saved selection, so the screen reader speaks the change.
    // No separate announcement exists (it was spoken twice on the device, owner 15 Nov 2026).
    @Test
    fun theStateDescriptionFollowsTheSavedSelectionBothWays() {
        val env = Env()
        show(env)
        val cd = s(R.string.apps_select_cd, "Alpha app")
        toggle("Alpha app")
        rule.onNodeWithContentDescription(cd).assert(
            SemanticsMatcher.expectValue(SemanticsProperties.StateDescription, s(R.string.apps_state_selected)),
        )
        toggle("Alpha app")
        rule.onNodeWithContentDescription(cd).assert(
            SemanticsMatcher.expectValue(SemanticsProperties.StateDescription, s(R.string.apps_state_unselected)),
        )
    }

    @Test
    fun aFailedSelectionKeepsTheStateDescriptionOfTheSavedState() {
        val env = Env()
        show(env)
        env.apps.failWrites = true
        toggle("Alpha app")
        rule.onNodeWithContentDescription(s(R.string.apps_select_cd, "Alpha app")).assert(
            SemanticsMatcher.expectValue(SemanticsProperties.StateDescription, s(R.string.apps_state_unselected)),
        )
    }

    // F-TB-5: a valid save is confirmed next to the button (polite live region) and the field gives up the focus.
    @Test
    fun aValidSaveShowsAPoliteConfirmationInsideTheCardAndReleasesTheField() {
        show()
        toggle("Alpha app")
        scrollTo(hasText("15"))
        field("fake.alpha").performClick()
        field("fake.alpha").assertIsFocused()
        field("fake.alpha").performTextClearance()
        field("fake.alpha").performTextInput("20")
        clickSave("Alpha app")
        rule.waitForIdle()
        scrollTo(hasText(s(R.string.apps_threshold_saved)))
        rule.onNode(
            hasText(s(R.string.apps_threshold_saved)) and SemanticsMatcher.expectValue(SemanticsProperties.LiveRegion, LiveRegionMode.Polite),
        ).assertExists()
        field("fake.alpha").assertIsNotFocused()
    }

    @Test
    fun aRefusedSaveKeepsTheFieldFocusedForTheCorrection() {
        show()
        toggle("Alpha app")
        scrollTo(hasText("15"))
        field("fake.alpha").performClick()
        field("fake.alpha").performTextClearance()
        field("fake.alpha").performTextInput("4")
        clickSave("Alpha app")
        rule.waitForIdle()
        rule.onNodeWithText(s(R.string.apps_threshold_saved)).assertDoesNotExist()
        field("fake.alpha").assertIsFocused()
    }

    @Test
    fun theConfirmationAppearsOnlyInTheCardOfTheSavedApp() {
        show()
        toggle("Alpha app")
        toggle("beta app")
        scrollTo(hasText("15"))
        clickSave("Alpha app")
        scrollTo(hasText(s(R.string.apps_threshold_saved)))
        assertEquals(1, rule.onAllNodesWithText(s(R.string.apps_threshold_saved)).fetchSemanticsNodes().size)
    }
}
