package com.fuga.app.core

import android.content.Context
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertHeightIsAtLeast
import androidx.compose.ui.test.assertHeightIsEqualTo
import androidx.compose.ui.test.assertWidthIsEqualTo
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.unit.dp
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.fuga.app.R
import com.fuga.app.core.theme.FugaTheme
import com.fuga.app.core.ui.EMPTY_STATE_ICON_TAG
import com.fuga.app.core.ui.PRIMARY_ACTION_TAG
import com.fuga.app.history.FakeHistoryRepository
import com.fuga.app.history.HistoryController
import com.fuga.app.history.HistoryScreen
import com.fuga.app.history.TestHistoryFormats
import com.fuga.app.intentions.FakeIntentionRepository
import com.fuga.app.intentions.IntentionsController
import com.fuga.app.intentions.IntentionsScreen
import com.fuga.app.platform.nfc.NfcAvailability
import com.fuga.app.spaces.FakeClock
import com.fuga.app.spaces.FakeNfcSpaceManager
import com.fuga.app.spaces.FakeSpaceRepository
import com.fuga.app.spaces.FakeTagIo
import com.fuga.app.spaces.SpacesScreen
import com.fuga.app.spaces.newSpacesController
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
 * Empty states of Intentions, Spaces and History (visual pass 1) on Robolectric, light and dark, English and Spanish:
 * decorative icon badge, a heading, one sentence, and an action only where the person can act (Intentions: create;
 * Spaces: the existing register action, only while NFC is on; History: none).
 */
@RunWith(AndroidJUnit4::class)
@Config(qualifiers = "w360dp-h2400dp")
class EmptyStatesTest {
    @get:Rule
    val rule = createComposeRule()

    private val context: Context = ApplicationProvider.getApplicationContext()
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private val dark = mutableStateOf(false)

    @After
    fun tearDown() = scope.cancel()

    private fun s(id: Int) = context.getString(id)

    private fun showIntentions() {
        val controller = IntentionsController(FakeIntentionRepository(), scope)
        rule.setContent { FugaTheme(darkTheme = dark.value) { IntentionsScreen(controller) } }
        rule.waitForIdle()
    }

    private fun showSpaces(nfc: NfcAvailability = NfcAvailability.Available) {
        val intentions = FakeIntentionRepository()
        val controller = newSpacesController(FakeSpaceRepository(intentions), intentions, FakeNfcSpaceManager(nfc), scope, FakeTagIo(), FakeClock())
        rule.setContent { FugaTheme(darkTheme = dark.value) { SpacesScreen(controller) } }
        rule.waitForIdle()
    }

    private fun showHistory() {
        val controller = HistoryController(FakeHistoryRepository(), scope)
        rule.setContent { FugaTheme(darkTheme = dark.value) { HistoryScreen(controller, TestHistoryFormats()) } }
        rule.waitForIdle()
    }

    private val isHeading = SemanticsMatcher.keyIsDefined(SemanticsProperties.Heading)
    private val noDescription = SemanticsMatcher.keyNotDefined(SemanticsProperties.ContentDescription)

    private fun assertQuietArea(title: Int, body: Int) {
        rule.onNodeWithText(s(title)).assertIsDisplayed().assert(isHeading)
        rule.onNodeWithText(s(body)).assertIsDisplayed()
        // The badge is the 96 dp ridges glyph (19.5), decorative: it has no description of its own, the heading says the same thing.
        rule.onNodeWithTag(EMPTY_STATE_ICON_TAG, useUnmergedTree = true).assertExists().assert(noDescription).assertWidthIsEqualTo(96.dp).assertHeightIsEqualTo(96.dp)
    }

    private fun toggleTheme() {
        dark.value = !dark.value
        rule.waitForIdle()
    }

    @Test
    fun intentionsEmptyStateHasOneCreateActionOfAtLeast48dp() {
        showIntentions()
        assertQuietArea(R.string.intentions_empty_title, R.string.intentions_empty_body)
        val action = rule.onNode(hasText(s(R.string.intentions_empty_action)) and hasClickAction())
        action.assertIsDisplayed().assertHeightIsAtLeast(48.dp)
        toggleTheme()
        assertQuietArea(R.string.intentions_empty_title, R.string.intentions_empty_body)
    }

    @Test
    @Config(qualifiers = "es-w360dp-h2400dp")
    fun intentionsEmptyStateInSpanish() {
        showIntentions()
        assertQuietArea(R.string.intentions_empty_title, R.string.intentions_empty_body)
        rule.onNode(hasText("Crear tu primera Intención") and hasClickAction()).assertIsDisplayed().assertHeightIsAtLeast(48.dp)
        toggleTheme()
        assertQuietArea(R.string.intentions_empty_title, R.string.intentions_empty_body)
    }

    @Test
    fun spacesEmptyStateAddsNoSecondRegisterAction() {
        showSpaces()
        assertQuietArea(R.string.spaces_empty_title, R.string.spaces_empty_body)
        // The one register action of the screen sits right above the empty area; the area does not repeat it.
        rule.onAllNodes(hasText(s(R.string.spaces_register)) and hasClickAction()).assertCountEquals(1)
        rule.onNode(hasText(s(R.string.spaces_register)) and hasClickAction()).assertHeightIsAtLeast(48.dp)
        toggleTheme()
        assertQuietArea(R.string.spaces_empty_title, R.string.spaces_empty_body)
    }

    @Test
    fun spacesEmptyStateWithNfcOffOffersNoRegisterAction() {
        showSpaces(NfcAvailability.Disabled)
        assertQuietArea(R.string.spaces_empty_title, R.string.spaces_empty_body)
        rule.onAllNodes(hasText(s(R.string.spaces_register)) and hasClickAction()).assertCountEquals(0)
    }

    @Test
    @Config(qualifiers = "es-w360dp-h2400dp")
    fun spacesEmptyStateInSpanish() {
        showSpaces()
        assertQuietArea(R.string.spaces_empty_title, R.string.spaces_empty_body)
        toggleTheme()
        assertQuietArea(R.string.spaces_empty_title, R.string.spaces_empty_body)
    }

    @Test
    fun historyEmptyStateHasNoAction() {
        showHistory()
        assertQuietArea(R.string.history_empty_title, R.string.history_empty_body)
        rule.onAllNodes(hasClickAction()).assertCountEquals(0)
        rule.onAllNodesWithTag(PRIMARY_ACTION_TAG).assertCountEquals(0)
        toggleTheme()
        assertQuietArea(R.string.history_empty_title, R.string.history_empty_body)
        assertEquals(0, rule.onAllNodes(hasClickAction()).fetchSemanticsNodes().size)
    }

    @Test
    @Config(qualifiers = "es-w360dp-h2400dp")
    fun historyEmptyStateInSpanish() {
        showHistory()
        assertQuietArea(R.string.history_empty_title, R.string.history_empty_body)
        rule.onAllNodes(hasClickAction()).assertCountEquals(0)
    }
}
