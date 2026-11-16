package com.fuga.app.platform.nfc

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.nfc.NfcAdapter
import android.os.Looper
import android.provider.Settings
import androidx.core.content.ContextCompat
import org.robolectric.Shadows.shadowOf
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class NfcSpaceManagerTest {
    private val context: Context = ApplicationProvider.getApplicationContext()

    @Test
    fun theNfcScreenIsTriedFirstAndTheWirelessSettingsAreTheFallback() {
        assertEquals(
            listOf(Settings.ACTION_NFC_SETTINGS, Settings.ACTION_WIRELESS_SETTINGS),
            AndroidNfcSpaceManager.nfcSettingsCandidates().map { it.action },
        )
    }

    @Test
    fun theFallbackIsUsedWhenNoActivityHandlesTheFirstIntent() {
        val started = mutableListOf<String?>()
        val opened = AndroidNfcSpaceManager.openFirst(AndroidNfcSpaceManager.nfcSettingsCandidates()) { intent ->
            if (intent.action == Settings.ACTION_NFC_SETTINGS) throw ActivityNotFoundException()
            started += intent.action
        }
        assertTrue(opened)
        assertEquals(listOf(Settings.ACTION_WIRELESS_SETTINGS), started)
    }

    @Test
    fun noScreenAtAllIsReportedAsNotOpened() {
        val opened = AndroidNfcSpaceManager.openFirst(listOf(Intent("a"), Intent("b"))) { throw SecurityException() }
        assertFalse(opened)
    }

    @Test
    fun aPhoneWithoutAnNfcAdapterReadsAsNoHardware() {
        // Robolectric has no NFC adapter unless a test installs one.
        assertEquals(NfcAvailability.NoHardware, AndroidNfcSpaceManager(context).availability.value)
    }

    @Test
    fun readerStepNeverCyclesWhenAlreadyEnabledForTheSameActivity() {
        val a = Any()
        val b = Any()
        assertEquals(ReaderStep.KEEP, readerStep(a, a, true))
        assertEquals(ReaderStep.ENABLE, readerStep(a, null, false))
        assertEquals(ReaderStep.SWITCH, readerStep(b, a, true))
        assertEquals(ReaderStep.DISABLE, readerStep(null, a, true))
        assertEquals(ReaderStep.KEEP, readerStep(null, null, false))
    }

    @Test
    fun theAdapterStateBroadcastReachesAnExportedReceiverAndOtherActionsAreIgnored() {
        var count = 0
        val receiver = AdapterStateReceiver { count++ }
        ContextCompat.registerReceiver(
            context, receiver, IntentFilter(AdapterStateReceiver.ACTION), ContextCompat.RECEIVER_EXPORTED,
        )
        try {
            context.sendBroadcast(Intent(NfcAdapter.ACTION_ADAPTER_STATE_CHANGED))
            shadowOf(Looper.getMainLooper()).idle()
            assertEquals(1, count)
            receiver.onReceive(context, Intent("com.example.other"))
            receiver.onReceive(context, null)
            assertEquals(1, count)
        } finally {
            context.unregisterReceiver(receiver)
        }
    }

    @Test
    fun startAndStopObservingAreIdempotent() {
        val manager = AndroidNfcSpaceManager(context)
        manager.startObserving()
        manager.startObserving()
        manager.stopObserving()
        manager.stopObserving()
        assertEquals(NfcAvailability.NoHardware, manager.availability.value)
    }
}
