package com.fuga.app.spaces

import android.content.Context
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasAnyDescendant
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasScrollAction
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isDialog
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTextReplacement
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import app.fuga.domain.nfc.NfcTokenCodec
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
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

/** Editing a Space and the read result card on Robolectric: semantics, dialog, live regions, Spanish, short window at 200 % font. */
@RunWith(AndroidJUnit4::class)
class SpacesEditingScreenTest {
    @get:Rule
    val rule = createComposeRule()

    private val context: Context = ApplicationProvider.getApplicationContext()
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private val intentions = FakeIntentionRepository(listOf("Read", "Walk"))
    private val spaces = FakeSpaceRepository(intentions)
    private val nfc = FakeNfcSpaceManager(NfcAvailability.Available)
    private val codec = NfcTokenCodec()
    private val value = ByteArray(16) { (it + 3).toByte() }
    private lateinit var controller: SpacesController

    @After
    fun tearDown() = scope.cancel()

    private fun s(id: Int, vararg args: Any) = context.getString(id, *args)

    private fun show(withLayout: Boolean = false) {
        runBlocking { spaces.register("Desk", codec.hash(value), 1) }
        controller = newSpacesController(spaces, intentions, nfc, scope)
        rule.setContent {
            FugaTheme(darkTheme = false) {
                if (withLayout) {
                    val compact = LocalConfiguration.current.screenHeightDp < COMPACT_HEIGHT_DP
                    AppNavigationLayout(compactHeight = compact, currentRoute = Destination.Spaces.route, onNavigate = {}) { padding ->
                        Box(Modifier.padding(padding)) { SpacesScreen(controller) }
                    }
                } else {
                    SpacesScreen(controller)
                }
            }
        }
        rule.waitForIdle()
    }

    /** A button inside the dialog window: it is not in the scrolling column. */
    private fun tap(node: androidx.compose.ui.test.SemanticsNodeInteraction) {
        node.performClick()
        rule.waitForIdle()
    }

    private fun click(node: androidx.compose.ui.test.SemanticsNodeInteraction) {
        node.performScrollTo().performClick()
        rule.waitForIdle()
    }

    private fun assertPolite(text: String) = rule.onNodeWithText(text)
        .assert(SemanticsMatcher.expectValue(SemanticsProperties.LiveRegion, LiveRegionMode.Polite))

    /** The one notice node is a polite live region inside the card of the edited Space. */
    private fun assertNoticeInCardOf(spaceId: Long, text: String) {
        assertEquals(1, rule.onAllNodes(hasText(text)).fetchSemanticsNodes().size)
        rule.onNode(hasText(text) and hasAnyAncestor(hasTestTag(SPACE_CARD_TAG_PREFIX + spaceId))).assertExists()
        assertPolite(text)
    }

    private fun action(id: Int, name: String = "Desk") = rule.onNode(hasContentDescription(s(id, name)) and hasClickAction())

    /** Delete is destructive: only reachable through the overflow menu of the row (task 19.3). */
    private fun overflow(name: String = "Desk") = rule.onNode(hasContentDescription(s(R.string.more_actions_for_cd, name)) and hasClickAction())

    /** F9: Rename, Change Intention and Delete are entries of the row overflow menu. */
    private fun openAction(id: Int) {
        click(overflow())
        tap(action(id))
    }

    private fun deleteViaOverflow() = openAction(R.string.spaces_action_delete_desc)

    @Test
    fun theThreeActionsAreOnlyInTheOverflowMenuAndTheNameIsOneNode() {
        show()
        listOf(
            R.string.spaces_action_rename_desc to "Rename Desk",
            R.string.spaces_action_relink_desc to "Change the Intention of Desk",
            R.string.spaces_action_delete_desc to "Delete Desk",
        ).forEach { (id, expected) ->
            assertEquals(expected, s(id, "Desk"))
            // Closed menu: no loose button for the action.
            action(id).assertDoesNotExist()
        }
        // The name is spoken by one node (the text block); only the overflow button carries the name as a description.
        assertEquals(1, rule.onAllNodes(hasText("Desk")).fetchSemanticsNodes().size)
        overflow().assertExists()
        assertEquals(1, rule.onAllNodes(hasContentDescription("Desk", substring = true)).fetchSemanticsNodes().size)
        rule.onNodeWithText(s(R.string.spaces_linked, "Read"), useUnmergedTree = false).assertExists()
        // Opened, the menu offers all three, each naming the Space once.
        click(overflow())
        listOf(R.string.spaces_action_rename_desc, R.string.spaces_action_relink_desc, R.string.spaces_action_delete_desc)
            .forEach { action(it).assertExists() }
    }

    @Test
    fun renameShowsTheFieldWithItsCounterAsAPlainNodeAndSavesTheNewName() {
        show()
        openAction(R.string.spaces_action_rename_desc)
        rule.onNodeWithTag(SPACE_RENAME_FIELD_TAG).assertExists()
        rule.onNodeWithText(s(R.string.spaces_name_counter, 4, 50))
            .assert(SemanticsMatcher.keyNotDefined(SemanticsProperties.LiveRegion))
        rule.onNodeWithTag(SPACE_RENAME_FIELD_TAG).performTextReplacement("Den")
        rule.waitForIdle()
        rule.onNodeWithText(s(R.string.spaces_name_counter, 3, 50)).assertExists()
        click(rule.onNode(hasText(s(R.string.spaces_rename_save)) and hasClickAction()))
        assertEquals("Den", spaces.items.single().name)
        rule.onNodeWithTag(SPACE_RENAME_FIELD_TAG).assertDoesNotExist()
        assertNoticeInCardOf(spaces.items.single().id, s(R.string.spaces_renamed))
    }

    @Test
    fun aBlankOrTooLongNameSetsTheFieldErrorAndAPoliteMessage() {
        show()
        openAction(R.string.spaces_action_rename_desc)
        rule.onNodeWithTag(SPACE_RENAME_FIELD_TAG).performTextReplacement("   ")
        click(rule.onNode(hasText(s(R.string.spaces_rename_save)) and hasClickAction()))
        rule.onNodeWithTag(SPACE_RENAME_FIELD_TAG)
            .assert(SemanticsMatcher.expectValue(SemanticsProperties.Error, s(R.string.spaces_name_required)))
        assertPolite(s(R.string.spaces_name_required))
        rule.onNodeWithTag(SPACE_RENAME_FIELD_TAG).performTextReplacement("a".repeat(51))
        click(rule.onNode(hasText(s(R.string.spaces_rename_save)) and hasClickAction()))
        rule.onNodeWithTag(SPACE_RENAME_FIELD_TAG)
            .assert(SemanticsMatcher.expectValue(SemanticsProperties.Error, s(R.string.spaces_name_too_long, 50)))
        assertEquals("Desk", spaces.items.single().name)
    }

    @Test
    fun theIntentionPickerOffersNoIntentionTheLinkedOneAndFreeOnesAndRemovesTheLink() {
        show()
        openAction(R.string.spaces_action_relink_desc)
        rule.onNode(hasText(s(R.string.spaces_intention_none)) and hasClickAction()).assertExists()
        // "Read" is linked to this Space (selected); "Walk" is free. Each text exists once in the picker.
        rule.onNode(hasText("Read") and hasClickAction()).assertExists()
        rule.onNode(hasText("Walk") and hasClickAction()).assertExists()
        click(rule.onNode(hasText(s(R.string.spaces_intention_none)) and hasClickAction()))
        assertEquals(null, spaces.items.single().intentionId)
        assertNoticeInCardOf(spaces.items.single().id, s(R.string.spaces_intention_removed))
    }

    @Test
    fun deleteAsksFirstCancelKeepsTheSpaceAndConfirmRemovesIt() {
        show()
        deleteViaOverflow()
        rule.onNodeWithText("Delete this Space?").assertExists()
        rule.onNodeWithText("The tag itself is not changed. It will read as an unregistered tag afterwards.").assertExists()
        tap(rule.onNode(hasText(s(R.string.spaces_cancel)) and hasClickAction() and hasAnyAncestor(isDialog())))
        rule.onNodeWithText("Delete this Space?").assertDoesNotExist()
        assertEquals(1, spaces.items.size)
        rule.onNodeWithText("Desk").assertExists()

        deleteViaOverflow()
        tap(rule.onNode(hasText(s(R.string.spaces_delete_confirm)) and hasClickAction() and hasAnyAncestor(isDialog())))
        assertEquals(0, spaces.items.size)
        rule.onNodeWithText("Desk").assertDoesNotExist()
        // The card is gone, so the notice sits where the list starts, still a polite live region (one node).
        assertEquals(1, rule.onAllNodes(hasText("Space deleted.")).fetchSemanticsNodes().size)
        assertPolite("Space deleted.")
    }

    @Test
    fun aFailedDeleteSaysTheOperationWasNotCompletedAndKeepsTheRow() {
        show()
        deleteViaOverflow()
        spaces.failWrites = true
        tap(rule.onNode(hasText(s(R.string.spaces_delete_confirm)) and hasClickAction() and hasAnyAncestor(isDialog())))
        assertEquals(1, spaces.items.size)
        assertPolite(s(R.string.spaces_op_failed))
    }

    @Test
    fun theReadResultCardShowsEachOutcomeInAPoliteLiveRegion() {
        show()
        rule.runOnUiThread { controller.onLaunchMessage(codec.buildRecord(value)) }
        rule.waitForIdle()
        assertPolite("Arrival noted: Desk. Only that you were near is recorded.")
        rule.runOnUiThread { controller.onLaunchMessage(codec.buildRecord(ByteArray(16) { 9 })) }
        rule.waitForIdle()
        assertPolite("This tag is not registered as a Space.")
        rule.runOnUiThread { controller.onLaunchMessage(byteArrayOf(1, 2, 3)) }
        rule.waitForIdle()
        assertPolite("This is not a FUGA Space tag.")
        rule.runOnUiThread { controller.onLaunchMessage(null) }
        rule.waitForIdle()
        assertPolite("The tag could not be read. Hold the phone still with the tag close.")
        click(rule.onNode(hasText(s(R.string.spaces_action_close)) and hasClickAction()))
        rule.onNodeWithText(s(R.string.spaces_read_incomplete)).assertDoesNotExist()
    }

    @Test
    @Config(qualifiers = "es")
    fun spanishTextsOfEditingAndReading() {
        show()
        rule.onNodeWithContentDescription("Más acciones para Desk").assertExists()
        click(overflow())
        rule.onNodeWithContentDescription("Renombrar Desk").assertExists()
        rule.onNodeWithContentDescription("Cambiar la Intención de Desk").assertExists()
        rule.onNodeWithContentDescription("Eliminar Desk").assertExists()
        rule.onNodeWithText("Cambiar Intención").assertExists()
        tap(action(R.string.spaces_action_delete_desc))
        rule.onNodeWithContentDescription("Eliminar Desk").assertDoesNotExist()
        rule.onNodeWithText("¿Eliminar este Espacio?").assertExists()
        rule.onNodeWithText("La etiqueta en sí no se modifica. Después se leerá como una etiqueta sin registrar.").assertExists()
        tap(rule.onNode(hasText("Cancelar") and hasClickAction() and hasAnyAncestor(isDialog())))
        rule.runOnUiThread { controller.onLaunchMessage(codec.buildRecord(value)) }
        rule.waitForIdle()
        rule.onNodeWithText("Llegada anotada: Desk. Solo se anota que estuviste cerca.").assertExists()
        rule.runOnUiThread { controller.onLaunchMessage(null) }
        rule.waitForIdle()
        rule.onNodeWithText("No se pudo leer la etiqueta. Mantén el teléfono quieto con la etiqueta cerca.").assertExists()
    }

    @Test
    @Config(qualifiers = "w891dp-h411dp-land")
    fun everythingIsReachableOnTheShortWindowAtDoubleFontSize() {
        RuntimeEnvironment.setFontScale(2.0f)
        show(withLayout = true)
        rule.runOnUiThread { controller.onLaunchMessage(codec.buildRecord(ByteArray(16) { 9 })) }
        rule.waitForIdle()
        val scroller = hasScrollAction() and hasAnyDescendant(hasText(s(R.string.spaces_list_heading)))
        rule.onNode(scroller).performScrollToNode(hasText(s(R.string.spaces_read_unregistered)))
        rule.onNodeWithText(s(R.string.spaces_read_unregistered)).assertIsDisplayed()
        rule.onNode(scroller).performScrollToNode(hasContentDescription(s(R.string.more_actions_for_cd, "Desk")))
        overflow().assertIsDisplayed()
        openAction(R.string.spaces_action_rename_desc)
        rule.onNode(scroller).performScrollToNode(hasText(s(R.string.spaces_rename_save)))
        rule.onNode(hasText(s(R.string.spaces_rename_save)) and hasClickAction()).assertIsDisplayed()
        click(rule.onNode(hasText(s(R.string.spaces_cancel)) and hasClickAction()))
        deleteViaOverflow()
        rule.onNode(hasText(s(R.string.spaces_delete_confirm)) and hasClickAction() and hasAnyAncestor(isDialog())).assertIsDisplayed()
        rule.onNode(hasText(s(R.string.spaces_cancel)) and hasClickAction() and hasAnyAncestor(isDialog())).assertIsDisplayed()
    }
}
