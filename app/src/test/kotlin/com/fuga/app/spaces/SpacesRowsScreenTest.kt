package com.fuga.app.spaces

import android.content.Context
import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.assertHeightIsAtLeast
import androidx.compose.ui.test.assertWidthIsAtLeast
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.unit.dp
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.fuga.app.R
import com.fuga.app.core.theme.FrauncesFamily
import com.fuga.app.core.theme.FugaColors
import com.fuga.app.core.theme.FugaTheme
import com.fuga.app.core.theme.fugaColors
import com.fuga.app.intentions.FakeIntentionRepository
import com.fuga.app.platform.nfc.NfcAvailability
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

/** F9: the rows of the Spaces list (separation, Fraunces names, violet only for the Intention, actions in the overflow). */
@RunWith(AndroidJUnit4::class)
class SpacesRowsScreenTest {
    @get:Rule
    val rule = createComposeRule()

    private val context: Context = ApplicationProvider.getApplicationContext()
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private val intentions = FakeIntentionRepository(listOf("Read", "Walk"))
    private val spaces = FakeSpaceRepository(intentions)
    private lateinit var colors: FugaColors

    @After
    fun tearDown() = scope.cancel()

    private fun s(id: Int, vararg args: Any) = context.getString(id, *args)

    private fun show(nfc: NfcAvailability = NfcAvailability.Available, vararg names: Pair<String, Long?>) {
        runBlocking { names.forEachIndexed { i, (name, intention) -> spaces.register(name, fakeHash(i + 1), intention) } }
        val controller = newSpacesController(spaces, intentions, FakeNfcSpaceManager(nfc), scope)
        rule.setContent {
            FugaTheme(darkTheme = false) {
                colors = MaterialTheme.fugaColors
                SpacesScreen(controller)
            }
        }
        rule.waitForIdle()
    }

    private fun layoutOf(text: String): TextLayoutResult {
        val results = ArrayList<TextLayoutResult>()
        rule.onNodeWithText(text, useUnmergedTree = true).fetchSemanticsNode().config[SemanticsActions.GetTextLayoutResult].action!!.invoke(results)
        return results.first()
    }

    private fun overflow(name: String) = rule.onNode(hasContentDescription(s(R.string.more_actions_for_cd, name)) and hasClickAction())

    @Test
    fun consecutiveRowsAreSeparatedByADividerAndASingleRowHasNone() {
        show(NfcAvailability.Available, "Desk" to 1L, "Garden" to null, "Chair" to null)
        assertEquals(2, rule.onAllNodes(androidx.compose.ui.test.hasTestTag(SPACE_DIVIDER_TAG)).fetchSemanticsNodes().size)
    }

    @Test
    fun aSingleRowHasNoDivider() {
        show(NfcAvailability.Available, "Desk" to 1L)
        assertEquals(0, rule.onAllNodes(androidx.compose.ui.test.hasTestTag(SPACE_DIVIDER_TAG)).fetchSemanticsNodes().size)
        rule.onNodeWithTag(SPACE_CARD_TAG_PREFIX + spaces.items.first().id).assertHeightIsAtLeast(64.dp)
    }

    @Test
    fun theNameIsInFrauncesInTextoAndIsNotCut() {
        val long = "Mi escritorio junto a la ventana del segundo piso"
        show(NfcAvailability.Available, long to null)
        val style = layoutOf(long).layoutInput.style
        assertEquals(FrauncesFamily, style.fontFamily)
        assertEquals(22f, style.fontSize.value, 0f)
        assertEquals(colors.texto, style.color)
        assertEquals(Int.MAX_VALUE, layoutOf(long).layoutInput.maxLines)
    }

    @Test
    fun aLinkedIntentionHasTheSproutAndIsVioletAnUnlinkedOneHasNeitherAndIsSoftText() {
        show(NfcAvailability.Available, "Desk" to 1L, "Garden" to null)
        // One sprout only: Desk is linked, Garden is not.
        assertEquals(1, rule.onAllNodes(androidx.compose.ui.test.hasTestTag(SPACE_INTENTION_ICON_TAG), useUnmergedTree = true).fetchSemanticsNodes().size)
        assertEquals(colors.intencion, layoutOf(s(R.string.spaces_linked, "Read")).layoutInput.style.color)
        val notLinked = layoutOf(s(R.string.spaces_not_linked)).layoutInput.style.color
        assertEquals(colors.textoSuave, notLinked)
        assertTrue(notLinked != colors.intencion)
    }

    @Test
    fun theActionsAreHiddenUntilTheOverflowOpensAndAreAlsoCustomActions() {
        show(NfcAvailability.Available, "Desk" to 1L)
        listOf(R.string.spaces_action_rename, R.string.spaces_action_relink, R.string.spaces_action_delete).forEach {
            rule.onNodeWithText(s(it)).assertDoesNotExist()
        }
        overflow("Desk").assertHeightIsAtLeast(48.dp).assertWidthIsAtLeast(48.dp)
        val node = rule.onNodeWithText("Desk", useUnmergedTree = false).fetchSemanticsNode()
        val labels = node.config[SemanticsActions.CustomActions].map { it.label }
        assertEquals(
            listOf(
                s(R.string.spaces_action_rename_desc, "Desk"),
                s(R.string.spaces_action_relink_desc, "Desk"),
                s(R.string.spaces_action_delete_desc, "Desk"),
            ),
            labels,
        )
        overflow("Desk").performScrollTo().performClick()
        rule.waitForIdle()
        listOf(R.string.spaces_action_rename, R.string.spaces_action_relink, R.string.spaces_action_delete).forEach {
            rule.onNode(hasText(s(it)) and hasClickAction()).assertHeightIsAtLeast(48.dp)
        }
    }

    @Test
    fun aCustomActionOpensTheRenamePanelUnderTheRow() {
        show(NfcAvailability.Available, "Desk" to null)
        val node = rule.onNodeWithText("Desk").fetchSemanticsNode()
        val rename = node.config[SemanticsActions.CustomActions].first()
        rule.runOnUiThread { rename.action() }
        rule.waitForIdle()
        rule.onNodeWithTag(SPACE_RENAME_FIELD_TAG).assertExists()
    }

    @Test
    fun nfcOnShowsOnlyAQuietLineNfcOffKeepsTheCardWithItsAction() {
        show(NfcAvailability.Available)
        rule.onNodeWithTag(NFC_ON_LINE_TAG).assertExists()
        assertEquals(colors.textoSuave, layoutOf(s(R.string.spaces_nfc_on)).layoutInput.style.color)
        rule.onNodeWithText(s(R.string.spaces_nfc_title)).assertDoesNotExist()
        assertEquals(0, rule.onAllNodes(hasText(s(R.string.spaces_nfc_open_settings)) and hasClickAction()).fetchSemanticsNodes().size)
    }

    @Test
    fun nfcOffKeepsTheCard() {
        show(NfcAvailability.Disabled)
        rule.onNodeWithTag(NFC_ON_LINE_TAG).assertDoesNotExist()
        rule.onNodeWithText(s(R.string.spaces_nfc_off)).assertExists()
        rule.onNode(hasText(s(R.string.spaces_nfc_open_settings)) and hasClickAction()).assertHeightIsAtLeast(48.dp)
    }

    @Test
    @Config(qualifiers = "es")
    fun spanishTexts() {
        show(NfcAvailability.Available, "Escritorio" to 1L)
        rule.onNodeWithText("El NFC está encendido.").assertExists()
        rule.onNodeWithText("Intención: Read", useUnmergedTree = true).assertExists()
        overflow("Escritorio").performScrollTo().performClick()
        rule.waitForIdle()
        listOf("Renombrar", "Cambiar Intención", "Eliminar").forEach { rule.onNodeWithText(it).assertExists() }
    }

    @Test
    fun atDoubleFontSizeTheLongNameAndTheIntentionStayInTheTree() {
        RuntimeEnvironment.setFontScale(2.0f)
        val long = "Mi escritorio junto a la ventana del segundo piso"
        show(NfcAvailability.Available, long to 1L, "Garden" to null)
        rule.onNodeWithText(long, useUnmergedTree = true).performScrollTo().assertExists()
        rule.onNodeWithText(s(R.string.spaces_linked, "Read"), useUnmergedTree = true).assertExists()
        overflow(long).assertHeightIsAtLeast(48.dp)
    }
}
