package com.fuga.poc.nfc

import android.app.Activity
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.nfc.NdefMessage
import android.nfc.NdefRecord
import android.nfc.NfcAdapter
import android.nfc.Tag
import android.nfc.tech.MifareUltralight
import android.nfc.tech.Ndef
import android.nfc.tech.NdefFormatable
import android.os.Build
import android.os.Bundle
import android.os.Process
import android.os.SystemClock
import android.util.TypedValue
import android.view.ViewTreeObserver
import android.widget.ScrollView
import android.widget.TextView
import java.util.concurrent.Executors

/**
 * DISPOSABLE PoC-8 probe. Modes are set with `am start ... --es mode X [--es name Y]`; see the report for commands.
 * One-shot modes (REGISTER, REWRITE, WRITE_FOREIGN, CLONE) are armed until the next tag is handled, then go back to READ.
 */
class ProbeActivity : Activity() {
    private lateinit var tv: TextView
    private var adapter: NfcAdapter? = null
    private val io = Executors.newSingleThreadExecutor()
    private var lastResult = "none yet"
    private var nfcState = "unknown"

    private val stateReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            refreshNfcState(true)
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        Store.init(this)
        adapter = NfcAdapter.getDefaultAdapter(this)
        tv = TextView(this).apply {
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 26f)
            setPadding(32, 32, 32, 32)
        }
        val root = ScrollView(this).apply {
            addView(tv)
            @Suppress("DEPRECATION")
            setOnApplyWindowInsetsListener { v, ins ->
                v.setPadding(ins.systemWindowInsetLeft, ins.systemWindowInsetTop, ins.systemWindowInsetRight, ins.systemWindowInsetBottom)
                ins
            }
        }
        setContentView(root)
        Store.log("app_start", "proc_age_ms" to procAge(), "restored" to (savedInstanceState != null))
        val fromHistory = (intent.flags and Intent.FLAG_ACTIVITY_LAUNCHED_FROM_HISTORY) != 0
        if (savedInstanceState == null && !fromHistory) handleIntent(intent, "launch")
        render()
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleIntent(intent, if (intent.getStringExtra("src") == "fd") "foreground_dispatch" else "new_intent")
        render()
    }

    override fun onResume() {
        super.onResume()
        refreshNfcState(true)
        val a = adapter
        if (a != null) {
            try {
                val flags = NfcAdapter.FLAG_READER_NFC_A or NfcAdapter.FLAG_READER_NFC_B or
                    NfcAdapter.FLAG_READER_NFC_F or NfcAdapter.FLAG_READER_NFC_V
                val extras = Bundle().apply { putInt(NfcAdapter.EXTRA_READER_PRESENCE_CHECK_DELAY, 1000) }
                a.enableReaderMode(this, { tag -> onReaderTag(tag) }, flags, extras)
                Store.log("rm_enabled")
            } catch (e: Exception) {
                Store.log("rm_error", "type" to e.javaClass.simpleName)
            }
        }
        val f = IntentFilter(NfcAdapter.ACTION_ADAPTER_STATE_CHANGED)
        if (Build.VERSION.SDK_INT >= 33) registerReceiver(stateReceiver, f, Context.RECEIVER_NOT_EXPORTED)
        else registerReceiver(stateReceiver, f)
        render()
    }

    override fun onPause() {
        try { unregisterReceiver(stateReceiver) } catch (_: Exception) {}
        try {
            adapter?.disableReaderMode(this)
            Store.log("rm_disabled")
        } catch (e: Exception) {
            Store.log("rm_error", "type" to e.javaClass.simpleName)
        }
        super.onPause()
    }

    /** Called on a binder thread by reader mode. Work is handed to [io]; no Activity lifecycle change happens. */
    private fun onReaderTag(tag: Tag) {
        val t0 = SystemClock.elapsedRealtime()
        Store.log(
            "tag_discovered", "source" to "reader_mode", "action" to "none",
            "mime" to "none", "proc_age_ms" to procAge(), "nfc" to nfcState,
        )
        io.execute {
            try {
                processTag(tag, "reader_mode", t0)
            } catch (e: Throwable) {
                Store.log("error", "phase" to "process", "type" to e.javaClass.simpleName)
                show("Error: ${e.javaClass.simpleName}", t0, "error")
            }
        }
    }

    private fun errMsg(e: Exception): String =
        (e.message ?: "").replace(Regex("[\\t\\r\\n]"), " ").take(80)

    private fun procAge() = SystemClock.elapsedRealtime() - Process.getStartElapsedRealtime()

    private fun refreshNfcState(log: Boolean) {
        val a = adapter
        nfcState = when {
            a == null -> "no NFC adapter"
            !a.isEnabled -> "disabled"
            else -> "enabled"
        }
        if (log) Store.log("nfc_state", "state" to nfcState)
        if (::tv.isInitialized) render()
    }

    // ------------------------------------------------------------------ intent handling

    @Suppress("DEPRECATION")
    private fun tagOf(i: Intent): Tag? =
        if (Build.VERSION.SDK_INT >= 33) i.getParcelableExtra(NfcAdapter.EXTRA_TAG, Tag::class.java)
        else i.getParcelableExtra(NfcAdapter.EXTRA_TAG)

    private fun handleIntent(i: Intent, source: String) {
        val t0 = SystemClock.elapsedRealtime()
        val tag = tagOf(i)
        if (tag == null && i.hasExtra("mode")) {
            val mode = (i.getStringExtra("mode") ?: "READ").uppercase()
            val name = Store.clean(i.getStringExtra("name") ?: i.getStringExtra("kind") ?: "")
            i.removeExtra("mode"); i.removeExtra("name"); i.removeExtra("kind")
            applyCommand(mode, name)
            return
        }
        if (tag != null) {
            i.removeExtra(NfcAdapter.EXTRA_TAG)
            Store.log(
                "tag_discovered", "source" to source, "action" to (i.action ?: "none").substringAfterLast('.'),
                "mime" to (i.type ?: "none"), "proc_age_ms" to procAge(), "nfc" to nfcState,
            )
            io.execute {
                try {
                    processTag(tag, source, t0)
                } catch (e: Throwable) {
                    Store.log("error", "phase" to "process", "type" to e.javaClass.simpleName)
                    show("Error: ${e.javaClass.simpleName}", t0, "error")
                }
            }
        }
    }

    private fun applyCommand(mode: String, name: String) {
        Store.log("mode_cmd", "mode" to mode, "name" to name)
        when (mode) {
            "READ", "REGISTER", "REWRITE", "WRITE_FOREIGN", "CLONE" -> {
                Store.mode = mode; Store.arg = name
                lastResult = "mode set: $mode $name".trim()
            }
            "DELETE" -> {
                val had = Store.deleteSpace(name)
                Store.log("space_deleted", "name" to name, "existed" to had)
                lastResult = if (had) "Space removed: $name" else "No such Space: $name"
            }
            "LIST" -> {
                val s = Store.spaces()
                s.forEach { (n, h) -> Store.log("list_space", "name" to n, "hash8" to h.take(8)) }
                lastResult = if (s.isEmpty()) "No Spaces" else s.entries.joinToString("; ") { "${it.key}=${it.value.take(8)}" }
            }
            "RESET" -> {
                Store.clearRegistry(); Store.clearArrivals(); Store.lastToken = null
                Store.mode = "READ"; Store.arg = ""
                Store.log("reset")
                lastResult = "Registry and Arrivals cleared"
            }
            "DUMP" -> {
                Store.log("dump_state", "mode" to Store.mode, "arg" to Store.arg, "nfc" to nfcState,
                    "spaces" to Store.spaces().size, "arrivals" to Store.arrivals().size, "has_last_token" to (Store.lastToken != null))
                Store.spaces().forEach { (n, h) -> Store.log("dump_space", "name" to n, "hash8" to h.take(8)) }
                Store.arrivals().forEach { Store.log("dump_arrival", "entry" to it) }
                lastResult = "dumped to probe.log"
            }
            else -> lastResult = "Unknown mode: $mode"
        }
    }

    // ------------------------------------------------------------------ tag processing (background thread)

    private fun processTag(tag: Tag, source: String, t0: Long) {
        val mode = Store.mode
        val arg = Store.arg
        describe(tag)
        when (mode) {
            "REGISTER", "REWRITE" -> doRegister(tag, mode, arg, t0)
            "WRITE_FOREIGN" -> doForeign(tag, arg, t0)
            "CLONE" -> doClone(tag, t0)
            else -> doRead(tag, t0)
        }
        if (mode != "READ") {
            Store.mode = "READ"; Store.arg = ""
            Store.log("mode_reset", "from" to mode)
        }
    }

    /** Tag facts. The tag id value is never logged, only its length. */
    private fun describe(tag: Tag) {
        val techs = tag.techList.joinToString(",") { it.substringAfterLast('.') }
        val ndef = Ndef.get(tag)
        Store.log(
            "tag_info", "tech" to techs, "id_len" to tag.id.size, "ndef_type" to (ndef?.type ?: "none"),
            "max_size" to (ndef?.maxSize ?: -1), "writable" to (ndef?.isWritable ?: "n/a"),
            "can_read_only" to (try { ndef?.canMakeReadOnly() } catch (_: Exception) { "n/a" } ?: "n/a"),
            "formatable" to (NdefFormatable.get(tag) != null),
        )
    }

    private class ReadOut(val msg: NdefMessage?, val problem: String?, val readMs: Long)

    private fun readMessage(tag: Tag): ReadOut {
        val ndef = Ndef.get(tag)
        if (ndef == null) {
            return ReadOut(null, if (NdefFormatable.get(tag) != null) "unformatted" else "no_ndef", 0)
        }
        val s = SystemClock.elapsedRealtime()
        return try {
            ndef.connect()
            try {
                val m = ndef.ndefMessage
                ReadOut(m, null, SystemClock.elapsedRealtime() - s)
            } finally {
                try { ndef.close() } catch (_: Exception) {}
            }
        } catch (e: Exception) {
            Store.log("error", "phase" to "read", "type" to e.javaClass.simpleName, "ms" to (SystemClock.elapsedRealtime() - s))
            ReadOut(null, "read_error_" + e.javaClass.simpleName, SystemClock.elapsedRealtime() - s)
        }
    }

    /** Returns Pair(value or null, reason). */
    private fun classify(msg: NdefMessage?): Pair<ByteArray?, String> {
        if (msg == null || msg.records.isEmpty()) return null to "empty"
        val recs = msg.records
        if (recs.size == 1 && recs[0].tnf == NdefRecord.TNF_EMPTY) return null to "empty"
        if (recs.size > 1) return null to "multi_record"
        val r = recs[0]
        Codec.parse(msg.toByteArray())?.let { return it to "valid" }
        val type = String(r.type, Charsets.US_ASCII)
        return null to when {
            r.tnf == NdefRecord.TNF_MIME_MEDIA && type == Codec.MIME && r.payload.size != Codec.VALUE_LENGTH -> "wrong_length"
            r.tnf == NdefRecord.TNF_MIME_MEDIA && type == Codec.MIME -> "malformed"
            r.tnf == NdefRecord.TNF_MIME_MEDIA -> "other_mime"
            r.tnf == NdefRecord.TNF_WELL_KNOWN -> "well_known"
            else -> "foreign"
        }
    }

    private fun doRead(tag: Tag, t0: Long) {
        val out = readMessage(tag)
        val (value, reason) = if (out.problem != null) null to out.problem else classify(out.msg)
        val classifyMs = SystemClock.elapsedRealtime() - t0
        if (value == null) {
            Store.log("classify", "result" to "INVALID_FORMAT", "reason" to reason, "read_ms" to out.readMs, "msg_bytes" to (out.msg?.toByteArray()?.size ?: 0), "to_classify_ms" to classifyMs)
            show("This tag has an invalid format", t0, "INVALID_FORMAT")
            return
        }
        Store.lastToken = value
        val hash = Codec.hashHex(value)
        val name = Store.findByHash(hash)
        if (name == null) {
            Store.log("classify", "result" to "UNREGISTERED", "hash8" to hash.take(8), "read_ms" to out.readMs, "to_classify_ms" to classifyMs)
            show("This tag is not registered", t0, "UNREGISTERED")
        } else {
            Store.addArrival(System.currentTimeMillis(), name, hash.take(8))
            Store.log("classify", "result" to "ARRIVAL", "space" to name, "hash8" to hash.take(8), "read_ms" to out.readMs, "to_classify_ms" to classifyMs)
            show("Arrival recorded at $name", t0, "ARRIVAL")
        }
    }

    @Volatile private var attempts = 0

    private class WriteOut(val ok: Boolean, val phase: String, val writeMs: Long, val readMs: Long, val back: NdefMessage?)

    /** Write [msg], then reconnect and read back. Errors are logged by class name only. */
    private fun writeAndReadBack(tag: Tag, msg: NdefMessage): WriteOut {
        val bytes = msg.toByteArray().size
        var phase = "start"
        var writeMs = 0L
        attempts = 0
        var sameBack: NdefMessage? = null
        var sameMs = 0L
        try {
            val ndef = Ndef.get(tag)
            if (ndef != null) {
                phase = "connect"
                ndef.connect()
                try {
                    phase = "check"
                    if (!ndef.isWritable) { Store.log("write", "ok" to false, "reason" to "read_only"); return WriteOut(false, "read_only", 0, 0, null) }
                    if (ndef.maxSize < bytes) { Store.log("write", "ok" to false, "reason" to "too_big", "need" to bytes, "max" to ndef.maxSize); return WriteOut(false, "too_big", 0, 0, null) }
                    phase = "write"
                    val mfuTimeout = try { MifareUltralight.get(tag)?.timeout } catch (_: Exception) { null }
                    Store.log("write_pre", "mfu_timeout" to (mfuTimeout ?: "n/a"), "connected" to ndef.isConnected)
                    val s = SystemClock.elapsedRealtime()
                    attempts = 1
                    try {
                        ndef.writeNdefMessage(msg)
                    } catch (e: java.io.IOException) {
                        Store.log("write_retry", "after_ms" to (SystemClock.elapsedRealtime() - s), "type" to e.javaClass.simpleName, "msg" to errMsg(e))
                        try { ndef.close() } catch (_: Exception) {}
                        ndef.connect()
                        attempts = 2
                        ndef.writeNdefMessage(msg)
                    }
                    writeMs = SystemClock.elapsedRealtime() - s
                    // Read back inside the same open connection, before close.
                    phase = "readback_same"
                    val rs = SystemClock.elapsedRealtime()
                    try {
                        sameBack = ndef.ndefMessage
                    } catch (e: Exception) {
                        Store.log("error", "phase" to "readback_same", "type" to e.javaClass.simpleName)
                    }
                    sameMs = SystemClock.elapsedRealtime() - rs
                } finally {
                    try { ndef.close() } catch (_: Exception) {}
                }
                Store.log("write", "ok" to true, "msg_bytes" to bytes, "max_size" to ndef.maxSize, "write_ms" to writeMs, "attempts" to attempts)
            } else {
                val f = NdefFormatable.get(tag)
                if (f == null) { Store.log("write", "ok" to false, "reason" to "no_ndef_tech"); return WriteOut(false, "no_ndef_tech", 0, 0, null) }
                phase = "format"
                val s = SystemClock.elapsedRealtime()
                f.connect()
                try { f.format(msg) } finally { try { f.close() } catch (_: Exception) {} }
                writeMs = SystemClock.elapsedRealtime() - s
                Store.log("write", "ok" to true, "via" to "format", "msg_bytes" to bytes, "write_ms" to writeMs)
            }
        } catch (e: Exception) {
            Store.log("error", "phase" to phase, "type" to e.javaClass.simpleName, "msg" to errMsg(e), "msg_bytes" to bytes, "attempts" to attempts)
            return WriteOut(false, phase + ":" + e.javaClass.simpleName, writeMs, 0, null)
        }
        val want = msg.toByteArray()
        val sb = sameBack
        if (sb != null && sb.toByteArray().contentEquals(want)) {
            Store.log("readback", "readback_via" to "same_connection", "readback_ms" to sameMs, "match" to true)
            return WriteOut(true, "ok", writeMs, sameMs, sb)
        }
        if (sb != null) Store.log("readback", "readback_via" to "same_connection", "readback_ms" to sameMs, "match" to false)
        // Fallback: raw pages via MifareUltralight, used only for comparison.
        val rs = SystemClock.elapsedRealtime()
        val raw = readRawNdef(tag)
        val rawMs = SystemClock.elapsedRealtime() - rs
        val rawMsg = try { raw?.let { NdefMessage(it) } } catch (_: Exception) { null }
        val rawOk = raw != null && raw.contentEquals(want)
        Store.log("readback", "readback_via" to "raw_mfu", "readback_ms" to rawMs, "raw_ok" to rawOk)
        if (rawOk && rawMsg != null) return WriteOut(true, "ok", writeMs, rawMs, rawMsg)
        // Neither matched (or unavailable): return what we have; callers compare and report the mismatch.
        return WriteOut(true, "ok", writeMs, if (sb != null) sameMs else rawMs, sb ?: rawMsg)
    }

    /** Reads the NDEF TLV message bytes from an Ultralight-family tag, or null. Never logs content. */
    private fun readRawNdef(tag: Tag): ByteArray? {
        val mfu = MifareUltralight.get(tag) ?: return null
        return try {
            mfu.connect()
            val buf = java.io.ByteArrayOutputStream()
            var page = 4
            var need = -1 // total bytes needed from start of buffer (TLV header + message)
            var hdr = 0
            while (page <= 130) {
                buf.write(mfu.readPages(page))
                page += 4
                val b = buf.toByteArray()
                // Skip leading NULL TLVs (0x00) conservatively: expect 0x03 first.
                if (b.isNotEmpty() && b[0] != 0x03.toByte()) return null
                if (need < 0 && b.size >= 2) {
                    val l = b[1].toInt() and 0xFF
                    if (l == 0xFF) {
                        if (b.size >= 4) { hdr = 4; need = 4 + (((b[2].toInt() and 0xFF) shl 8) or (b[3].toInt() and 0xFF)) }
                    } else { hdr = 2; need = 2 + l }
                }
                if (need in 0..b.size) return b.copyOfRange(hdr, need)
            }
            null
        } catch (e: Exception) {
            Store.log("error", "phase" to "raw_mfu", "type" to e.javaClass.simpleName)
            null
        } finally {
            try { mfu.close() } catch (_: Exception) {}
        }
    }

    private fun doRegister(tag: Tag, mode: String, name: String, t0: Long) {
        if (name.isEmpty()) { show("Name missing", t0, "NAME_MISSING"); return }
        val exists = Store.hasSpace(name)
        if (mode == "REGISTER" && exists) { show("A Space named $name already exists", t0, "NAME_EXISTS"); return }
        if (mode == "REWRITE" && !exists) { show("No such Space: $name", t0, "NO_SUCH_SPACE"); return }
        val value = Codec.generate()
        val record = NdefRecord.createMime(Codec.MIME, value)
        val msg = NdefMessage(record)
        val layoutOk = msg.toByteArray().contentEquals(Codec.buildRecord(value))
        val w = writeAndReadBack(tag, msg)
        val backValue = if (w.ok) classify(w.back).first else null
        val match = backValue != null && backValue.contentEquals(value)
        Store.log(mode.lowercase(), "space" to name, "write_ok" to w.ok, "phase" to w.phase, "write_ms" to w.writeMs,
            "attempts" to attempts, "readback_ms" to w.readMs, "readback_match" to match, "layout_matches_codec" to layoutOk, "hash8" to Codec.hashHex(value).take(8))
        if (match) {
            Store.putSpace(name, Codec.hashHex(value))
            show(if (mode == "REGISTER") "Space registered: $name" else "Space updated: $name", t0, mode + "_OK")
        } else {
            show("Write failed (${w.phase}); nothing saved", t0, mode + "_FAILED")
        }
    }

    private fun doForeign(tag: Tag, kind: String, t0: Long) {
        val msg = when (kind.lowercase()) {
            "text" -> NdefMessage(NdefRecord.createTextRecord("en", "fuga test"))
            "othermime" -> NdefMessage(NdefRecord.createMime("application/vnd.fuga.other", "fuga-test-000000".toByteArray(Charsets.US_ASCII)))
            "wronglength" -> NdefMessage(NdefRecord.createMime(Codec.MIME, ByteArray(8) { it.toByte() }))
            "empty" -> NdefMessage(NdefRecord(NdefRecord.TNF_EMPTY, null, null, null))
            else -> { show("Unknown kind: $kind", t0, "BAD_KIND"); return }
        }
        val w = writeAndReadBack(tag, msg)
        val same = w.back?.toByteArray()?.contentEquals(msg.toByteArray()) == true
        Store.log("write_foreign", "kind" to kind, "write_ok" to w.ok, "phase" to w.phase, "write_ms" to w.writeMs,
            "readback_ms" to w.readMs, "readback_same" to same)
        show(if (w.ok) "Foreign tag written: $kind" else "Write failed (${w.phase})", t0, "FOREIGN_" + if (w.ok) "OK" else "FAILED")
    }

    private fun doClone(tag: Tag, t0: Long) {
        val value = Store.lastToken
        if (value == null) { show("No token read yet; read the source tag first", t0, "NO_SOURCE"); return }
        Store.lastToken = null // wiped now: one clone attempt per read
        val msg = NdefMessage(NdefRecord.createMime(Codec.MIME, value))
        val w = writeAndReadBack(tag, msg)
        val back = if (w.ok) classify(w.back).first else null
        val match = back != null && back.contentEquals(value)
        Store.log("clone", "write_ok" to w.ok, "phase" to w.phase, "write_ms" to w.writeMs, "readback_ms" to w.readMs,
            "readback_match" to match, "hash8" to Codec.hashHex(value).take(8))
        show(if (match) "Clone written" else "Clone failed (${w.phase})", t0, if (match) "CLONE_OK" else "CLONE_FAILED")
    }

    // ------------------------------------------------------------------ UI

    /** Show [text] and log the time from intent receipt [t0] to the first draw after setText. */
    private fun show(text: String, t0: Long, result: String) {
        runOnUiThread {
            lastResult = text
            render()
            val vto = tv.viewTreeObserver
            val l = object : ViewTreeObserver.OnDrawListener {
                var done = false
                override fun onDraw() {
                    if (done) return
                    done = true
                    val ms = SystemClock.elapsedRealtime() - t0
                    Store.log("msg_drawn", "result" to result, "tap_to_draw_ms" to ms)
                    tv.post { tv.viewTreeObserver.removeOnDrawListener(this) }
                }
            }
            if (vto.isAlive) vto.addOnDrawListener(l)
            tv.invalidate()
        }
    }

    private fun render() {
        if (!::tv.isInitialized) return
        tv.text = "MODE: ${Store.mode} ${Store.arg}\n\nRESULT: $lastResult\n\nNFC: $nfcState\n\n" +
            "SPACES: ${Store.spaces().size}\nARRIVALS: ${Store.arrivals().size}"
    }
}
