package com.fuga.app.spaces

import android.content.Context
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertHeightIsAtLeast
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.unit.dp
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import app.fuga.domain.nfc.WriteOutcome
import com.fuga.app.R
import com.fuga.app.core.theme.FugaTheme
import com.fuga.app.intentions.FakeIntentionRepository
import com.fuga.app.platform.nfc.ExistingTag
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

/** Registration UI on Robolectric: form, field error semantics, waiting state, outcomes, Spanish texts. */
@RunWith(AndroidJUnit4::class)
class SpacesRegistrationScreenTest {
    @get:Rule
    val rule = createComposeRule()

    private val context: Context = ApplicationProvider.getApplicationContext()
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private val intentions = FakeIntentionRepository(listOf("Read", "Walk"))
    private val spaces = FakeSpaceRepository(intentions)
    private val nfc = FakeNfcSpaceManager(NfcAvailability.Available)
    private val tagIo = FakeTagIo()
    private val clock = FakeClock()
    private lateinit var controller: SpacesController

    @After
    fun tearDown() = scope.cancel()

    private fun s(id: Int, vararg args: Any) = context.getString(id, *args)

    private fun show() {
        controller = newSpacesController(spaces, intentions, nfc, scope, tagIo, clock)
        rule.setContent { FugaTheme(darkTheme = false) { SpacesScreen(controller) } }
        rule.waitForIdle()
    }

    private fun click(text: String) {
        // The window is small: scroll the button into view before the touch.
        rule.onNode(hasText(text) and hasClickAction()).performScrollTo().performClick()
        rule.waitForIdle()
    }

    private fun openForm(name: String? = null) {
        click(s(R.string.spaces_register))
        if (name != null) {
            rule.onNodeWithTag(SPACE_NAME_FIELD_TAG).performTextInput(name)
            rule.waitForIdle()
        }
    }

    private fun waitFor(name: String = "Desk") {
        openForm(name)
        click(s(R.string.spaces_continue))
    }

    private fun tag() {
        rule.runOnUiThread { nfc.deliver() }
        rule.waitForIdle()
    }

    private fun assertPolite(text: String) {
        rule.onNode(hasText(text) and SemanticsMatcher.expectValue(SemanticsProperties.LiveRegion, LiveRegionMode.Polite)).assertExists()
    }

    @Test
    fun theFormShowsTheFieldTheCounterAndThePickerWithNoIntentionFirst() {
        show()
        openForm("Desk")
        rule.onNodeWithText(s(R.string.spaces_name_label)).assertExists()
        rule.onNodeWithText(s(R.string.spaces_name_counter, 4, 50)).assertExists()
        rule.onNodeWithText(s(R.string.spaces_intention_none)).assertExists()
        // The name of an Intention appears once (F-TB-2): merged into its radio row.
        assertEquals(1, rule.onAllNodes(hasText("Read")).fetchSemanticsNodes().size)
        assertEquals(1, rule.onAllNodes(hasText("Walk")).fetchSemanticsNodes().size)
        rule.onNode(hasText(s(R.string.spaces_continue)) and hasClickAction()).assertHeightIsAtLeast(48.dp)
    }

    @Test
    fun theCounterIsItsOwnNodeAndNotALiveRegion() {
        show()
        openForm("Desk")
        rule.onNode(
            hasText(s(R.string.spaces_name_counter, 4, 50)) and SemanticsMatcher.keyNotDefined(SemanticsProperties.LiveRegion),
        ).assertExists()
    }

    @Test
    fun theCounterCountsAFlagAsOneCharacter() {
        show()
        openForm("\uD83C\uDDEA\uD83C\uDDF8")
        rule.onNodeWithText(s(R.string.spaces_name_counter, 1, 50)).assertExists()
    }

    @Test
    fun anEmptyNameIsAnnouncedWithErrorSemanticsAndAPoliteLiveRegion() {
        show()
        openForm()
        click(s(R.string.spaces_continue))
        val message = s(R.string.spaces_name_required)
        rule.onNodeWithTag(SPACE_NAME_FIELD_TAG).assert(SemanticsMatcher.expectValue(SemanticsProperties.Error, message))
        assertPolite(message)
        // Nothing waits and the counter is replaced by the message.
        rule.onNodeWithText(s(R.string.spaces_waiting_title)).assertDoesNotExist()
        rule.onNodeWithText(s(R.string.spaces_name_counter, 0, 50)).assertDoesNotExist()
    }

    @Test
    fun aTooLongNameKeepsTheTextAndSaysTheMaximum() {
        show()
        openForm("a".repeat(51))
        click(s(R.string.spaces_continue))
        rule.onNodeWithTag(SPACE_NAME_FIELD_TAG)
            .assert(SemanticsMatcher.expectValue(SemanticsProperties.Error, s(R.string.spaces_name_too_long, 50)))
        assertEquals("a".repeat(51), controller.state.value.form!!.name)
    }

    @Test
    fun theLimitIsAnnouncedPolitelyInTheForm() {
        runBlocking { repeat(5) { spaces.register("S$it", fakeHash(it + 1), null) } }
        show()
        // At the maximum the register action stays; pressing it opens no form and no wait.
        click(s(R.string.spaces_register))
        assertPolite(s(R.string.spaces_limit_reached, 5))
        rule.onNodeWithTag(SPACE_NAME_FIELD_TAG).assertDoesNotExist()
        rule.onNodeWithText(s(R.string.spaces_waiting_title)).assertDoesNotExist()
        assertEquals(5, spaces.items.size)
    }

    @Test
    fun continueShowsTheWaitingStateWithNameHintAndCancel() {
        show()
        waitFor("Desk")
        rule.onNodeWithText("Waiting for NFC tag").assertExists()
        rule.onNodeWithText(s(R.string.spaces_waiting_name, "Desk")).assertExists()
        // The hint is in the waiting card and in the help section below the list.
        assertEquals(2, rule.onAllNodes(hasText("Hold the tag in contact with the back of the phone, near the camera.")).fetchSemanticsNodes().size)
        rule.onNode(hasText("Cancel") and hasClickAction()).assertHeightIsAtLeast(48.dp)
        assertPolite("Waiting for NFC tag")
    }

    @Test
    fun cancelShowsTheCancelledMessageWithRetryAndCloseAndNothingWasWritten() {
        show()
        waitFor()
        click(s(R.string.spaces_cancel))
        assertPolite("Registration cancelled. Nothing was written.")
        rule.onNode(hasText("Retry") and hasClickAction()).assertExists()
        tag()
        // The tag is only read (F3): nothing is written. Its result card has its own Close.
        assertEquals(0, tagIo.attempts.size)
        rule.runOnUiThread { controller.dismissReadResult() }
        rule.waitForIdle()
        click(s(R.string.spaces_action_close))
        rule.onNodeWithText(s(R.string.spaces_register)).assertExists()
    }

    @Test
    fun aTimeoutShowsItsOwnMessageAndRetryWaitsAgain() {
        show()
        waitFor()
        clock.elapsed += 30_000
        rule.runOnUiThread { controller.checkTimeout() }
        rule.waitForIdle()
        assertPolite("No tag was detected in 30 seconds. Nothing was saved.")
        click(s(R.string.spaces_action_retry))
        rule.onNodeWithText(s(R.string.spaces_waiting_title)).assertExists()
    }

    @Test
    fun aWeakReadShowsTheHoldStillHintAndKeepsWaiting() {
        tagIo.writeResults += WriteOutcome.TAG_LOST
        show()
        waitFor()
        tag()
        assertPolite("The tag could not be read. Hold the phone still with the tag close.")
        rule.onNodeWithText(s(R.string.spaces_waiting_title)).assertExists()
        rule.onNodeWithText("This tag has an invalid format").assertDoesNotExist()
        tag()
        assertPolite(s(R.string.spaces_saved, "Desk"))
    }

    @Test
    fun savingShowsTheNameAndTheSpaceIsListedWithItsIntention() {
        show()
        openForm("Desk")
        click("Read")
        click(s(R.string.spaces_continue))
        tag()
        assertPolite("Space saved: Desk.")
        rule.onNodeWithText("Desk", useUnmergedTree = true).assertExists()
        rule.onNodeWithText(s(R.string.spaces_linked, "Read"), useUnmergedTree = true).assertExists()
    }

    @Test
    fun aDefectiveTagOffersTryAnotherTag() {
        tagIo.writeResults += listOf(WriteOutcome.WRITE_FAILED, WriteOutcome.WRITE_FAILED)
        show()
        waitFor()
        tag()
        assertPolite("This tag could not be registered. The Space was not saved. Try another tag.")
        click(s(R.string.spaces_action_try_another))
        rule.onNodeWithText(s(R.string.spaces_waiting_title)).assertExists()
    }

    @Test
    fun anIncompatibleTagAndAnAlreadyRegisteredTagHaveTheirOwnMessages() {
        tagIo.existing = ExistingTag.Incompatible
        show()
        waitFor()
        tag()
        assertPolite("This tag cannot be used for a Space.")
        click(s(R.string.spaces_action_close))

        val value = ByteArray(16) { 5 }
        runBlocking { spaces.register("Garden", app.fuga.domain.nfc.NfcTokenCodec().hash(value), null) }
        tagIo.existing = ExistingTag.Fuga(value)
        waitFor("Other")
        tag()
        rule.onNode(hasText("This tag is already registered as a Space. Nothing was written.", substring = true)).assertExists()
        assertEquals(0, tagIo.attempts.size)
    }

    @Test
    fun turningNfcOffWhileWaitingSaysSo() {
        show()
        waitFor()
        rule.runOnUiThread { nfc.flow.value = NfcAvailability.Disabled }
        rule.waitForIdle()
        assertPolite("NFC was turned off. Nothing was written.")
    }

    @Test
    @Config(qualifiers = "es")
    fun spanishTexts() {
        show()
        waitFor("Escritorio")
        rule.onNodeWithText("Esperando la etiqueta NFC").assertExists()
        click(s(R.string.spaces_cancel))
        assertPolite("Registro cancelado. No se escribió nada.")
        rule.onNode(hasText("Reintentar") and hasClickAction()).assertExists()
    }

    @Test
    @Config(qualifiers = "es")
    fun spanishRegisterAndFormTexts() {
        show()
        rule.onNode(hasText("Registrar un Espacio") and hasClickAction()).assertExists()
        openForm()
        rule.onNodeWithText("Nombre del Espacio").assertExists()
        rule.onNodeWithText("Sin Intención").assertExists()
        click("Continuar")
        assertPolite("Escribe un nombre para el Espacio.")
    }
}
