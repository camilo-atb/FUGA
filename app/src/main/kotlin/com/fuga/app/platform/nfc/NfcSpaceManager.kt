package com.fuga.app.platform.nfc

import android.content.ActivityNotFoundException
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.nfc.NfcAdapter
import android.provider.Settings
import androidx.core.content.ContextCompat
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

/** What this phone can do with NFC right now (9.4). It says nothing about tags. */
enum class NfcAvailability { NoHardware, Disabled, Available }

/**
 * NFC platform adapter (design "NfcSpaceManager", R9). Increment F1 has only the availability and the way to the system
 * NFC settings. Registration (F2), the reader and the Arrival read come later and add members here; nothing reads or
 * writes a tag yet.
 */
interface NfcSpaceManager {
    /** Last known state. Never "available" unless the system said so. */
    val availability: StateFlow<NfcAvailability>

    /** Re-reads the system state. Called when the app returns to the foreground. */
    fun refresh()

    /** Opens the system NFC settings. Returns false when no settings screen could be opened. */
    fun openNfcSettings(context: Context): Boolean

    /** Starts following NFC state changes while the app is visible. Idempotent. */
    fun startObserving() = Unit

    /** Stops following NFC state changes. Idempotent. */
    fun stopObserving() = Unit
}

class AndroidNfcSpaceManager(context: Context) : NfcSpaceManager {
    private val appContext = context.applicationContext
    private val flow = MutableStateFlow(read())
    override val availability: StateFlow<NfcAvailability> = flow

    private var receiver: BroadcastReceiver? = null

    override fun refresh() {
        flow.value = read()
    }

    private fun read(): NfcAvailability {
        val adapter = NfcAdapter.getDefaultAdapter(appContext) ?: return NfcAvailability.NoHardware
        return if (adapter.isEnabled) NfcAvailability.Available else NfcAvailability.Disabled
    }

    override fun openNfcSettings(context: Context): Boolean = openFirst(nfcSettingsCandidates()) { intent ->
        context.startActivity(intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
    }

    /** The adapter state change is a system broadcast; the receiver is not exported and lives only while visible. */
    override fun startObserving() {
        if (receiver != null) return
        val r = object : BroadcastReceiver() {
            override fun onReceive(context: Context?, intent: Intent?) {
                refresh()
            }
        }
        val filter = IntentFilter(NfcAdapter.ACTION_ADAPTER_STATE_CHANGED)
        // Not exported on every API level. The androidx.core library manifest declares its own
        // DYNAMIC_RECEIVER_NOT_EXPORTED_PERMISSION (signature, this app only) with or without this call.
        ContextCompat.registerReceiver(appContext, r, filter, ContextCompat.RECEIVER_NOT_EXPORTED)
        receiver = r
        refresh()
    }

    override fun stopObserving() {
        receiver?.let { appContext.unregisterReceiver(it) }
        receiver = null
    }

    internal companion object {
        /** The NFC screen first, the general wireless settings if no activity handles it. */
        fun nfcSettingsCandidates(): List<Intent> = listOf(
            Intent(Settings.ACTION_NFC_SETTINGS),
            Intent(Settings.ACTION_WIRELESS_SETTINGS),
        )

        /** Starts the first candidate that opens. False if none does (the caller says so). */
        fun openFirst(candidates: List<Intent>, start: (Intent) -> Unit): Boolean {
            for (intent in candidates) {
                try {
                    start(intent)
                    return true
                } catch (_: ActivityNotFoundException) {
                    // try the next candidate
                } catch (_: SecurityException) {
                    // a manufacturer screen that refuses: try the next candidate
                }
            }
            return false
        }
    }
}
