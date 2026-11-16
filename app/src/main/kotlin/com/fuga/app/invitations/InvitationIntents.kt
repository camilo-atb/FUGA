package com.fuga.app.invitations

import android.app.PendingIntent
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import app.fuga.domain.model.UserResponse
import com.fuga.app.MainActivity

/**
 * The intents of an Invitation notification. Every one carries the record id and nothing else: no Intention text, no app
 * id, no name (13.5). PendingIntents are explicit and immutable, with a request code unique per record and slot.
 */
object InvitationIntents {
    const val ACTION_LATER = "com.fuga.app.action.INVITATION_LATER"
    const val ACTION_NOT_NOW = "com.fuga.app.action.INVITATION_NOT_NOW"

    /** Fired by the delete intent: a swipe and the expiry both end here (PoC-7), both mean "ignored" (7.11). */
    const val ACTION_IGNORED = "com.fuga.app.action.INVITATION_IGNORED"

    /** The only extra of every intent. */
    const val EXTRA_INVITATION_ID = "com.fuga.app.extra.INVITATION_ID"

    /** Slots inside one record: part of the request code. */
    enum class Slot { CONTENT, VIEW, LATER, NOT_NOW, DELETE }

    /** The response a receiver action stands for, or null for an unknown action. */
    fun responseFor(action: String?): UserResponse? = when (action) {
        ACTION_LATER -> UserResponse.LATER
        ACTION_NOT_NOW -> UserResponse.NOT_NOW
        ACTION_IGNORED -> UserResponse.IGNORED
        else -> null
    }

    /** Unique per record and slot. The notification id is below 100 001 000, so `id * 8 + slot` fits an Int. */
    fun requestCode(notificationId: Int, slot: Slot): Int = notificationId * 8 + slot.ordinal

    /** Intent that opens the options screen for [recordId] (content tap and "View options"). */
    fun openOptions(context: Context, recordId: Long): Intent =
        Intent(context, MainActivity::class.java)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP)
            .putExtra(EXTRA_INVITATION_ID, recordId)

    /** The record id of a launch intent, or null. A missing or non-positive id means "not an Invitation launch". */
    fun recordIdOf(intent: Intent?): Long? =
        intent?.takeIf { it.hasExtra(EXTRA_INVITATION_ID) }?.getLongExtra(EXTRA_INVITATION_ID, -1L)?.takeIf { it > 0 }

    private fun receiverIntent(context: Context, action: String, recordId: Long): Intent =
        Intent(action).setComponent(ComponentName(context, ActionReceiver::class.java)).putExtra(EXTRA_INVITATION_ID, recordId)

    fun activity(context: Context, notificationId: Int, slot: Slot, recordId: Long): PendingIntent =
        PendingIntent.getActivity(
            context,
            requestCode(notificationId, slot),
            openOptions(context, recordId),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )

    fun broadcast(context: Context, notificationId: Int, slot: Slot, action: String, recordId: Long): PendingIntent =
        PendingIntent.getBroadcast(
            context,
            requestCode(notificationId, slot),
            receiverIntent(context, action, recordId),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )
}
