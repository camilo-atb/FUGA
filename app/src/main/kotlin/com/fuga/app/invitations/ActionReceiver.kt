package com.fuga.app.invitations

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import app.fuga.domain.model.UserResponse
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

/** What the receiver needs from the app (manual DI, like `MonitorHost`). Implemented by `AppContainer`. */
interface InvitationHost {
    val responder: InvitationResponder
    val receiverScope: CoroutineScope
}

/** The `Application` hands the receiver its [InvitationHost]. A test application can supply a fake one. */
interface InvitationHostProvider {
    val invitationHost: InvitationHost
}

/**
 * Handles "Later", "Not now" and the delete intent (swipe or expiry) of an Invitation (design "ActionReceiver", 7.9 to
 * 7.11, 14.6). Not exported. One tap, no confirmation, and it does not open the app. The only extra it reads is the
 * record id. The work runs under `goAsync()` so the process lives until it finishes. A failure is swallowed without a log:
 * the record then stays pending and the reconciliation closes it later.
 */
class ActionReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val response = InvitationIntents.responseFor(intent.action) ?: return
        val id = InvitationIntents.recordIdOf(intent) ?: return
        val host = (context.applicationContext as? InvitationHostProvider)?.invitationHost ?: return
        val pending = goAsync()
        host.receiverScope.launch(Dispatchers.IO) {
            try {
                handle(host.responder, id, response)
            } finally {
                pending?.finish()
            }
        }
    }

    internal companion object {
        /** The whole job, testable without a broadcast: one response, first one wins, notification removed. */
        suspend fun handle(responder: InvitationResponder, id: Long, response: UserResponse) {
            try {
                responder.respond(id, response)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                // Nothing written (the transaction rolled back). No log: the Invitation stays pending.
            }
        }
    }
}
