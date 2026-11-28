package com.fuga.app.spaces

import android.content.Context
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import app.fuga.domain.nfc.NfcTokenCodec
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

/** The "arrival noted" confirmation on the Spaces screen (9.4, 9.17): polite live region, neutral words, no action, leaves by itself. */
@OptIn(ExperimentalTestApi::class)
@RunWith(AndroidJUnit4::class)
class SpacesArrivalScreenTest {
    @get:Rule
    val rule = createComposeRule()

    private val context: Context = ApplicationProvider.getApplicationContext()
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private val intentions = FakeIntentionRepository(listOf("Read"))
    private val spaces = FakeSpaceRepository(intentions)
    private val nfc = FakeNfcSpaceManager(NfcAvailability.Available)
    private val tagIo = FakeTagIo()
    private val arrivals = FakeArrivalRepository()
    private val codec = NfcTokenCodec()
    private val value = ByteArray(16) { (it + 3).toByte() }
    private lateinit var controller: SpacesController

    @After
    fun tearDown() = scope.cancel()

    private fun show(noticeMs: Long = 60_000) {
        runBlocking { spaces.register("Desk", codec.hash(value), 1) }
        controller = newSpacesController(spaces, intentions, nfc, scope, tagIo, arrivalRepository = arrivals, arrivalNoticeMs = noticeMs)
        rule.setContent { FugaTheme(darkTheme = false) { SpacesScreen(controller) } }
        rule.waitForIdle()
    }

    private fun touch() {
        tagIo.existing = ExistingTag.Fuga(value.copyOf())
        rule.runOnUiThread { nfc.deliver() }
        rule.waitForIdle()
    }

    private fun assertPolite(text: String) = rule.onNodeWithText(text)
        .assert(SemanticsMatcher.expectValue(SemanticsProperties.LiveRegion, LiveRegionMode.Polite))

    @Test
    fun theConfirmationNamesTheSpaceIsPoliteAndSaysOnlyProximity() {
        show()
        touch()
        assertEquals(1, arrivals.recorded.size)
        val text = "Arrival noted: Desk. Only that you were near is recorded."
        assertPolite(text)
        // Nothing to press.
        assertEquals(0, rule.onAllNodes(hasText(context.getString(R.string.spaces_action_close))).fetchSemanticsNodes().size)
    }

    @Test
    @Config(qualifiers = "es")
    fun theConfirmationIsInSpanishToo() {
        show()
        touch()
        assertPolite("Llegada anotada: Desk. Solo se anota que estuviste cerca.")
    }

    @Test
    fun theConfirmationLeavesByItselfAndTheRecordStays() {
        show(noticeMs = 400)
        touch()
        rule.onNodeWithText("Arrival noted: Desk. Only that you were near is recorded.").assertExists()
        rule.waitUntil(timeoutMillis = 5_000) {
            rule.onAllNodes(hasText("Arrival noted", substring = true)).fetchSemanticsNodes().isEmpty()
        }
        assertEquals(1, arrivals.recorded.size)
    }
}
