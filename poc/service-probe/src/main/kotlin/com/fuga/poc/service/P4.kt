package com.fuga.poc.service

import android.app.ActivityManager
import android.app.AlarmManager
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.app.usage.UsageEvents
import android.app.usage.UsageStatsManager
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.os.PowerManager
import android.os.Process
import android.os.SystemClock
import android.util.Log
import java.io.File
import java.io.FileWriter
import java.io.RandomAccessFile

/**
 * DISPOSABLE PoC-4 harness. Privacy: logcat gets numeric counters only. Result files live in the app-private
 * files dir (life.tsv, hb.tsv, poll.tsv, status.tsv, exit.tsv) and are pulled to the git-ignored scratch/ folder.
 * The only other package the probe knows is the observed demo app, mapped to a boolean in memory.
 */
object P4 {
    const val OBS_PKG = "com.fuga.demofeed"
    const val CHANNEL = "p4svc"
    const val ACT_CHANNEL = "p4act"
    const val SVC_ID = 41
    const val ACT_ID = 42
    const val PREFS = "p4"
    private val lock = Any()

    fun log(ctx: Context, file: String, line: String) {
        synchronized(lock) {
            FileWriter(File(ctx.filesDir, file), true).use { it.write(line + "\n") }
        }
    }

    fun stamp(): String =
        "${SystemClock.elapsedRealtime()}\t${SystemClock.uptimeMillis()}\t${System.currentTimeMillis()}"

    fun sticky(ctx: Context): Boolean = ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getBoolean("sticky", true)

    /** Try to start the foreground service; record success or the exception class. Returns true on success. */
    fun startService(ctx: Context, src: String, sticky: Boolean?): Boolean {
        val i = Intent(ctx, MonitorProbeService::class.java).putExtra("src", src)
        if (sticky != null) i.putExtra("sticky", sticky)
        return try {
            ctx.startForegroundService(i)
            log(ctx, "life.tsv", "CALL_START_OK\t${stamp()}\tsrc=$src\tpid=${Process.myPid()}")
            true
        } catch (t: Throwable) {
            log(ctx, "life.tsv", "CALL_START_FAIL\t${stamp()}\tsrc=$src\tex=${t.javaClass.simpleName}")
            false
        }
    }

    fun ensureChannels(ctx: Context) {
        val nm = ctx.getSystemService(NotificationManager::class.java)
        nm.createNotificationChannel(NotificationChannel(CHANNEL, "service", NotificationManager.IMPORTANCE_MIN))
        nm.createNotificationChannel(NotificationChannel(ACT_CHANNEL, "actions", NotificationManager.IMPORTANCE_LOW))
    }

    fun status(ctx: Context) {
        val now = SystemClock.elapsedRealtime()
        var hbAge = -1L
        var hbWall = -1L
        try {
            val f = File(ctx.filesDir, "hb.tsv")
            if (f.exists() && f.length() > 0) {
                RandomAccessFile(f, "r").use { r ->
                    val len = r.length()
                    val take = minOf(len, 200L).toInt()
                    val buf = ByteArray(take)
                    r.seek(len - take); r.readFully(buf)
                    val lines = String(buf).trim().split("\n")
                    val p = lines.last().split("\t")
                    if (p.size >= 5 && p[0] == "H") { hbAge = now - p[2].toLong(); hbWall = p[4].toLong() }
                }
            }
        } catch (_: Throwable) {}
        val am = ctx.getSystemService(ActivityManager::class.java)
        @Suppress("DEPRECATION")
        val running = am.getRunningServices(200).any { it.service.className.endsWith("MonitorProbeService") }
        val nm = ctx.getSystemService(NotificationManager::class.java)
        val notif = nm.activeNotifications.any { it.id == SVC_ID }
        val pm = ctx.getSystemService(PowerManager::class.java)
        log(ctx, "status.tsv",
            "STATUS\t${stamp()}\thbAgeMs=$hbAge\trunningServices=$running\tnotifActive=$notif\t" +
                "instanceAlive=${MonitorProbeService.alive}\tbattExempt=${pm.isIgnoringBatteryOptimizations(ctx.packageName)}\t" +
                "idle=${pm.isDeviceIdleMode}\tlightIdle=${pm.isDeviceLightIdleMode}\tsaver=${pm.isPowerSaveMode}\tpid=${Process.myPid()}")
    }

    fun exitInfo(ctx: Context) {
        val am = ctx.getSystemService(ActivityManager::class.java)
        val list = am.getHistoricalProcessExitReasons(ctx.packageName, 0, 30)
        log(ctx, "exit.tsv", "XH\t${stamp()}\tcount=${list.size}")
        for (e in list) {
            log(ctx, "exit.tsv", "X\tts=${e.timestamp}\treason=${e.reason}\tstatus=${e.status}\timportance=${e.importance}\tpid=${e.pid}\tdesc=${(e.description ?: "").replace('\t', ' ')}")
        }
    }
}

class MonitorProbeService : Service() {
    companion object {
        @Volatile var alive = false
    }

    @Volatile private var running = false
    private var hbThread: Thread? = null
    private var pollThread: Thread? = null

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        alive = true
        P4.log(this, "life.tsv", "CREATE\t${P4.stamp()}\tpid=${Process.myPid()}\tsticky=${P4.sticky(this)}")
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        val prefs = getSharedPreferences(P4.PREFS, MODE_PRIVATE)
        if (intent != null && intent.hasExtra("sticky")) prefs.edit().putBoolean("sticky", intent.getBooleanExtra("sticky", true)).apply()
        val src = intent?.getStringExtra("src") ?: "NULL_INTENT"
        P4.log(this, "life.tsv", "START_CMD\t${P4.stamp()}\tsrc=$src\tflags=$flags\tstartId=$startId\tnullIntent=${intent == null}\tpid=${Process.myPid()}")
        if (intent?.getStringExtra("src") == "stop") {
            stopSelf(); return START_NOT_STICKY
        }
        P4.ensureChannels(this)
        val n = Notification.Builder(this, P4.CHANNEL)
            .setSmallIcon(android.R.drawable.ic_menu_info_details)
            .setContentTitle("Service probe")
            .setContentText("Running")
            .setOngoing(true)
            .build()
        try {
            startForeground(P4.SVC_ID, n, ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE)
            P4.log(this, "life.tsv", "FG_OK\t${P4.stamp()}")
        } catch (t: Throwable) {
            P4.log(this, "life.tsv", "FG_FAIL\t${P4.stamp()}\tex=${t.javaClass.simpleName}")
        }
        startThreads()
        return if (P4.sticky(this)) START_STICKY else START_NOT_STICKY
    }

    private fun startThreads() {
        if (running) return
        running = true
        val ctx = this
        var hbSeq = 0L
        var pollSeq = 0L
        hbThread = Thread {
            val w = FileWriter(File(filesDir, "hb.tsv"), true)
            val base = SystemClock.elapsedRealtime()
            var k = 0L
            try {
                while (running) {
                    val sched = base + k * 1000
                    val wait = sched - SystemClock.elapsedRealtime()
                    if (wait > 0) try { Thread.sleep(wait) } catch (_: InterruptedException) { break }
                    val late = SystemClock.elapsedRealtime() - sched
                    hbSeq++
                    w.write("H\t$hbSeq\t${P4.stamp()}\t$late\n"); w.flush()
                    if (hbSeq % 60 == 0L) Log.i("P4", "hb=$hbSeq poll=$pollSeq")
                    k++
                    val nowE = SystemClock.elapsedRealtime()
                    if (base + k * 1000 < nowE) k = (nowE - base) / 1000 + 1
                }
            } finally { try { w.close() } catch (_: Throwable) {} }
        }.also { it.name = "p4-hb"; it.start() }
        pollThread = Thread {
            val usm = getSystemService(Context.USAGE_STATS_SERVICE) as UsageStatsManager
            var cursor = System.currentTimeMillis()
            val base = SystemClock.elapsedRealtime()
            var k = 0L
            val ev = UsageEvents.Event()
            while (running) {
                val sched = base + k * 10_000
                val wait = sched - SystemClock.elapsedRealtime()
                if (wait > 0) try { Thread.sleep(wait) } catch (_: InterruptedException) { break }
                val late = SystemClock.elapsedRealtime() - sched
                val now = System.currentTimeMillis()
                val q0 = SystemClock.elapsedRealtimeNanos()
                var total = 0
                var obs = 0
                try {
                    val ue = usm.queryEvents(cursor, now)
                    while (ue.hasNextEvent()) {
                        ue.getNextEvent(ev); total++
                        if (ev.packageName == P4.OBS_PKG) obs++
                    }
                    cursor = now
                } catch (t: Throwable) {
                    P4.log(ctx, "life.tsv", "POLL_FAIL\t${P4.stamp()}\tex=${t.javaClass.simpleName}")
                }
                val qMs = (SystemClock.elapsedRealtimeNanos() - q0) / 1_000_000.0
                pollSeq++
                P4.log(ctx, "poll.tsv", "P\t$pollSeq\t${P4.stamp()}\t$late\tqueryMs=${"%.1f".format(qMs)}\ttotal=$total\tobs=$obs")
                k++
                val nowE = SystemClock.elapsedRealtime()
                if (base + k * 10_000 < nowE) k = (nowE - base) / 10_000 + 1
            }
        }.also { it.name = "p4-poll"; it.start() }
    }

    override fun onTimeout(startId: Int, fgsType: Int) {
        P4.log(this, "life.tsv", "ON_TIMEOUT\t${P4.stamp()}\tstartId=$startId\ttype=$fgsType")
        super.onTimeout(startId, fgsType)
    }

    override fun onTaskRemoved(rootIntent: Intent?) {
        P4.log(this, "life.tsv", "TASK_REMOVED\t${P4.stamp()}")
        super.onTaskRemoved(rootIntent)
    }

    override fun onDestroy() {
        running = false
        alive = false
        hbThread?.interrupt(); pollThread?.interrupt()
        P4.log(this, "life.tsv", "DESTROY\t${P4.stamp()}\tpid=${Process.myPid()}")
        super.onDestroy()
    }
}

class CtlReceiver : BroadcastReceiver() {
    override fun onReceive(ctx: Context, intent: Intent) {
        val cmd = intent.getStringExtra("cmd") ?: return
        val src = intent.getStringExtra("src") ?: "ctl"
        P4.log(ctx, "life.tsv", "CTL\t${P4.stamp()}\tcmd=$cmd\tsrc=$src\tpid=${Process.myPid()}")
        when (cmd) {
            "start" -> P4.startService(ctx, src, if (intent.hasExtra("sticky")) intent.getBooleanExtra("sticky", true) else null)
            "stop" -> {
                val r = ctx.stopService(Intent(ctx, MonitorProbeService::class.java))
                P4.log(ctx, "life.tsv", "STOP_CALL\t${P4.stamp()}\tresult=$r")
            }
            "status" -> P4.status(ctx)
            "exitinfo" -> P4.exitInfo(ctx)
            "alarm" -> {
                val secs = intent.getLongExtra("secs", 30)
                val am = ctx.getSystemService(AlarmManager::class.java)
                val pi = PendingIntent.getBroadcast(ctx, 7,
                    Intent(ctx, CtlReceiver::class.java).putExtra("cmd", "start").putExtra("src", "alarm"),
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
                am.set(AlarmManager.ELAPSED_REALTIME_WAKEUP, SystemClock.elapsedRealtime() + secs * 1000, pi)
                P4.log(ctx, "life.tsv", "ALARM_SET\t${P4.stamp()}\tsecs=$secs")
            }
            "postaction" -> {
                P4.ensureChannels(ctx)
                val svc = PendingIntent.getForegroundService(ctx, 1,
                    Intent(ctx, MonitorProbeService::class.java).putExtra("src", "notif_action_fgs_pi"),
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
                val bc = PendingIntent.getBroadcast(ctx, 2,
                    Intent(ctx, CtlReceiver::class.java).putExtra("cmd", "start").putExtra("src", "notif_action_broadcast"),
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
                val n = Notification.Builder(ctx, P4.ACT_CHANNEL)
                    .setSmallIcon(android.R.drawable.ic_menu_info_details)
                    .setContentTitle("Service probe actions")
                    .setContentText("Restart options")
                    .addAction(Notification.Action.Builder(null, "Restart A", svc).build())
                    .addAction(Notification.Action.Builder(null, "Restart B", bc).build())
                    .build()
                ctx.getSystemService(NotificationManager::class.java).notify(P4.ACT_ID, n)
            }
            "crash" -> Handler(Looper.getMainLooper()).post { throw RuntimeException("p4 simulated crash") }
            "selfkill" -> Process.killProcess(Process.myPid())
            "clearlogs" -> {
                for (f in listOf("life.tsv", "hb.tsv", "poll.tsv", "status.tsv", "exit.tsv")) File(ctx.filesDir, f).delete()
            }
            "mark" -> P4.log(ctx, "life.tsv", "MARK\t${P4.stamp()}\t${intent.getStringExtra("text") ?: ""}")
        }
    }
}

class BootReceiver : BroadcastReceiver() {
    override fun onReceive(ctx: Context, intent: Intent) {
        P4.log(ctx, "boot.tsv", "BOOT\t${P4.stamp()}\taction=${intent.action}\tpid=${Process.myPid()}")
        val ok = P4.startService(ctx, "boot", null)
        P4.log(ctx, "boot.tsv", "BOOT_START\t${P4.stamp()}\tok=$ok")
    }
}
