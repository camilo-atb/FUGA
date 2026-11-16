package com.fuga.app.invitations

import app.fuga.domain.invitation.Reconciliation
import app.fuga.domain.limits.LimitsPolicy
import app.fuga.domain.model.Clock
import app.fuga.domain.model.LimitsSettings
import app.fuga.domain.model.UserResponse
import com.fuga.app.data.repo.InvitationRepository
import com.fuga.app.data.repo.ResponseCommit
import kotlinx.coroutines.CancellationException

/**
 * Where every response to an Invitation ends (design "InvitationCoordinator.onResponse", "reconcilePending"). The
 * notification actions, the delete intent, the options screen and the reconciliation all call it.
 *
 * One response = ONE Room transaction: the record gets its response and the LimitState its new value together
 * ([InvitationRepository.respond]); only the first response of a record is kept. The limit changes come from
 * [LimitsPolicy.onResponse] (Later = Pause 60 min, no Rejection; Not now and ignored = Rejection; accepted resets the
 * counter; closed_no_intention and not_delivered change nothing). Afterwards the notification is removed.
 *
 * Nothing here logs: ids, texts and package names stay out of every message.
 */
class InvitationResponder(
    private val invitations: InvitationRepository,
    private val clock: Clock,
    private val notifications: InvitationNotificationControl,
    private val settings: () -> LimitsSettings = { LimitsSettings() },
    private val limits: LimitsPolicy = LimitsPolicy(),
    private val graceMs: Long = RECONCILE_GRACE_MS,
) {
    /**
     * Stores [response] for record [id]. A storage error is thrown and nothing was written; the notification then stays.
     * The notification of the record is removed whatever the outcome of the write (a closed record needs none).
     */
    suspend fun respond(id: Long, response: UserResponse, chosenIntentionId: Long? = null): ResponseCommit {
        val now = clock.nowWallMs()
        val zone = clock.zone()
        val result = invitations.respond(id, response, chosenIntentionId, now) { state ->
            limits.onResponse(state, response, now, zone, settings())
        }
        notifications.cancel(id)
        return result
    }

    /**
     * Closes as "ignored" every published Invitation with no response whose notification is no longer shown (7.17): a
     * force-stop, a cleared notification or an expiry whose callback never arrived. Ids FUGA did not post (the group
     * summary, the service) are never matched. Records in [protectedRecordIds] (their options screen is open) and
     * records still showing their notification are never touched. A record never published (an orphan, DD5) stays as it is.
     * Returns how many records were closed. A failure on one record does not stop the others.
     */
    suspend fun reconcilePending(protectedRecordIds: Set<Long> = emptySet()): Int {
        val rows = invitations.pendingPublished()
        if (rows.isEmpty()) return 0
        val ids = Reconciliation.toIgnore(
            rows = rows,
            activeNotificationIds = notifications.activeNotificationIds(),
            nowMs = clock.nowWallMs(),
            graceMs = graceMs,
            protectedRecordIds = protectedRecordIds,
        )
        var closed = 0
        for (id in ids) {
            try {
                if (respond(id, UserResponse.IGNORED) == ResponseCommit.Applied) closed++
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                // Left pending; the next reconciliation tries again.
            }
        }
        return closed
    }

    companion object {
        /**
         * PROVISIONAL (design: `[PENDING: implementation]`): a published row younger than this is not reconciled, because
         * the post is asynchronous and `getActiveNotifications()` may not list it yet.
         */
        const val RECONCILE_GRACE_MS = 10_000L
    }
}
