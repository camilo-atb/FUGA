package com.fuga.app.platform.nfc

import android.app.Activity
import android.content.ActivityNotFoundException
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.nfc.NfcAdapter
import android.os.Bundle
import android.provider.Settings
import androidx.core.content.ContextCompat
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import java.lang.ref.WeakReference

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

    /**
     * Receives every tag the reader delivers (F2). Called on a binder thread: the listener must hand the work over.
     * Null removes it. Only registration listens in this increment.
     */
    fun setTagListener(listener: TagListener?) = Unit

    /**
     * Whether a reader is wanted now: an NFC screen (Spaces) is visible. Reader mode is on only while this is true AND
     * an Activity is resumed AND NFC is on; otherwise it is off. Repeating the same value changes nothing.
     */
    fun setReaderWanted(wanted: Boolean) = Unit

    /** The Activity came to the foreground. Held weakly; reader mode may start if it is wanted. */
    fun onActivityResumed(activity: Activity) = Unit

    /** The Activity leaves the foreground. Reader mode is switched off and the reference dropped. */
    fun onActivityPaused(activity: Activity) = Unit
}

/** What to do to reader mode. Pure decision, testable without NFC hardware. */
internal enum class ReaderStep { KEEP, ENABLE, SWITCH, DISABLE }

/**
 * [target] is the Activity reader mode should be on for (null: it should be off). [current] is the Activity it is on
 * for now, [isEnabled] whether it is on. Already on for the same Activity: KEEP (a disable/enable cycle would cut an
 * ongoing tag connection).
 */
internal fun readerStep(target: Any?, current: Any?, isEnabled: Boolean): ReaderStep = when {
    target != null && isEnabled && current === target -> ReaderStep.KEEP
    target != null && isEnabled -> ReaderStep.SWITCH
    target != null -> ReaderStep.ENABLE
    isEnabled -> ReaderStep.DISABLE
    else -> ReaderStep.KEEP
}

/** Receives the adapter state change and only asks for a re-read. Anything but the one action is ignored. */
internal class AdapterStateReceiver(private val onChanged: () -> Unit) : BroadcastReceiver() {
    override fun onReceive(context: Context?, intent: Intent?) {
        if (intent?.action != ACTION) return
        onChanged()
    }

    companion object {
        const val ACTION: String = NfcAdapter.ACTION_ADAPTER_STATE_CHANGED
    }
}

/** Callback for a tag in contact. */
fun interface TagListener {
    fun onTag(tag: TagHandle)
}

class AndroidNfcSpaceManager(context: Context) : NfcSpaceManager {
    private val appContext = context.applicationContext
    private val flow = MutableStateFlow(read())
    override val availability: StateFlow<NfcAvailability> = flow

    private var receiver: BroadcastReceiver? = null

    override fun refresh() {
        flow.value = read()
        // NFC may have been switched on or off: bring the reader in line. A no-op when nothing changed (never a cycle).
        syncReader()
    }

    @Synchronized
    private fun syncReader() = applyReader()

    private fun read(): NfcAvailability {
        val adapter = NfcAdapter.getDefaultAdapter(appContext) ?: return NfcAvailability.NoHardware
        return if (adapter.isEnabled) NfcAvailability.Available else NfcAvailability.Disabled
    }

    override fun openNfcSettings(context: Context): Boolean = openFirst(nfcSettingsCandidates()) { intent ->
        context.startActivity(intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
    }

    /** Follows adapter state changes. The receiver lives only while the app is visible. */
    override fun startObserving() {
        if (receiver != null) return
        val r = AdapterStateReceiver { refresh() }
        val filter = IntentFilter(AdapterStateReceiver.ACTION)
        // Exported on purpose. ACTION_ADAPTER_STATE_CHANGED is a protected broadcast: only the system can send it, so
        // an app cannot forge it, and the receiver only calls refresh() (it reads the real state, trusts nothing from
        // the intent). A not-exported receiver delivers only broadcasts from this app's own uid and the system uid.
        // Hypothesis from the device log of 15 Nov 2026: the NFC service runs in its own process and uid, so a
        // not-exported receiver never got "Enabling NFC" (19:46:16) and the screen updated only at the next onResume.
        // With RECEIVER_EXPORTED the androidx DYNAMIC_RECEIVER_NOT_EXPORTED_PERMISSION guard does not apply: androidx
        // adds that permission only for NOT_EXPORTED registrations (no manifest permission is added here).
        ContextCompat.registerReceiver(appContext, r, filter, ContextCompat.RECEIVER_EXPORTED)
        receiver = r
        refresh()
    }

    override fun stopObserving() {
        receiver?.let { appContext.unregisterReceiver(it) }
        receiver = null
    }

    // ---- reader mode (F2). Never a foreground-dispatch override: PoC-8 showed it breaks writes and leaves the system
    // holding a stale pending intent. Reader mode only, and only while a registration waits.

    @Volatile private var listener: TagListener? = null
    private var wanted = false
    private var resumed: WeakReference<Activity>? = null
    private var enabledFor: WeakReference<Activity>? = null

    private val readerCallback = NfcAdapter.ReaderCallback { tag -> listener?.onTag(AndroidTagHandle(tag)) }

    override fun setTagListener(listener: TagListener?) {
        this.listener = listener
    }

    @Synchronized
    override fun setReaderWanted(wanted: Boolean) {
        this.wanted = wanted
        applyReader()
    }

    @Synchronized
    override fun onActivityResumed(activity: Activity) {
        resumed = WeakReference(activity)
        applyReader()
    }

    @Synchronized
    override fun onActivityPaused(activity: Activity) {
        if (resumed?.get() === activity) resumed = null
        applyReader()
    }

    /** Brings reader mode in line with [wanted], the resumed Activity and the NFC state. Never throws. */
    private fun applyReader() {
        val adapter = NfcAdapter.getDefaultAdapter(appContext)
        val activity = resumed?.get()
        val enable = wanted && activity != null && adapter != null && adapter.isEnabled
        val current = enabledFor?.get()
        when (readerStep(if (enable) activity else null, current, enabledFor != null)) {
            ReaderStep.KEEP -> Unit
            ReaderStep.ENABLE, ReaderStep.SWITCH -> {
                if (adapter == null || activity == null) return
                if (current != null) disable(adapter, current)
                try {
                    val extras = Bundle().apply { putInt(NfcAdapter.EXTRA_READER_PRESENCE_CHECK_DELAY, PRESENCE_CHECK_DELAY_MS) }
                    adapter.enableReaderMode(activity, readerCallback, READER_FLAGS, extras)
                    enabledFor = WeakReference(activity)
                } catch (_: RuntimeException) {
                    enabledFor = null
                }
            }
            ReaderStep.DISABLE -> {
                if (adapter != null && current != null) disable(adapter, current)
                enabledFor = null
            }
        }
    }

    private fun disable(adapter: NfcAdapter, activity: Activity) {
        try {
            adapter.disableReaderMode(activity)
        } catch (_: RuntimeException) {
            // The Activity is already going away; the system drops the reader with it.
        }
    }

    internal companion object {
        /** Flags validated in PoC-8. */
        const val READER_FLAGS: Int = NfcAdapter.FLAG_READER_NFC_A or NfcAdapter.FLAG_READER_NFC_B or
            NfcAdapter.FLAG_READER_NFC_F or NfcAdapter.FLAG_READER_NFC_V
        const val PRESENCE_CHECK_DELAY_MS: Int = 1000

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
