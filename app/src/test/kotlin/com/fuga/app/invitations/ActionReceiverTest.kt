package com.fuga.app.invitations

import android.content.Context
import android.content.Intent
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import app.fuga.domain.invitation.InvitationDraft
import app.fuga.domain.invitation.InvitationNotificationIds
import app.fuga.domain.invitation.SessionKeys
import app.fuga.domain.model.LimitsState
import app.fuga.domain.model.UserResponse
import com.fuga.app.core.FugaApplication
import com.fuga.app.data.repo.DecisionCommit
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.fail
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

/** The real receiver, reached the way the system reaches it: an explicit broadcast carrying the record id. */
@RunWith(AndroidJUnit4::class)
@Config(application = FugaApplication::class)
class ActionReceiverTest {
    private val app: FugaApplication = ApplicationProvider.getApplicationContext()
    private val context: Context = app
    private val container get() = app.container
    private var counter = 0L

    private fun record(): Long = runBlocking {
        val start = ++counter * 1_000
        val now = System.currentTimeMillis()
        val draft = InvitationDraft(SessionKeys.of("pkg", start), now - 120_000, "2026-06-01", "pkg", 900, 1, false, start)
        val id = (container.invitationRepository.commitDecision(draft, LimitsState(dailyCount = 1, dailyDateKey = "2026-06-01")) as DecisionCommit.Committed).id
        container.invitationRepository.markPublished(id, InvitationNotificationIds.of(id), now - 60_000)
        id
    }

    private fun send(action: String?, id: Long?) {
        val intent = Intent(action).setClass(context, ActionReceiver::class.java)
        if (id != null) intent.putExtra(InvitationIntents.EXTRA_INVITATION_ID, id)
        ActionReceiver().onReceive(context, intent)
    }

    private fun awaitResponse(id: Long): UserResponse {
        val end = System.currentTimeMillis() + 5_000
        while (System.currentTimeMillis() < end) {
            runBlocking { container.invitationRepository.byId(id) }?.response?.let { return it }
            Thread.sleep(20)
        }
        fail("no response stored")
        error("unreachable")
    }

    @Test
    fun laterStoresLaterAndTheSixtyMinutePause() {
        val id = record()
        send(InvitationIntents.ACTION_LATER, id)
        assertEquals(UserResponse.LATER, awaitResponse(id))
        val state = runBlocking { container.invitationRepository.byId(id) }!!
        assertEquals(state.respondedAtMs!! + 60 * 60_000L, runBlocking { container.limitStateRepository.load() }.pausedUntilMs)
        assertEquals(0, runBlocking { container.limitStateRepository.load() }.consecutiveRejections)
    }

    @Test
    fun notNowAndTheDeleteIntentStoreTheirResponses() {
        val a = record()
        val b = record() // both exist before any answer: recording a decision rewrites the limit state
        send(InvitationIntents.ACTION_NOT_NOW, a)
        assertEquals(UserResponse.NOT_NOW, awaitResponse(a))
        send(InvitationIntents.ACTION_IGNORED, b)
        assertEquals(UserResponse.IGNORED, awaitResponse(b))
        assertEquals(2, runBlocking { container.limitStateRepository.load().consecutiveRejections })
    }

    @Test
    fun aSecondBroadcastForTheSameRecordChangesNothing() {
        val id = record()
        send(InvitationIntents.ACTION_NOT_NOW, id)
        assertEquals(UserResponse.NOT_NOW, awaitResponse(id))
        send(InvitationIntents.ACTION_LATER, id)
        send(InvitationIntents.ACTION_IGNORED, id)
        Thread.sleep(300)
        assertEquals(UserResponse.NOT_NOW, runBlocking { container.invitationRepository.byId(id) }!!.response)
        assertEquals(1, runBlocking { container.limitStateRepository.load().consecutiveRejections })
        assertNull(runBlocking { container.limitStateRepository.load().pausedUntilMs })
    }

    @Test
    fun anUnknownActionOrAMissingIdDoesNothingAndDoesNotCrash() {
        val id = record()
        send("com.example.OTHER", id)
        send(null, id)
        send(InvitationIntents.ACTION_LATER, null)
        send(InvitationIntents.ACTION_LATER, -5)
        Thread.sleep(300)
        assertNull(runBlocking { container.invitationRepository.byId(id) }!!.response)
    }
}
