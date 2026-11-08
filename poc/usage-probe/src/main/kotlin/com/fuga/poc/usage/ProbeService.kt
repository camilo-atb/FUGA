package com.fuga.poc.usage

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.Service
import android.app.usage.UsageEvents
import android.app.usage.UsageStatsManager
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.IBinder
import android.os.SystemClock
import java.io.File
import java.io.FileWriter

/**
 * DISPOSABLE PoC harness (PoC-1 and PoC-2). Driven by `am start-foreground-service -a <action> --e* ...`.
 * Privacy: package names are mapped to coarse labels in memory (OBS, SEC, SELF, SYS, OTHER) and are never
 * written to logcat or to the result files. Raw event logs live in the app-private files dir and are pulled
 * to the git-ignored scratch/ folder for analysis, then deleted.
 */
class ProbeService : Service() {

    companion object {
        const val OBS_PKG = "com.fuga.demofeed"       // Observed_App (demo-feed)
        const val SEC_PKG = "com.android.settings"    // second app (system settings)
        const val CHANNEL = "probe"
        const val ONGOING = 1
        const val PREFS = "probe"
    }

    @Volatile private var pollThread: Thread? = null
    @Volatile private var running = false

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        startFg()
        val i = intent ?: return START_NOT_STICKY
        when (i.action) {
            "poll" -> startPoll(i)
            "stop" -> { stopPoll(); stopForeground(STOP_FOREGROUND_REMOVE); stopSelf() }
            "dump" -> Thread { dump(i) }.start()
            "retention" -> Thread { retention(i) }.start()
            "ping" -> log(i.getStringExtra("out") ?: "ping.tsv", "PING\t${System.currentTimeMillis()}")
        }
        return START_NOT_STICKY
    }

    private fun startFg() {
        val nm = getSystemService(NotificationManager::class.java)
        nm.createNotificationChannel(NotificationChannel(CHANNEL, "probe", NotificationManager.IMPORTANCE_MIN))
        nm.createNotificationChannel(NotificationChannel("test", "test", NotificationManager.IMPORTANCE_LOW))
        val n = Notification.Builder(this, CHANNEL).setSmallIcon(android.R.drawable.ic_menu_info_details)
            .setContentTitle("FUGA probe (PoC)").build()
        startForeground(ONGOING, n, ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE)
    }

    private fun label(pkg: String?): String = when (pkg) {
        OBS_PKG -> "OBS"
        SEC_PKG -> "SEC"
        packageName -> "SELF"
        "android" -> "SYS"
        null -> "NONE"
        else -> "OTHER"
    }

    private fun typeName(t: Int) = when (t) {
        1 -> "ACTIVITY_RESUMED"; 2 -> "ACTIVITY_PAUSED"; 5 -> "CONFIGURATION_CHANGE"; 6 -> "SYSTEM_INTERACTION"
        7 -> "USER_INTERACTION"; 8 -> "SHORTCUT_INVOCATION"; 9 -> "CHOOSER_ACTION"; 10 -> "NOTIFICATION_SEEN"
        11 -> "STANDBY_BUCKET_CHANGED"; 12 -> "NOTIFICATION_INTERRUPTION"; 13 -> "SLICE_PINNED_PRIV"
        14 -> "SLICE_PINNED"; 15 -> "SCREEN_INTERACTIVE"; 16 -> "SCREEN_NON_INTERACTIVE"; 17 -> "KEYGUARD_SHOWN"
        18 -> "KEYGUARD_HIDDEN"; 19 -> "FOREGROUND_SERVICE_START"; 20 -> "FOREGROUND_SERVICE_STOP"
        23 -> "ACTIVITY_STOPPED"; 24 -> "ACTIVITY_DESTROYED"; 25 -> "FLUSH_TO_DISK"; 26 -> "DEVICE_SHUTDOWN"
        27 -> "DEVICE_STARTUP"; 28 -> "USER_UNLOCKED"; 29 -> "USER_STOPPED"; 30 -> "LOCUS_ID_SET"
        31 -> "APP_COMPONENT_USED"
        else -> "TYPE_$t"
    }

    private val lock = Any()
    private fun log(file: String, line: String) {
        synchronized(lock) {
            FileWriter(File(filesDir, file), true).use { it.write(line + "\n") }
        }
    }

    // ---------------- session tracker (D2 targets as parameters) ----------------
    private inner class Tracker(val thresh: Long, val tol: Long, val out: String) {
        var open = false
        var startTs = 0L
        var leaveTs = -1L
        var detected = false

        fun onEvent(ts: Long, type: Int, lab: String, seenAt: Long) {
            when {
                lab == "OBS" && type == 1 -> {
                    if (!open) start(ts, seenAt)
                    else if (leaveTs >= 0 && ts - leaveTs <= tol) leaveTs = -1
                    else if (leaveTs >= 0) { end("TOLERANCE_EXPIRED", leaveTs, seenAt); start(ts, seenAt) }
                }
                lab == "OBS" && type == 2 -> if (open && leaveTs < 0) leaveTs = ts
                type == 16 -> if (open) end("SCREEN_OFF", if (leaveTs >= 0) leaveTs else ts, seenAt)
            }
        }

        fun start(ts: Long, seenAt: Long) {
            open = true; startTs = ts; leaveTs = -1; detected = false
            log(out, "S\tSTART\t$ts\tseenAt=$seenAt")
        }

        fun end(reason: String, endTs: Long, decidedAt: Long) {
            log(out, "S\tEND\t$endTs\t$reason\tdecidedAt=$decidedAt\tdurMs=${endTs - startTs}")
            open = false; leaveTs = -1; detected = false
        }

        fun tick(now: Long, notify: Boolean) {
            if (open && leaveTs >= 0 && now - leaveTs > tol) end("TOLERANCE_EXPIRED", leaveTs, now)
            if (open && !detected && leaveTs < 0 && now - startTs >= thresh) {
                detected = true
                val metAt = startTs + thresh
                val det = System.currentTimeMillis()
                var pub = -1L
                if (notify) {
                    val n = Notification.Builder(this@ProbeService, "test").setSmallIcon(android.R.drawable.ic_menu_info_details)
                        .setContentTitle("probe test").build()
                    getSystemService(NotificationManager::class.java).notify(2, n)
                    pub = System.currentTimeMillis()
                }
                log(out, "D\tDETECT\tstart=$startTs\tmetAt=$metAt\tdetectedAt=$det\tlatencyMs=${det - metAt}\tnotifyReturnedAt=$pub")
            }
        }
    }

    // ---------------- poll (PoC-1 resume tests and PoC-2 latency) ----------------
    private fun startPoll(i: Intent) {
        if (running) return
        val interval = i.getLongExtra("interval", 1000)
        val thresh = i.getLongExtra("thresh", 15000)
        val tol = i.getLongExtra("tol", 30000)
        val out = i.getStringExtra("out") ?: "poll.tsv"
        val resume = i.getBooleanExtra("resume", false)
        val notify = i.getBooleanExtra("notify", false)
        val usm = getSystemService(Context.USAGE_STATS_SERVICE) as UsageStatsManager
        val prefs = getSharedPreferences(PREFS, MODE_PRIVATE)
        running = true
        val t = Thread {
            val tracker = Tracker(thresh, tol, out)
            val runStart = System.currentTimeMillis()
            var cursor = if (resume) prefs.getLong("cursor", runStart) else runStart
            val startCursor = cursor
            val seen = HashSet<String>()
            log(out, "H\tPOLL_START\twall=$runStart\tintervalMs=$interval\tthreshMs=$thresh\ttolMs=$tol\tresume=$resume\tcursor=$cursor\tgapMs=${runStart - cursor}")
            var polled = 0
            var ticks = 0
            val base = SystemClock.elapsedRealtime()
            var k = 0L
            while (running) {
                val sched = base + k * interval
                val wait = sched - SystemClock.elapsedRealtime()
                if (wait > 0) try { Thread.sleep(wait) } catch (_: InterruptedException) { break }
                val lateMs = SystemClock.elapsedRealtime() - sched
                val now = System.currentTimeMillis()
                val q0 = SystemClock.elapsedRealtimeNanos()
                val ue = usm.queryEvents(cursor, now)
                val ev = UsageEvents.Event()
                var n = 0
                var raw = 0
                while (ue.hasNextEvent()) {
                    ue.getNextEvent(ev)
                    raw++
                    val key = "${ev.timeStamp}|${ev.eventType}|${label(ev.packageName)}"
                    if (ev.timeStamp == cursor && key in seen) continue
                    // boundary duplicate = event at or before the cursor loaded from the previous run
                    val boundaryDup = resume && ev.timeStamp <= startCursor
                    if (ev.timeStamp > cursor) { cursor = ev.timeStamp; seen.clear() }
                    seen.add(key)
                    n++; polled++
                    val lab = label(ev.packageName)
                    log(out, "E\t${ev.timeStamp}\t${typeName(ev.eventType)}\t$lab\tseenAt=$now\tlagMs=${now - ev.timeStamp}\tdupBoundary=${if (boundaryDup) 1 else 0}")
                    tracker.onEvent(ev.timeStamp, ev.eventType, lab, now)
                }
                val qMs = (SystemClock.elapsedRealtimeNanos() - q0) / 1_000_000.0
                prefs.edit().putLong("cursor", cursor).apply()
                tracker.tick(now, notify)
                ticks++
                log(out, "T\t$now\tqueryMs=${"%.1f".format(qMs)}\tnew=$n\traw=$raw\tlateMs=$lateMs")
                k++
                // skip missed slots instead of bursting
                val nowE = SystemClock.elapsedRealtime()
                if (base + k * interval < nowE) k = (nowE - base) / interval + 1
            }
            // reconcile: full re-query of the run window, counted in memory only
            val end = System.currentTimeMillis()
            var again = 0
            val ue = usm.queryEvents(runStart, end)
            val e2 = UsageEvents.Event()
            while (ue.hasNextEvent()) { ue.getNextEvent(e2); again++ }
            log(out, "H\tPOLL_STOP\twall=$end\tticks=$ticks\tpolledEvents=$polled\trequeryEvents=$again")
            running = false
        }
        pollThread = t
        t.start()
    }

    private fun stopPoll() {
        running = false
        pollThread?.interrupt()
        pollThread?.join(5000)
        pollThread = null
    }

    // ---------------- dump of a window (PoC-1 raw events, labels only) ----------------
    private fun dump(i: Intent) {
        val out = i.getStringExtra("out") ?: "dump.tsv"
        val now = System.currentTimeMillis()
        val from = i.getLongExtra("from", now - 600_000)
        val to = i.getLongExtra("to", 0).let { if (it <= 0) now else it }
        val usm = getSystemService(Context.USAGE_STATS_SERVICE) as UsageStatsManager
        val q0 = SystemClock.elapsedRealtimeNanos()
        val ue = usm.queryEvents(from, to)
        val ev = UsageEvents.Event()
        var n = 0
        val lines = StringBuilder()
        while (ue.hasNextEvent()) {
            ue.getNextEvent(ev)
            n++
            lines.append("E\t${ev.timeStamp}\t${typeName(ev.eventType)}\t${label(ev.packageName)}\n")
        }
        val qMs = (SystemClock.elapsedRealtimeNanos() - q0) / 1_000_000.0
        log(out, "H\tDUMP\tfrom=$from\tto=$to\tcalledAt=$now\tevents=$n\tqueryAndIterateMs=${"%.1f".format(qMs)}")
        synchronized(lock) { FileWriter(File(filesDir, out), true).use { it.write(lines.toString()) } }
    }

    // ---------------- retention depth (H11): counts and oldest timestamps only ----------------
    private fun retention(i: Intent) {
        val out = i.getStringExtra("out") ?: "retention.tsv"
        val usm = getSystemService(Context.USAGE_STATS_SERVICE) as UsageStatsManager
        val now = System.currentTimeMillis()
        val day = 86_400_000L
        val windows = listOf(1L, 2, 3, 4, 5, 6, 7, 8, 9, 10, 14, 21, 28, 60, 120, 365)
        for (d in windows) {
            probeWindow(usm, out, "days=$d", now - d * day, now, now)
        }
        probeWindow(usm, out, "from_epoch0", 0L, now, now)
        // old-only window: events strictly older than 7 days
        probeWindow(usm, out, "older_than_7d_only", 0L, now - 7 * day, now)
        probeWindow(usm, out, "older_than_10d_only", 0L, now - 10 * day, now)
    }

    private fun probeWindow(usm: UsageStatsManager, out: String, name: String, from: Long, to: Long, now: Long) {
        val q0 = SystemClock.elapsedRealtimeNanos()
        val ue = usm.queryEvents(from, to)
        val ev = UsageEvents.Event()
        var n = 0
        var oldest = Long.MAX_VALUE
        var newest = 0L
        val typeCounts = HashMap<Int, Int>()
        while (ue.hasNextEvent()) {
            ue.getNextEvent(ev)
            n++
            if (ev.timeStamp < oldest) oldest = ev.timeStamp
            if (ev.timeStamp > newest) newest = ev.timeStamp
            typeCounts.merge(ev.eventType, 1, Int::plus)
        }
        val qMs = (SystemClock.elapsedRealtimeNanos() - q0) / 1_000_000.0
        val tc = typeCounts.entries.sortedBy { it.key }.joinToString(",") { "${typeName(it.key)}=${it.value}" }
        log(out, "R\t$name\twindowFrom=$from\twindowTo=$to\tevents=$n\toldest=${if (n == 0) -1 else oldest}\tnewest=${if (n == 0) -1 else newest}\toldestAgeHours=${if (n == 0) -1 else "%.2f".format((now - oldest) / 3_600_000.0)}\tqueryMs=${"%.1f".format(qMs)}\ttypes=$tc")
    }

    override fun onDestroy() {
        running = false
        super.onDestroy()
    }
}
