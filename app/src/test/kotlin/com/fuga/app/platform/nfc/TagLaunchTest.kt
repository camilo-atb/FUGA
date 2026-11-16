package com.fuga.app.platform.nfc

import android.content.Context
import android.content.Intent
import android.nfc.NdefMessage
import android.nfc.NfcAdapter
import android.os.Looper
import android.os.Parcelable
import androidx.compose.ui.test.junit4.createEmptyComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import app.fuga.domain.nfc.NfcTokenCodec
import com.fuga.app.MainActivity
import com.fuga.app.R
import com.fuga.app.core.FugaApplication
import com.fuga.app.core.navigation.Destination
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.android.controller.ActivityController

/**
 * MainActivity opened or reached by a tag (NDEF_DISCOVERED, 9.13): the message is classified with the same pure function
 * as a read on the Spaces screen, the Spaces screen opens and shows the result, nothing is written, and a recreation does
 * not replay the tag.
 */
@RunWith(AndroidJUnit4::class)
@Config(application = FugaApplication::class)
class TagLaunchTest {
    @get:Rule
    val rule = createEmptyComposeRule()

    private val app: FugaApplication = ApplicationProvider.getApplicationContext()
    private val context: Context = app
    private val container get() = app.container
    private val codec = NfcTokenCodec()
    private val value = ByteArray(16) { (it + 5).toByte() }
    private val foreign = byteArrayOf(0xD1.toByte(), 0x01, 0x03, 0x54, 0x02, 0x65, 0x6E)

    @Before
    fun setUp() {
        runBlocking { container.spaces.register("Desk", codec.hash(value), null) }
        container.onboarding.leave()
        shadowOf(Looper.getMainLooper()).idle()
    }

    private fun tagIntent(message: ByteArray): Intent =
        Intent(NfcAdapter.ACTION_NDEF_DISCOVERED).setClass(context, MainActivity::class.java)
            .putExtra(NfcAdapter.EXTRA_NDEF_MESSAGES, arrayOf<Parcelable>(NdefMessage(message)))

    private fun waitForResult() {
        repeat(100) {
            shadowOf(Looper.getMainLooper()).idle()
            if (container.spacesController.state.value.readResult != null) return
            Thread.sleep(50)
        }
    }

    private fun assertSpacesScreenShows(text: String) {
        rule.waitForIdle()
        rule.onNodeWithText(context.getString(R.string.spaces_list_heading)).assertExists()
        rule.onNodeWithText(text).assertExists()
    }

    @Test
    fun aStoredSpaceTagOpensTheSpacesScreenWithTheRecognizedResult() {
        Robolectric.buildActivity(MainActivity::class.java, tagIntent(codec.buildRecord(value))).setup()
        waitForResult()
        assertEquals(R.string.spaces_read_recognized, container.spacesController.state.value.readResult!!.resId)
        assertSpacesScreenShows("This tag is your Space: Desk.")
        assertTrue(runBlocking { container.spaces.findByHash(codec.hash(value)) } != null)
    }

    @Test
    fun aForeignMessageShowsInvalidFormatAndChangesNothing() {
        Robolectric.buildActivity(MainActivity::class.java, tagIntent(foreign)).setup()
        waitForResult()
        assertEquals(R.string.spaces_read_invalid, container.spacesController.state.value.readResult!!.resId)
        assertSpacesScreenShows("This is not a FUGA Space tag.")
    }

    @Test
    fun aTagThatArrivesWhileTheAppIsOpenGoesToOnNewIntent() {
        val controller: ActivityController<MainActivity> = Robolectric.buildActivity(MainActivity::class.java).setup()
        assertNull(container.spacesController.state.value.readResult)
        controller.newIntent(tagIntent(codec.buildRecord(value)))
        waitForResult()
        assertEquals(R.string.spaces_read_recognized, container.spacesController.state.value.readResult!!.resId)
        assertSpacesScreenShows("This tag is your Space: Desk.")
        // A second instance is never needed: the same Activity is still the one in front.
        assertTrue(!controller.get().isDestroyed)
    }

    @Test
    fun theActionIsClearedAfterHandlingAndARecreationDoesNotReplayIt() {
        val controller = Robolectric.buildActivity(MainActivity::class.java, tagIntent(codec.buildRecord(value))).setup()
        waitForResult()
        assertEquals(null, controller.get().intent.action.takeIf { it == NfcAdapter.ACTION_NDEF_DISCOVERED })
        container.spacesController.dismissReadResult()
        controller.recreate()
        repeat(10) {
            shadowOf(Looper.getMainLooper()).idle()
            Thread.sleep(20)
        }
        assertNull(container.spacesController.state.value.readResult)
    }

    @Test
    fun anIntentOfAnotherActionIsIgnored() {
        Robolectric.buildActivity(MainActivity::class.java, Intent(Intent.ACTION_MAIN).setClass(context, MainActivity::class.java)).setup()
        repeat(5) {
            shadowOf(Looper.getMainLooper()).idle()
            Thread.sleep(20)
        }
        assertNull(container.spacesController.state.value.readResult)
    }

    private fun settle() {
        repeat(10) {
            shadowOf(Looper.getMainLooper()).idle()
            Thread.sleep(20)
        }
    }

    @Test
    fun aTagOnANewIntentWhileFugaIsOnIntentionsGoesToSpacesWithTheCard() {
        val controller = Robolectric.buildActivity(MainActivity::class.java).setup()
        container.requestNavigation(Destination.Intentions)
        settle()
        rule.waitForIdle()
        rule.onNodeWithText(context.getString(R.string.spaces_list_heading)).assertDoesNotExist()
        controller.newIntent(tagIntent(codec.buildRecord(value)))
        waitForResult()
        assertSpacesScreenShows("This tag is your Space: Desk.")
        assertTrue(!controller.get().isDestroyed)
    }

    @Test
    fun aSecondInstanceCreatedWhileTheOldOneIsDestroyedStillEndsOnSpacesWithTheCard() {
        // The field sequence: the old instance is paused, the new one is created with the tag, then the old one is destroyed.
        val old = Robolectric.buildActivity(MainActivity::class.java).setup()
        container.requestNavigation(Destination.Spaces)
        settle()
        old.pause()
        val fresh = Robolectric.buildActivity(MainActivity::class.java, tagIntent(codec.buildRecord(value))).setup()
        old.stop().destroy()
        waitForResult()
        settle()
        assertEquals(R.string.spaces_read_recognized, container.spacesController.state.value.readResult!!.resId)
        assertSpacesScreenShows("This tag is your Space: Desk.")
        assertTrue(!fresh.get().isDestroyed)
    }

    @Test
    fun aStaleInstanceStillStartedButNotResumedDoesNotConsumeTheRequest() {
        val old = Robolectric.buildActivity(MainActivity::class.java).setup()
        old.pause()
        container.onTagLaunched(codec.buildRecord(value))
        settle()
        // Not resumed: the request stays for the instance that will be.
        assertEquals(Destination.Spaces, container.navigationRequest.value)
        old.resume()
        settle()
        rule.waitForIdle()
        assertNull(container.navigationRequest.value)
    }

    @Test
    fun aTagDuringTheOnboardingIsKeptAndShownOnSpacesWhenTheOnboardingIsLeft() {
        container.onboarding.resume()
        shadowOf(Looper.getMainLooper()).idle()
        assertTrue(container.onboarding.visible.value)
        Robolectric.buildActivity(MainActivity::class.java, tagIntent(codec.buildRecord(value))).setup()
        waitForResult()
        // The onboarding is not interrupted and nothing navigates.
        assertTrue(container.onboarding.visible.value)
        assertNull(container.navigationRequest.value)
        assertEquals(R.string.spaces_read_recognized, container.spacesController.state.value.readResult!!.resId)
        container.onboarding.leave()
        settle()
        assertSpacesScreenShows("This tag is your Space: Desk.")
        assertEquals(1, runBlocking { container.spaces.observeAll().first() }.size)
    }

    @Test
    fun theLatestOfTwoTagsReadDuringTheOnboardingWins() {
        container.onboarding.resume()
        shadowOf(Looper.getMainLooper()).idle()
        container.onTagLaunched(foreign)
        container.onTagLaunched(codec.buildRecord(value))
        waitForResult()
        settle()
        assertNull(container.navigationRequest.value)
        assertEquals(R.string.spaces_read_recognized, container.spacesController.state.value.readResult!!.resId)
        container.onboarding.leave()
        settle()
        assertEquals(Destination.Spaces, container.navigationRequest.value)
    }
}
