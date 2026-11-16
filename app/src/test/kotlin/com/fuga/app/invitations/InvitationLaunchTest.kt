package com.fuga.app.invitations

import android.content.Context
import android.os.Looper
import androidx.compose.ui.test.junit4.createEmptyComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import app.fuga.domain.invitation.InvitationDraft
import app.fuga.domain.invitation.InvitationNotificationIds
import app.fuga.domain.invitation.SessionKeys
import app.fuga.domain.model.LimitsState
import app.fuga.domain.model.UserResponse
import com.fuga.app.MainActivity
import com.fuga.app.R
import com.fuga.app.core.FugaApplication
import com.fuga.app.data.repo.DecisionCommit
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config

/**
 * A notification tap opens the options screen for its record: from a cold start, with FUGA already open (onNewIntent),
 * never again after a recreation, and never closed under the Person's hands by the reconciliation on resume.
 */
@RunWith(AndroidJUnit4::class)
@Config(application = FugaApplication::class)
class InvitationLaunchTest {
    @get:Rule
    val rule = createEmptyComposeRule()

    private val app: FugaApplication = ApplicationProvider.getApplicationContext()
    private val context: Context = app
    private val container get() = app.container
    private var counter = 0L

    @Before
    fun setUp() {
        runBlocking {
            container.intentions.create("Read ten pages")
            container.intentions.create("Take a walk")
        }
        container.onboarding.leave()
        shadowOf(Looper.getMainLooper()).idle()
    }

    /** A published, unanswered record whose notification is long gone from the (fake) shade. */
    private fun record(offered: Long = 1): Long = runBlocking {
        val start = ++counter * 1_000
        val now = System.currentTimeMillis()
        val draft = InvitationDraft(SessionKeys.of("pkg", start), now - 120_000, "2026-06-01", "pkg", 900, offered, false, start)
        val id = (container.invitationRepository.commitDecision(draft, LimitsState(dailyCount = 1, dailyDateKey = "2026-06-01")) as DecisionCommit.Committed).id
        container.invitationRepository.markPublished(id, InvitationNotificationIds.of(id), now - 60_000)
        id
    }

    /** The notification of [id] is on screen, so the reconciliation that runs on resume leaves the record alone. */
    private fun showNotification(id: Long) {
        val notification = android.app.Notification.Builder(context, AndroidInvitationPublisher.CHANNEL_ID).setSmallIcon(R.drawable.ic_notification).build()
        context.getSystemService(android.app.NotificationManager::class.java).notify(InvitationNotificationIds.of(id), notification)
    }

    private fun launchIntent(id: Long) = InvitationIntents.openOptions(context, id)

    private fun settle(times: Int = 25) {
        repeat(times) {
            shadowOf(Looper.getMainLooper()).idle()
            Thread.sleep(20)
        }
    }

    private fun assertOptionsShown() {
        rule.waitForIdle()
        rule.onNodeWithText(context.getString(R.string.options_message)).assertExists()
        rule.onNodeWithText("Read ten pages").assertExists()
        rule.onNodeWithText(context.getString(R.string.options_not_now)).assertExists()
    }

    @Test
    fun aColdStartFromTheNotificationShowsTheOptionsAndRemovesNothingElse() {
        val id = record()
        val controller = Robolectric.buildActivity(MainActivity::class.java, launchIntent(id)).setup()
        settle()
        assertOptionsShown()
        // The reconciliation that runs on resume did not close the record whose screen is open.
        assertNull(runBlocking { container.invitationRepository.byId(id) }!!.response)
        // The extra is consumed so the intent cannot replay.
        assertFalse(controller.get().intent.hasExtra(InvitationIntents.EXTRA_INVITATION_ID))
        assertNull(container.optionsRequest.value)
    }

    @Test
    fun withFugaAlreadyOpenTheNewIntentOpensTheOptions() {
        val id = record()
        showNotification(id)
        val controller = Robolectric.buildActivity(MainActivity::class.java).setup()
        settle(5)
        assertNull(runBlocking { container.invitationRepository.byId(id) }!!.response) // still pending: its notification is showing
        rule.onNodeWithText(context.getString(R.string.options_message)).assertDoesNotExist()
        controller.newIntent(launchIntent(id))
        settle()
        assertOptionsShown()
        assertTrue(!controller.get().isDestroyed)
        assertNull(container.optionsRequest.value)
    }

    @Test
    fun aRecreationDoesNotReplayTheLaunch() {
        val id = record()
        val controller = Robolectric.buildActivity(MainActivity::class.java, launchIntent(id)).setup()
        settle()
        assertOptionsShown()
        // The Person answers and leaves the screen; then the Activity is recreated.
        container.optionsController.notNow()
        settle()
        controller.recreate()
        settle()
        // Nothing was replayed: no new request, the answer stands, and the restored screen keeps showing its result.
        assertNull(container.optionsRequest.value)
        assertEquals(UserResponse.NOT_NOW, runBlocking { container.invitationRepository.byId(id) }!!.response)
        assertEquals(1, runBlocking { container.limitStateRepository.load() }.consecutiveRejections)
        assertEquals(OptionsUiState.Dismissed(UserResponse.NOT_NOW), container.optionsController.state.value)
    }

    @Test
    fun anIntentWithoutTheExtraOrWithABadIdOpensNothing() {
        Robolectric.buildActivity(MainActivity::class.java, launchIntent(0)).setup()
        settle(8)
        assertEquals(OptionsUiState.Idle, container.optionsController.state.value)
        assertNull(container.optionsRequest.value)
        rule.onNodeWithText(context.getString(R.string.options_message)).assertDoesNotExist()
    }

    @Test
    fun anAlreadyAnsweredRecordShowsTheClosedMessage() {
        val id = record()
        runBlocking { container.responder.respond(id, UserResponse.LATER) }
        Robolectric.buildActivity(MainActivity::class.java, launchIntent(id)).setup()
        settle()
        rule.waitForIdle()
        rule.onNodeWithText(context.getString(R.string.options_closed)).assertExists()
        rule.onNodeWithText(context.getString(R.string.options_not_now)).assertDoesNotExist()
    }

    @Test
    fun aTapDuringTheOnboardingWaitsAndShowsTheOptionsWhenItIsLeft() {
        val id = record()
        container.onboarding.resume()
        shadowOf(Looper.getMainLooper()).idle()
        Robolectric.buildActivity(MainActivity::class.java, launchIntent(id)).setup()
        settle(8)
        assertTrue(container.onboarding.visible.value)
        assertEquals(id, container.optionsRequest.value) // kept, not lost
        container.onboarding.leave()
        settle()
        assertOptionsShown()
    }
}
