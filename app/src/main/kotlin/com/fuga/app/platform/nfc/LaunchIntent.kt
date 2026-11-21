package com.fuga.app.platform.nfc

import android.content.Intent
import android.nfc.NdefMessage
import android.nfc.NfcAdapter
import android.nfc.Tag
import android.nfc.tech.Ndef
import android.os.Build
import android.os.Parcelable

/** True for the intent the system sends when a tag with a FUGA record is scanned while FUGA is not reading (9.13). */
fun isTagLaunch(intent: Intent?): Boolean = intent?.action == NfcAdapter.ACTION_NDEF_DISCOVERED

/**
 * True when the system re-delivers an old launch intent: the task was brought back from the recents list
 * (FLAG_ACTIVITY_LAUNCHED_FROM_HISTORY). That is not a new touch, so it never records an Arrival (B3: one Arrival per touch).
 */
fun isReplayedFromHistory(intent: Intent?): Boolean =
    intent != null && (intent.flags and Intent.FLAG_ACTIVITY_LAUNCHED_FROM_HISTORY) != 0

/**
 * The bytes of the first NDEF message of a launch intent, or null when none came (the caller then classifies it as an
 * incomplete read). EXTRA_NDEF_MESSAGES first; the message the system cached on EXTRA_TAG as a fallback. The bytes are
 * handed to the pure classification and never logged or stored.
 */
fun ndefMessageOf(intent: Intent): ByteArray? {
    val raw: Array<out Parcelable>? = try {
        @Suppress("DEPRECATION")
        intent.getParcelableArrayExtra(NfcAdapter.EXTRA_NDEF_MESSAGES)
    } catch (_: RuntimeException) {
        null
    }
    (raw?.firstOrNull() as? NdefMessage)?.let { return it.toByteArray() }
    return try {
        val tag: Tag? = if (Build.VERSION.SDK_INT >= 33) {
            intent.getParcelableExtra(NfcAdapter.EXTRA_TAG, Tag::class.java)
        } else {
            @Suppress("DEPRECATION")
            intent.getParcelableExtra(NfcAdapter.EXTRA_TAG)
        }
        tag?.let { Ndef.get(it)?.cachedNdefMessage?.toByteArray() }
    } catch (_: RuntimeException) {
        null
    }
}
