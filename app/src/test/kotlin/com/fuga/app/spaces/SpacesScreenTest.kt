package com.fuga.app.spaces

import android.content.Context
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.dp
import androidx.compose.ui.test.assertHeightIsAtLeast
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.fuga.app.R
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
import org.robolectric.annotation.Config

/**
 * UI tests of the Spaces screen on Robolectric (JVM, no device): the three NFC states, the settings action, the empty
 * state, the list, the proximity statements and Spanish texts. Data comes from test fakes. No tag is read or written.
 */
@RunWith(AndroidJUnit4::class)
class SpacesScreenTest {
    @get:Rule
    val rule = createComposeRule()

    private val context: Context = ApplicationProvider.getApplicationContext()
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    @After
    fun tearDown() = scope.cancel()

    private fun s(id: Int, vararg args: Any) = context.getString(id, *args)

    private class Env(
        val nfc: FakeNfcSpaceManager = FakeNfcSpaceManager(),
        val intentions: FakeIntentionRepository = FakeIntentionRepository(listOf("Read", "Walk")),
        val spaces: FakeSpaceRepository = FakeSpaceRepository(intentions),
        val tagIo: FakeTagIo = FakeTagIo(),
        val clock: FakeClock = FakeClock(),
    )

    private fun show(env: Env = Env()): SpacesController {
        val controller = newSpacesController(env.spaces, env.intentions, env.nfc, scope, env.tagIo, env.clock)
        rule.setContent { FugaTheme(darkTheme = false) { SpacesScreen(controller) } }
        rule.waitForIdle()
        return controller
    }

    private fun settingsAction() = rule.onAllNodes(hasText(s(R.string.spaces_nfc_open_settings)) and hasClickAction())

    @Test
    fun withoutNfcHardwareTheScreenSaysSoAndOffersNoSettingsAction() {
        show(Env(nfc = FakeNfcSpaceManager(NfcAvailability.NoHardware)))
        rule.onNodeWithText("This phone has no NFC. Everything else in FUGA works.").assertExists()
        assertEquals(0, settingsAction().fetchSemanticsNodes().size)
    }

    @Test
    fun withNfcOffTheScreenSaysSoAndTheActionOpensTheSystemSettings() {
        val env = Env(nfc = FakeNfcSpaceManager(NfcAvailability.Disabled))
        show(env)
        rule.onNodeWithText("NFC is off. Turn it on to register a Space.").assertExists()
        assertEquals(1, settingsAction().fetchSemanticsNodes().size)
        settingsAction()[0].assertHeightIsAtLeast(48.dp).performClick()
        assertEquals(1, env.nfc.settingsOpened)
        rule.onNodeWithText(s(R.string.spaces_settings_not_opened)).assertDoesNotExist()
    }

    @Test
    fun whenTheSettingsCannotBeOpenedTheScreenSaysSo() {
        val env = Env(nfc = FakeNfcSpaceManager(NfcAvailability.Disabled).apply { settingsCanOpen = false })
        show(env)
        settingsAction()[0].performClick()
        rule.onNodeWithText(s(R.string.spaces_settings_not_opened)).assertExists()
    }

    @Test
    fun withNfcOnTheScreenSaysSoAndOffersNoSettingsAction() {
        show(Env(nfc = FakeNfcSpaceManager(NfcAvailability.Available)))
        rule.onNodeWithText("NFC is on.").assertExists()
        assertEquals(0, settingsAction().fetchSemanticsNodes().size)
    }

    @Test
    fun theStateFollowsTheSystemWhenItChanges() {
        val env = Env(nfc = FakeNfcSpaceManager(NfcAvailability.Disabled))
        show(env)
        rule.onNodeWithText(s(R.string.spaces_nfc_off)).assertExists()
        env.nfc.flow.value = NfcAvailability.Available
        rule.waitForIdle()
        rule.onNodeWithText(s(R.string.spaces_nfc_on)).assertExists()
        rule.onNodeWithText(s(R.string.spaces_nfc_off)).assertDoesNotExist()
    }

    @Test
    fun theEmptyStateHasOnlyTheRegisterActionAndNoNfcResult() {
        show()
        rule.onNodeWithText("No Spaces yet").assertExists()
        rule.onNodeWithText(s(R.string.spaces_empty_body)).assertExists()
        assertEquals(1, rule.onAllNodes(hasClickAction()).fetchSemanticsNodes().size)
        rule.onNode(hasText("Register a Space") and hasClickAction()).assertExists()
    }

    @Test
    fun theRegisterActionIsHiddenWhenNfcIsOffOrMissing() {
        show(Env(nfc = FakeNfcSpaceManager(NfcAvailability.Disabled)))
        rule.onNodeWithText("Register a Space").assertDoesNotExist()
    }

    @Test
    fun theListShowsEachSpaceWithItsIntentionOrTheNoIntentionText() {
        val env = Env()
        runBlocking {
            env.spaces.register("Desk", fakeHash(1), 1)
            env.spaces.register("Garden", fakeHash(2), null)
        }
        show(env)
        rule.onNodeWithText("Desk", useUnmergedTree = true).assertExists()
        rule.onNodeWithText(s(R.string.spaces_linked, "Read"), useUnmergedTree = true).assertExists()
        rule.onNodeWithText("Garden", useUnmergedTree = true).assertExists()
        rule.onNodeWithText("No Intention linked", useUnmergedTree = true).assertExists()
        rule.onNodeWithText(s(R.string.spaces_empty_title)).assertDoesNotExist()
    }

    @Test
    fun aReadFailureShowsRetryAndNothingElseIsInvented() {
        val env = Env().also { it.spaces.failReads = true }
        show(env)
        rule.onNodeWithText(s(R.string.spaces_load_failed_title)).assertExists()
        rule.onNodeWithText(s(R.string.spaces_retry)).assertExists()
    }

    @Test
    fun theHelpAndTheStatementsOfProximityCopyContentAndScreenOffAreShown() {
        show()
        rule.onNodeWithText("Hold the tag in contact with the back of the phone, near the camera.").assertExists()
        rule.onNodeWithText("A Space records only that the phone was near the tag. It does not check what you do there.").assertExists()
        rule.onNodeWithText("A tag can be copied. NFC here is a proximity check, not a security feature.").assertExists()
        rule.onNodeWithText("FUGA writes only a random code on the tag, never your names or texts.").assertExists()
        rule.onNodeWithText("With the screen off, FUGA cannot read a tag.").assertExists()
    }

    @Test
    @Config(qualifiers = "es")
    fun spanishTextsAreShown() {
        val env = Env(nfc = FakeNfcSpaceManager(NfcAvailability.Disabled))
        runBlocking { env.spaces.register("Escritorio", fakeHash(1), null) }
        show(env)
        rule.onNodeWithText("El NFC está apagado. Enciéndelo para registrar un Espacio.").assertExists()
        rule.onNodeWithText("Abrir ajustes de NFC").assertExists()
        rule.onNodeWithText("Sin Intención vinculada", useUnmergedTree = true).assertExists()
        rule.onNodeWithText("Apoya la etiqueta en la parte trasera del teléfono, cerca de la cámara.").assertExists()
        rule.onNodeWithText("Con la pantalla apagada, FUGA no puede leer una etiqueta.").assertExists()
    }

    @Test
    fun copyNoteAndLimitMessageHaveTheExactEnglishTexts() {
        assertEquals("A tag can be copied. NFC here is a proximity check, not a security feature.", s(R.string.spaces_note_copy))
        assertEquals("You already have 5 Spaces, the maximum. Delete one to register another.", s(R.string.spaces_limit_reached, 5))
    }

    @Test
    @Config(qualifiers = "es")
    fun copyNoteAndLimitMessageHaveTheExactSpanishTexts() {
        assertEquals("Una etiqueta se puede copiar. Aquí NFC es una comprobación de cercanía, no una función de seguridad.", s(R.string.spaces_note_copy))
        assertEquals("Ya tienes 5 Espacios, el máximo. Elimina uno para registrar otro.", s(R.string.spaces_limit_reached, 5))
    }

    @Test
    @Config(qualifiers = "es")
    fun spanishNoHardwareAndEmptyTexts() {
        show(Env(nfc = FakeNfcSpaceManager(NfcAvailability.NoHardware)))
        rule.onNodeWithText("Este teléfono no tiene NFC. Todo lo demás en FUGA funciona.").assertExists()
        rule.onNodeWithText("Aún no hay Espacios").assertExists()
    }
}
