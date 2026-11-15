package com.fuga.app.spaces

import android.content.Context
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasAnyDescendant
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasScrollAction
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.fuga.app.R
import com.fuga.app.core.AppNavigationLayout
import com.fuga.app.core.COMPACT_HEIGHT_DP
import com.fuga.app.core.navigation.Destination
import com.fuga.app.core.theme.FugaTheme
import com.fuga.app.intentions.FakeIntentionRepository
import com.fuga.app.platform.nfc.NfcAvailability
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

/** The Spaces screen on the short landscape window of the reference device at 200 % font: everything is reachable by scrolling. */
@RunWith(AndroidJUnit4::class)
class SpacesLayoutTest {
    @get:Rule
    val rule = createComposeRule()

    private val context: Context = ApplicationProvider.getApplicationContext()
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    @Before
    fun bigFont() = RuntimeEnvironment.setFontScale(2.0f)

    @After
    fun tearDown() = scope.cancel()

    private fun s(id: Int) = context.getString(id)

    private fun show(nfc: FakeNfcSpaceManager) {
        val intentions = FakeIntentionRepository(listOf("Read"))
        val spaces = FakeSpaceRepository(intentions)
        runBlocking {
            spaces.register("Desk", fakeHash(1), 1)
            spaces.register("Garden", fakeHash(2), null)
        }
        val controller = newSpacesController(spaces, intentions, nfc, scope)
        rule.setContent {
            FugaTheme(darkTheme = false) {
                val compact = LocalConfiguration.current.screenHeightDp < COMPACT_HEIGHT_DP
                AppNavigationLayout(compactHeight = compact, currentRoute = Destination.Spaces.route, onNavigate = {}) { padding ->
                    Box(Modifier.padding(padding)) { SpacesScreen(controller) }
                }
            }
        }
        rule.waitForIdle()
    }

    private fun scrollTo(text: String) {
        rule.onNode(hasScrollAction() and hasAnyDescendant(hasText(s(R.string.spaces_list_heading))))
            .performScrollToNode(hasText(text))
        rule.onNodeWithText(text).assertIsDisplayed()
    }

    @Test
    @Config(qualifiers = "w891dp-h411dp-land")
    fun everythingIsReachableByScrollingAndTheSettingsActionWorks() {
        val nfc = FakeNfcSpaceManager(NfcAvailability.Disabled)
        show(nfc)
        listOf(
            R.string.spaces_nfc_off,
            R.string.spaces_list_heading,
            R.string.spaces_help_position,
            R.string.spaces_note_proximity,
            R.string.spaces_note_copy,
            R.string.spaces_note_content,
            R.string.spaces_note_screen_off,
        ).forEach { scrollTo(s(it)) }
        scrollTo(s(R.string.spaces_nfc_open_settings))
        rule.onNode(hasText(s(R.string.spaces_nfc_open_settings)) and hasClickAction()).performClick()
        assertEquals(1, nfc.settingsOpened)
    }

    @Test
    @Config(qualifiers = "w891dp-h411dp-land")
    fun theRegisterFormIsReachableByScrolling() {
        val nfc = FakeNfcSpaceManager(NfcAvailability.Available)
        show(nfc)
        scrollTo(s(R.string.spaces_register))
        rule.onNode(hasText(s(R.string.spaces_register)) and hasClickAction()).performClick()
        rule.waitForIdle()
        listOf(
            R.string.spaces_name_label,
            R.string.spaces_intention_heading,
            R.string.spaces_intention_none,
            R.string.spaces_intention_note,
            R.string.spaces_continue,
            R.string.spaces_cancel,
        ).forEach { scrollTo(s(it)) }
    }

    @Test
    @Config(qualifiers = "w891dp-h411dp-land")
    fun theWaitingStateAndItsCancelActionAreReachableByScrolling() {
        val nfc = FakeNfcSpaceManager(NfcAvailability.Available)
        show(nfc)
        scrollTo(s(R.string.spaces_register))
        rule.onNode(hasText(s(R.string.spaces_register)) and hasClickAction()).performClick()
        rule.waitForIdle()
        rule.onNode(hasSetTextAction()).performTextInput("Workbench")
        scrollTo(s(R.string.spaces_continue))
        rule.onNode(hasText(s(R.string.spaces_continue)) and hasClickAction()).performClick()
        rule.waitForIdle()
        listOf(s(R.string.spaces_waiting_title), context.getString(R.string.spaces_waiting_name, "Workbench"))
            .forEach { scrollTo(it) }
        scrollTo(s(R.string.spaces_cancel))
        rule.onNode(hasText(s(R.string.spaces_cancel)) and hasClickAction()).performClick()
        rule.waitForIdle()
        scrollTo(s(R.string.spaces_cancelled))
        scrollTo(s(R.string.spaces_action_retry))
        scrollTo(s(R.string.spaces_action_close))
    }

    @Test
    @Config(qualifiers = "w891dp-h411dp-land")
    fun theSpacesOfTheListAreReachableToo() {
        show(FakeNfcSpaceManager(NfcAvailability.Available))
        rule.onNode(hasScrollAction() and hasAnyDescendant(hasText(s(R.string.spaces_list_heading))))
            .performScrollToNode(hasText("Garden"))
        rule.onNode(hasText("Garden")).assertIsDisplayed()
    }
}
