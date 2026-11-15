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
        val controller = SpacesController(spaces, intentions, nfc, scope)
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
    fun theSpacesOfTheListAreReachableToo() {
        show(FakeNfcSpaceManager(NfcAvailability.Available))
        rule.onNode(hasScrollAction() and hasAnyDescendant(hasText(s(R.string.spaces_list_heading))))
            .performScrollToNode(hasText("Garden"))
        rule.onNode(hasText("Garden")).assertIsDisplayed()
    }
}
