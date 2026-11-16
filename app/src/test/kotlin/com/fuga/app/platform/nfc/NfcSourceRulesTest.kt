package com.fuga.app.platform.nfc

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import java.io.File

/**
 * Source rules of the NFC increment (design "App open", technical conventions): reader mode only (never a
 * foreground-dispatch override), no NDEF filter before F3, no INTERNET, and no logging in the NFC code.
 */
class NfcSourceRulesTest {
    private val main: File by lazy {
        val res = System.getProperty("app.res.dir") ?: error("app.res.dir not set")
        File(res).parentFile!!
    }

    private fun files(): List<File> = main.walkTopDown().filter { it.isFile && (it.extension == "kt" || it.extension == "xml") }.toList()

    @Test
    fun noFileUnderMainRegistersAForegroundDispatchOverride() {
        val all = files()
        assertTrue(all.size > 20, "main sources not found at ${main.path}")
        val offenders = all.filter { "enableForegroundDispatch" in it.readText(Charsets.UTF_8) }.map { it.name }
        assertEquals(emptyList<String>(), offenders)
    }

    @Test
    fun theStateReceiverIsExportedWithTheSingleProtectedActionAndTheFocusPathRefreshes() {
        val manager = File(main, "kotlin/com/fuga/app/platform/nfc/NfcSpaceManager.kt").readText(Charsets.UTF_8)
        assertTrue("ContextCompat.RECEIVER_EXPORTED" in manager)
        assertTrue("RECEIVER_NOT_EXPORTED)" !in manager.replace(Regex("//.*"), ""))
        assertEquals(1, Regex("""IntentFilter\(""").findAll(manager).count())
        assertTrue("IntentFilter(AdapterStateReceiver.ACTION)" in manager)
        assertTrue("const val ACTION: String = NfcAdapter.ACTION_ADAPTER_STATE_CHANGED" in manager)
        val activity = File(main, "kotlin/com/fuga/app/MainActivity.kt").readText(Charsets.UTF_8)
        assertTrue(Regex("""if \(hasFocus\) container\.onWindowFocusGained\(\)""").containsMatchIn(activity))
        val container = File(main, "kotlin/com/fuga/app/core/AppContainer.kt").readText(Charsets.UTF_8)
        assertTrue(Regex("""fun onWindowFocusGained\(\) \{\s*nfc\.refresh\(\)\s*\}""").containsMatchIn(container))
    }

    @Test
    fun readerModeIsTheOnlyMechanismAndItUsesTheValidatedFlags() {
        val manager = File(main, "kotlin/com/fuga/app/platform/nfc/NfcSpaceManager.kt").readText(Charsets.UTF_8)
        assertTrue("enableReaderMode" in manager && "disableReaderMode" in manager)
        listOf("FLAG_READER_NFC_A", "FLAG_READER_NFC_B", "FLAG_READER_NFC_F", "FLAG_READER_NFC_V", "EXTRA_READER_PRESENCE_CHECK_DELAY")
            .forEach { assertTrue(it in manager, it) }
    }

    @Test
    fun readerModeKeepsTheSystemNdefCheckAndReadExistingUsesBothSources() {
        val manager = File(main, "kotlin/com/fuga/app/platform/nfc/NfcSpaceManager.kt").readText(Charsets.UTF_8)
        assertTrue("FLAG_READER_SKIP_NDEF_CHECK" !in manager)
        val io = File(main, "kotlin/com/fuga/app/platform/nfc/TagIo.kt").readText(Charsets.UTF_8)
        assertTrue("cachedNdefMessage" in io && "ndef.ndefMessage" in io && "TagReadClassifier" in io)
    }

    @Test
    fun theManifestHasNoInternetAndExactlyOneNdefDiscoveredFilterForTheFugaMime() {
        val manifest = File(main, "AndroidManifest.xml").readText(Charsets.UTF_8)
        assertTrue("android.permission.INTERNET" !in manifest)
        assertEquals(1, Regex("NDEF_DISCOVERED").findAll(manifest).count())
        val filter = Regex("""<intent-filter>(?:(?!</intent-filter>).)*NDEF_DISCOVERED.*?</intent-filter>""", RegexOption.DOT_MATCHES_ALL)
            .find(manifest)?.value ?: error("no NDEF_DISCOVERED filter")
        assertEquals(listOf("application/vnd.fuga.space"), Regex("""android:mimeType="([^"]+)"""").findAll(filter).map { it.groupValues[1] }.toList())
        assertTrue("android.nfc.action.TECH_DISCOVERED" !in manifest && "android.nfc.action.TAG_DISCOVERED" !in manifest)
    }

    @Test
    fun theNfcPlatformCodeAndTheSpacesCodeDoNotLog() {
        val logging = Regex("""\bLog\.[a-z]\(|\bprintln\(|\bprint\(|Timber|java\.util\.logging|System\.(out|err)""")
        val dirs = listOf("kotlin/com/fuga/app/platform/nfc", "kotlin/com/fuga/app/spaces")
        val offenders = dirs.flatMap { File(main, it).walkTopDown().filter { f -> f.isFile && f.extension == "kt" }.toList() }
            .filter { logging.containsMatchIn(it.readText(Charsets.UTF_8)) }.map { it.name }
        assertEquals(emptyList<String>(), offenders)
    }
}
