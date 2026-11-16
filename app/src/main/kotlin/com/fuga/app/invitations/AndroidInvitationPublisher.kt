package com.fuga.app.invitations

import android.Manifest
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.content.pm.PackageManager
import android.graphics.drawable.Icon
import android.os.Build
import app.fuga.domain.invitation.InvitationNotificationIds
import app.fuga.domain.model.InvitationContent
import com.fuga.app.R
import kotlinx.coroutines.CancellationException

/**
 * The slice of the notification system the publisher uses. It exists so deliverability can be tested without a device:
 * a test supplies a fake. Nothing here logs.
 */
interface NotificationSystem {
    /** `NotificationManager.areNotificationsEnabled()`: false when the app toggle is off or POST_NOTIFICATIONS is denied (API 33+). */
    fun areNotificationsEnabled(): Boolean

    /** POST_NOTIFICATIONS on API 33+, always true below. */
    fun postPermissionGranted(): Boolean

    /** Importance of the channel as the Person left it, or null when the channel does not exist. */
    fun channelImportance(channelId: String): Int?

    /** Creates the channel, or updates only its name and description if it exists (the Person's settings are kept). */
    fun createChannel(channel: NotificationChannel)

    fun notify(id: Int, notification: Notification)
    fun cancel(id: Int)

    /** Ids of the notifications shown for this app. */
    fun activeIds(): Set<Int>
}

class AndroidNotificationSystem(context: Context) : NotificationSystem {
    private val appContext = context.applicationContext
    private val manager: NotificationManager? get() = appContext.getSystemService(NotificationManager::class.java)

    override fun areNotificationsEnabled(): Boolean = manager?.areNotificationsEnabled() ?: false

    override fun postPermissionGranted(): Boolean =
        Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
            appContext.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED

    override fun channelImportance(channelId: String): Int? = manager?.getNotificationChannel(channelId)?.importance

    override fun createChannel(channel: NotificationChannel) {
        manager?.createNotificationChannel(channel)
    }

    override fun notify(id: Int, notification: Notification) {
        manager?.notify(id, notification)
    }

    override fun cancel(id: Int) {
        manager?.cancel(id)
    }

    override fun activeIds(): Set<Int> = manager?.activeNotifications?.map { it.id }?.toSet() ?: emptySet()
}

/** Why an Invitation can or cannot be shown right now (7.12). Do Not Disturb and missing heads-up are NOT blockers (CL6). */
enum class Deliverability { DELIVERABLE, NOTIFICATIONS_OFF, PERMISSION_DENIED, CHANNEL_OFF, NO_CHANNEL }

/**
 * Posts Invitations (design "NotificationPublisher", 7.1, 7.2, 7.3, 7.11 to 7.14, 7.18). PoC-7 behavior reused:
 * a DEFAULT-importance channel with no sound and no vibration, `BigTextStyle`, `setTimeoutAfter` plus a delete intent, and
 * a deliverability check before `notify()` (a blocked `notify()` is dropped silently, so its outcome is never evidence).
 *
 * - The body is the Template text as it came (already at most 160 code points, cut by the TemplateRenderer).
 * - Lock screen: private, with a generic public version, so the Intention is not readable on a locked screen.
 * - No sound, no vibration, no heads-up request, no `fullScreenIntent`, no overlay, no retry.
 * - The channel is created once; later calls only refresh its localized name and description. If the Person changed it
 *   in Android settings, FUGA keeps their choice (7.2).
 *
 * @param expiryMs `setTimeoutAfter` value. PROVISIONAL, injected by the container (7.11 `[PENDING: PoC-7]`).
 */
class AndroidInvitationPublisher(
    private val context: Context,
    private val system: NotificationSystem,
    private val expiryMs: Long,
) : InvitationPublisher, InvitationNotificationControl {

    init {
        require(expiryMs > 0) { "expiry must be positive" }
    }

    override suspend fun publish(invitationId: Long, content: InvitationContent): PublishResult {
        return try {
            system.createChannel(buildChannel(context))
            when (deliverability()) {
                Deliverability.DELIVERABLE -> {
                    val notificationId = InvitationNotificationIds.of(invitationId)
                    system.notify(notificationId, buildNotification(invitationId, notificationId, content.body))
                    PublishResult.Published(notificationId)
                }
                Deliverability.NO_CHANNEL -> PublishResult.Failed
                else -> PublishResult.NotDeliverable
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            PublishResult.Failed
        }
    }

    /** Checked BEFORE posting: the app toggle and the permission through `areNotificationsEnabled()`, then the channel importance. */
    fun deliverability(): Deliverability {
        if (!system.postPermissionGranted()) return Deliverability.PERMISSION_DENIED
        if (!system.areNotificationsEnabled()) return Deliverability.NOTIFICATIONS_OFF
        val importance = system.channelImportance(CHANNEL_ID) ?: return Deliverability.NO_CHANNEL
        if (importance == NotificationManager.IMPORTANCE_NONE) return Deliverability.CHANNEL_OFF
        return Deliverability.DELIVERABLE
    }

    override fun cancel(recordId: Long) {
        if (recordId <= 0) return
        system.cancel(InvitationNotificationIds.of(recordId))
    }

    /** Only ids in the range FUGA uses for Invitations: the group summary (0) and the service notification (1) never pass. */
    override fun activeNotificationIds(): Set<Int> =
        system.activeIds().filter { it >= InvitationNotificationIds.MIN_ID }.toSet()

    internal fun buildNotification(recordId: Long, notificationId: Int, body: String): Notification {
        val title = context.getString(R.string.invitation_notification_title)
        val public = Notification.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle(title)
            .build()
        return Notification.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle(title)
            .setContentText(body)
            .setStyle(Notification.BigTextStyle().bigText(body))
            .setContentIntent(InvitationIntents.activity(context, notificationId, InvitationIntents.Slot.CONTENT, recordId))
            .setDeleteIntent(
                InvitationIntents.broadcast(context, notificationId, InvitationIntents.Slot.DELETE, InvitationIntents.ACTION_IGNORED, recordId),
            )
            .addAction(
                action(
                    R.string.invitation_action_view,
                    InvitationIntents.activity(context, notificationId, InvitationIntents.Slot.VIEW, recordId),
                ),
            )
            .addAction(
                action(
                    R.string.invitation_action_later,
                    InvitationIntents.broadcast(context, notificationId, InvitationIntents.Slot.LATER, InvitationIntents.ACTION_LATER, recordId),
                ),
            )
            .addAction(
                action(
                    R.string.invitation_action_not_now,
                    InvitationIntents.broadcast(context, notificationId, InvitationIntents.Slot.NOT_NOW, InvitationIntents.ACTION_NOT_NOW, recordId),
                ),
            )
            .setAutoCancel(true)
            .setOnlyAlertOnce(true)
            .setShowWhen(true)
            .setVisibility(Notification.VISIBILITY_PRIVATE)
            .setPublicVersion(public)
            .setTimeoutAfter(expiryMs)
            .build()
    }

    private fun action(label: Int, intent: android.app.PendingIntent): Notification.Action =
        Notification.Action.Builder(Icon.createWithResource(context, R.drawable.ic_notification), context.getString(label), intent).build()

    companion object {
        /** The Invitations channel. The detection service has its own ("detection"). */
        const val CHANNEL_ID = "invitations"

        /**
         * DEFAULT importance, no sound, no vibration, no badge, private on the lock screen. Importance is only a starting
         * value: after the first creation the system keeps the Person's choice (7.2, D17 open).
         */
        fun buildChannel(context: Context): NotificationChannel =
            NotificationChannel(CHANNEL_ID, context.getString(R.string.invitation_channel_name), NotificationManager.IMPORTANCE_DEFAULT).apply {
                description = context.getString(R.string.invitation_channel_description)
                setSound(null, null)
                enableVibration(false)
                setShowBadge(false)
                lockscreenVisibility = Notification.VISIBILITY_PRIVATE
            }
    }
}
