package com.fuga.poc.nfc

import android.content.Context
import android.os.SystemClock
import android.util.Log
import java.io.File

/**
 * App-private storage of the probe: registry (name -> SHA-256 hex only), Arrivals, current mode, and probe.log.
 * The token value is never stored or logged. Logs carry at most the first 8 hex chars of a hash.
 */
object Store {
    private const val TAG = "NfcProbe"
    private lateinit var appContext: Context
    private lateinit var logFile: File
    private val lock = Any()

    /** Token last read in READ mode, in memory only, wiped by the next CLONE attempt. Never persisted or logged. */
    @Volatile
    var lastToken: ByteArray? = null

    fun init(context: Context) {
        appContext = context.applicationContext
        logFile = File(appContext.filesDir, "probe.log")
    }

    private val reg get() = appContext.getSharedPreferences("registry", Context.MODE_PRIVATE)
    private val st get() = appContext.getSharedPreferences("state", Context.MODE_PRIVATE)

    // ---- mode ----
    var mode: String
        get() = st.getString("mode", "READ") ?: "READ"
        set(v) = st.edit().putString("mode", v).apply()
    var arg: String
        get() = st.getString("arg", "") ?: ""
        set(v) = st.edit().putString("arg", v).apply()

    // ---- registry ----
    fun spaces(): Map<String, String> = reg.all.mapValues { it.value as String }.toSortedMap()
    fun hasSpace(name: String) = reg.contains(name)
    fun putSpace(name: String, hashHex: String) = reg.edit().putString(name, hashHex).apply()
    fun deleteSpace(name: String): Boolean {
        val had = reg.contains(name)
        reg.edit().remove(name).apply()
        return had
    }
    fun findByHash(hashHex: String): String? = spaces().entries.firstOrNull { it.value == hashHex }?.key
    fun clearRegistry() = reg.edit().clear().apply()

    // ---- arrivals: "epochMs|name|hash8" lines ----
    fun addArrival(epochMs: Long, name: String, hash8: String) {
        val list = arrivals().toMutableList()
        list.add("$epochMs|$name|$hash8")
        st.edit().putString("arrivals", list.takeLast(200).joinToString("\n")).apply()
    }
    fun arrivals(): List<String> = (st.getString("arrivals", "") ?: "").split("\n").filter { it.isNotEmpty() }
    fun clearArrivals() = st.edit().remove("arrivals").apply()

    // ---- log ----
    fun clean(s: String) = s.replace(Regex("[\\t\\r\\n|=]"), "_").trim().take(40)

    fun log(event: String, vararg kv: Pair<String, Any?>) {
        val line = buildString {
            append(System.currentTimeMillis()).append('\t')
            append(SystemClock.elapsedRealtime()).append('\t')
            append(event)
            for ((k, v) in kv) append('\t').append(k).append('=').append(v.toString().replace(Regex("[\\t\\r\\n]"), " "))
        }
        synchronized(lock) { logFile.appendText(line + "\n") }
        val nums = kv.filter { it.second is Number }.joinToString(" ") { "${it.first}=${it.second}" }
        Log.i(TAG, "$event $nums".trim())
    }
}
