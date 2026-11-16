package com.fuga.app.invitations

import app.fuga.domain.model.InvitationContent

/** Result of asking the platform to show an Invitation (7.1, 7.12). */
sealed interface PublishResult {
    /** The notification was handed to the system under [notificationId] (an id FUGA posted, 7.18). */
    data class Published(val notificationId: Int) : PublishResult

    /** Notifications are blocked for FUGA (permission, app toggle or channel). Nothing was posted (7.12). */
    data object NotDeliverable : PublishResult

    /** The attempt failed for another reason. The record stays pending and nothing is retried (DD5, 7.11). */
    data object Failed : PublishResult
}

/**
 * Port between the InvitationCoordinator and the notification system (design "NotificationPublisher"). The coordinator
 * calls it only AFTER the decision was committed (DD5). B2b implements it with NotificationManager; B2a ships only
 * [NoOpInvitationPublisher] and a test fake. [content] holds the Intention text: never log it.
 */
interface InvitationPublisher {
    suspend fun publish(invitationId: Long, content: InvitationContent): PublishResult
}

/**
 * What the app needs from the notification system besides posting: remove the notification of a record and list the ids
 * the system shows (reconciliation, 7.17). Only ids FUGA posted are ever returned for matching (7.18).
 */
interface InvitationNotificationControl {
    fun cancel(recordId: Long)

    /** Ids of the notifications currently shown for FUGA. Ids FUGA did not post may be in it; callers match by record id only. */
    fun activeNotificationIds(): Set<Int>
}

/** Default before the real publisher exists and in tests: nothing is shown, nothing to cancel. */
object NoOpNotificationControl : InvitationNotificationControl {
    override fun cancel(recordId: Long) = Unit
    override fun activeNotificationIds(): Set<Int> = emptySet()
}

/** Default until B2b: posts nothing and reports "not deliverable", so the record is closed as `not_delivered` (no Rejection). */
object NoOpInvitationPublisher : InvitationPublisher {
    override suspend fun publish(invitationId: Long, content: InvitationContent): PublishResult = PublishResult.NotDeliverable
}
