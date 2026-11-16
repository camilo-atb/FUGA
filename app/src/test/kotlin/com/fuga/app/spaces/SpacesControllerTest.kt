package com.fuga.app.spaces

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import app.fuga.domain.spaces.SpaceRejection
import com.fuga.app.R
import com.fuga.app.intentions.FakeIntentionRepository
import com.fuga.app.platform.nfc.NfcAvailability
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.cancel
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class SpacesControllerTest {
    private val context: Context = ApplicationProvider.getApplicationContext()
    private val scope = CoroutineScope(Dispatchers.Unconfined)
    private val intentions = FakeIntentionRepository(listOf("Read"))
    private val spaces = FakeSpaceRepository(intentions)
    private val nfc = FakeNfcSpaceManager(NfcAvailability.Disabled)
    private val controller = newSpacesController(spaces, intentions, nfc, scope)

    @After
    fun tearDown() = scope.cancel()

    @Test
    fun loadRefreshesNfcAndBuildsRowsWithTheLinkedIntentionText() {
        runBlocking {
            spaces.register("Desk", fakeHash(1), 1)
            spaces.register("Garden", fakeHash(2), null)
        }
        controller.load()
        assertEquals(1, nfc.refreshCount)
        assertEquals(NfcAvailability.Disabled, controller.state.value.nfc)
        val ready = controller.state.value.load as SpacesLoad.Ready
        assertEquals(listOf("Desk" to "Read", "Garden" to null), ready.spaces.map { it.name to it.intentionText })
    }

    @Test
    fun theNfcStateFollowsTheAdapter() {
        controller.load()
        nfc.flow.value = NfcAvailability.Available
        assertEquals(NfcAvailability.Available, controller.state.value.nfc)
    }

    @Test
    fun nfcTurnedOnWhileTheSpacesScreenIsVisibleUpdatesTheStateWithoutAReaderCycle() {
        controller.load()
        controller.onScreenShown()
        assertEquals(NfcAvailability.Disabled, controller.state.value.nfc)
        assertTrue(nfc.readerWanted)
        val before = nfc.readerHistory.toList()
        nfc.flow.value = NfcAvailability.Available
        assertEquals(NfcAvailability.Available, controller.state.value.nfc)
        // The availability change adds no reader wish call: no disable/enable cycle.
        assertEquals(before, nfc.readerHistory)
        assertTrue(nfc.readerWanted)
    }

    @Test
    fun aStorageReadErrorIsFailedAndLoadRetries() {
        spaces.failReads = true
        controller.load()
        assertEquals(SpacesLoad.Failed, controller.state.value.load)
        spaces.failReads = false
        controller.load()
        assertTrue(controller.state.value.load is SpacesLoad.Ready)
    }

    @Test
    fun openingTheSettingsReportsWhenNoScreenCouldBeOpened() {
        controller.openNfcSettings(context)
        assertEquals(1, nfc.settingsOpened)
        assertFalse(controller.state.value.settingsNotOpened)
        nfc.settingsCanOpen = false
        controller.openNfcSettings(context)
        assertTrue(controller.state.value.settingsNotOpened)
        controller.clearNotice()
        assertFalse(controller.state.value.settingsNotOpened)
    }

    @Test
    fun limitReachedMapsToTheLimitMessageWithTheMaximum() {
        val message = spaceRejectionMessage(SpaceRejection.LimitReached(5))!!
        assertEquals(R.string.spaces_limit_reached, message.resId)
        assertEquals(
            "You already have 5 Spaces, the maximum. Delete one to register another.",
            context.getString(message.resId, *message.args.toTypedArray()),
        )
        assertEquals(null, spaceRejectionMessage(SpaceRejection.NotFound))
    }

    @Test
    fun theRowDoesNotRevealTheNameInItsText() {
        assertFalse("Secret" in SpaceRow(1, "Secret", "Read").toString())
    }
}
