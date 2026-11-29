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

    /** Importance, sound and vibration of a channel as it is now (the Person may have changed them), or null when it does not exist. */
    fun channelSettings(channelId: String): ChannelSettings? =
        channelImportance(channelId)?.let { ChannelSettings(it, sound = null, vibrates = false) }

    /** Creates the channel, or updates only its name and description if it exists (the Person's settings are kept). */
    fun createChannel(channel: NotificationChannel)

    fun notify(id: Int, notification: Notification)
    fun cancel(id: Int)

    /** Ids of the notifications shown for this app. */
    fun activeIds(): Set<Int>
}

/** What FUGA reads from a channel to respect the Person's choices when it migrates (D17). No names or content. */
data class ChannelSettings(val importance: Int, val sound: android.net.Uri?, val vibrates: Boolean)

class AndroidNotificationSystem(context: Context) : NotificationSystem {
    private val appContext = context.applicationContext
    private val manager: NotificationManager? get() = appContext.getSystemService(NotificationManager::class.java)

    override fun areNotificationsEnabled(): Boolean = manager?.areNotificationsEnabled() ?: false

    override fun postPermissionGranted(): Boolean =
        Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
            appContext.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED

    override fun channelImportance(channelId: String): Int? = manager?.getNotificationChannel(channelId)?.importance

    override fun channelSettings(channelId: String): ChannelSettings? =
        manager?.getNotificationChannel(channelId)?.let { ChannelSettings(it.importance, it.sound, it.shouldVibrate()) }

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
 * a HIGH-importance channel (D17 option B, so the Invitation can peek in) with no sound and no vibration, `BigTextStyle`, `setTimeoutAfter` plus a delete intent, and
 * a deliverability check before `notify()` (a blocked `notify()` is dropped silently, so its outcome is never evidence).
 *
 * - The body is the Template text as it came (already at most 160 code points, cut by the TemplateRenderer).
 * - Lock screen: private, with a generic public version, so the Intention is not readable on a locked screen.
 * - No sound, no vibration, no `fullScreenIntent`, no overlay, no retry.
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
            ensureChannel()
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

    /**
     * Creates the v2 channel once and keeps the Person's choices from the old one (D17 option B, 29 Nov 2026). Android never
     * raises the importance of an existing channel, so HIGH needs a new id. The first creation decides the settings:
     * - old channel missing, or untouched (DEFAULT, no sound, no vibration): HIGH, no sound, no vibration;
     * - old channel blocked (NONE): the new one is created blocked too, so nothing the Person turned off turns back on;
     * - old channel changed by hand (other importance, a sound or vibration): the new one copies those settings.
     * Later calls find the new channel and only refresh its name and description (idempotent). The old channel is never
     * deleted: only its label is refreshed to say it is the old one, and its settings stay as the Person left them.
     */
    fun ensureChannel() {
        val legacy = system.channelSettings(LEGACY_CHANNEL_ID)
        if (system.channelImportance(CHANNEL_ID) == null) {
            system.createChannel(buildChannel(context, legacy))
        } else {
            system.createChannel(buildChannel(context, null))
        }
        if (legacy != null) system.createChannel(buildLegacyChannel(context, legacy.importance))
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

    @Suppress("DEPRECATION")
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
            .setCategory(Notification.CATEGORY_RECOMMENDATION) // not CATEGORY_REMINDER: reminders can pass Do Not Disturb
            .setPriority(Notification.PRIORITY_HIGH) // ignored from API 26 (the channel decides); kept for builder coherence
            .setShowWhen(true)
            .setVisibility(Notification.VISIBILITY_PRIVATE)
            .setPublicVersion(public)
            .setTimeoutAfter(expiryMs)
            .build()
    }

    private fun action(label: Int, intent: android.app.PendingIntent): Notification.Action =
        Notification.Action.Builder(Icon.createWithResource(context, R.drawable.ic_notification), context.getString(label), intent).build()

    companion object {
        /** The Invitations channel (D17 option B). The detection service has its own ("detection"). */
        const val CHANNEL_ID = "invitations_v2"

        /** The channel of builds up to 28 Nov 2026 (DEFAULT importance). It is no longer used and is never deleted. */
        const val LEGACY_CHANNEL_ID = "invitations"

        /**
         * HIGH importance (so the Invitation can peek in), no sound, no vibration, no lights, no badge, private on the lock
         * screen. HIGH is only the starting value: after the first creation the system keeps the Person's choice (7.2).
         * When the old channel was changed by hand, [legacy] carries its settings and they win over the defaults above.
         */
        fun buildChannel(context: Context, legacy: ChannelSettings?): NotificationChannel {
            val untouched = legacy == null ||
                (legacy.importance == NotificationManager.IMPORTANCE_DEFAULT && legacy.sound == null && !legacy.vibrates)
            val importance = if (untouched) NotificationManager.IMPORTANCE_HIGH else legacy!!.importance
            return NotificationChannel(CHANNEL_ID, context.getString(R.string.invitation_channel_name), importance).apply {
                description = context.getString(R.string.invitation_channel_description)
                if (!untouched && legacy!!.sound != null) setSound(legacy.sound, null) else setSound(null, null)
                enableVibration(!untouched && legacy!!.vibrates)
                enableLights(false)
                setShowBadge(false)
                lockscreenVisibility = Notification.VISIBILITY_PRIVATE
            }
        }

        /** Same id as the old channel: Android only refreshes the name and description, never the Person's settings. */
        fun buildLegacyChannel(context: Context, currentImportance: Int): NotificationChannel =
            NotificationChannel(LEGACY_CHANNEL_ID, context.getString(R.string.invitation_channel_legacy_name), currentImportance).apply {
                description = context.getString(R.string.invitation_channel_legacy_description)
            }
    }
}
