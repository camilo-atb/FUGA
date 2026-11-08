package com.fuga.poc.notif

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.graphics.drawable.Icon
import android.util.Log
import java.io.File

// DISPOSABLE PoC-7 helpers. Only neutral placeholder texts. Logcat gets event names and numeric ids only.
object N7 {
    const val TAG = "N7"
    const val ACT_LATER = "com.fuga.poc.notif.LATER"
    const val ACT_NOTNOW = "com.fuga.poc.notif.NOTNOW"
    const val ACT_DISMISS = "com.fuga.poc.notif.DISMISS"

    val levels = mapOf(
        "min" to NotificationManager.IMPORTANCE_MIN,
        "low" to NotificationManager.IMPORTANCE_LOW,
        "def" to NotificationManager.IMPORTANCE_DEFAULT,
        "high" to NotificationManager.IMPORTANCE_HIGH,
    )

    // 160-character body (positions 1..160), built from neutral words. Ends with the marker END.
    val body160: String = ("Test notification text for the truncation check. " +
        "This neutral body has exactly one hundred sixty characters in total so that " +
        "the collapsed and expanded forms can be compared. ").let {
        val base = it
        (base + "0123456789".repeat(10)).take(157) + "END"
    }

    fun log(ctx: Context, ev: String, detail: String = "") {
        val t = System.currentTimeMillis()
        Log.i(TAG, "$ev $detail")
        synchronized(this) { File(ctx.filesDir, "n7.log").appendText("$t\t$ev\t$detail\n") }
    }

    fun nm(ctx: Context) = ctx.getSystemService(NotificationManager::class.java)

    fun ensureChannels(ctx: Context) {
        val m = nm(ctx)
        for ((k, imp) in levels) {
            val c = NotificationChannel("n7_$k", "Test channel $k", imp)
            c.setSound(null, null)
            c.enableVibration(false)
            c.setShowBadge(false)
            m.createNotificationChannel(c)
        }
        // Positive control: default importance with the platform default sound and vibration.
        val s = NotificationChannel("n7_snd", "Test channel sound", NotificationManager.IMPORTANCE_DEFAULT)
        s.enableVibration(true)
        m.createNotificationChannel(s)
        log(ctx, "channels", "created")
    }

    fun deleteChannels(ctx: Context) {
        val m = nm(ctx)
        m.notificationChannels.forEach { if (it.id.startsWith("n7_")) m.deleteNotificationChannel(it.id) }
        log(ctx, "channels", "deleted")
    }

    fun optionsPi(ctx: Context, id: Int, src: String): PendingIntent {
        val i = Intent(ctx, OptionsActivity::class.java).putExtra("id", id).putExtra("src", src)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
        return PendingIntent.getActivity(ctx, id * 10 + (if (src == "content") 1 else 2), i,
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)
    }

    fun receiverPi(ctx: Context, id: Int, action: String, slot: Int): PendingIntent {
        val i = Intent(action).setComponent(ComponentName(ctx, ActionReceiver::class.java)).putExtra("id", id)
        return PendingIntent.getBroadcast(ctx, id * 10 + slot, i, PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)
    }

    fun post(ctx: Context, ch: String, id: Int, bodyKind: String, big: Boolean, timeoutMs: Long, title: String = "Test notification A") {
        val body = when (bodyKind) {
            "l160" -> body160
            "l200" -> (body160.dropLast(3) + "0123456789".repeat(5)).take(197) + "END"
            else -> "Test notification A body"
        }
        val b = Notification.Builder(ctx, "n7_$ch")
            .setSmallIcon(android.R.drawable.ic_dialog_info)
            .setContentTitle(title)
            .setContentText(body)
            .setContentIntent(optionsPi(ctx, id, "content"))
            .setDeleteIntent(receiverPi(ctx, id, ACT_DISMISS, 3))
            .setAutoCancel(true)
            .addAction(Notification.Action.Builder(Icon.createWithResource(ctx, android.R.drawable.ic_menu_view), "View options", optionsPi(ctx, id, "view")).build())
            .addAction(Notification.Action.Builder(Icon.createWithResource(ctx, android.R.drawable.ic_menu_recent_history), "Later", receiverPi(ctx, id, ACT_LATER, 4)).build())
            .addAction(Notification.Action.Builder(Icon.createWithResource(ctx, android.R.drawable.ic_menu_close_clear_cancel), "Not now", receiverPi(ctx, id, ACT_NOTNOW, 5)).build())
        if (big) b.setStyle(Notification.BigTextStyle().bigText(body))
        if (timeoutMs > 0) b.setTimeoutAfter(timeoutMs)
        val n = b.build()
        val t0 = System.currentTimeMillis()
        nm(ctx).notify(id, n)
        val t1 = System.currentTimeMillis()
        log(ctx, "post", "id=$id ch=$ch len=${body.length} big=$big timeout=$timeoutMs t0=$t0 t1=$t1")
    }

    fun listActive(ctx: Context, label: String) {
        val a = nm(ctx).activeNotifications
        val s = a.joinToString(",") { "${it.id}/${it.notification.channelId}" }
        log(ctx, "active", "label=$label n=${a.size} [$s]")
    }

    fun state(ctx: Context) {
        val m = nm(ctx)
        val ch = m.notificationChannels.filter { it.id.startsWith("n7_") }
            .joinToString(",") { "${it.id}:imp=${it.importance}:snd=${it.sound != null}:vib=${it.shouldVibrate()}" }
        log(ctx, "state", "enabled=${m.areNotificationsEnabled()} filter=${m.currentInterruptionFilter} ch=[$ch]")
    }
}

