package com.fuga.app.core

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Test
import java.io.File

/** Source manifest: only the permissions of the closed list (13.3) that the build uses, never INTERNET, backup stays off (13.4). */
class ManifestPermissionsTest {
    private val manifest: String by lazy {
        val res = System.getProperty("app.res.dir") ?: error("app.res.dir not set")
        File(res).parentFile!!.resolve("AndroidManifest.xml").readText(Charsets.UTF_8)
    }

    @Test
    fun declaresExactlyTheUsageNotificationsAndNfcPermissions() {
        val declared = Regex("""<uses-permission[^>]*android:name="([^"]+)"""").findAll(manifest).map { it.groupValues[1] }.toSet()
        assertEquals(
            setOf("android.permission.PACKAGE_USAGE_STATS", "android.permission.POST_NOTIFICATIONS", "android.permission.NFC"),
            declared,
        )
    }

    @Test
    fun nfcHardwareIsOptionalSoPhonesWithoutNfcCanInstall() {
        val feature = Regex("""<uses-feature[^>]*android:name="android.hardware.nfc"[^>]*/>""").find(manifest)?.value ?: error("no nfc uses-feature")
        assertEquals(true, feature.contains("""android:required="false""""))
    }

    private val mainActivity: String by lazy {
        Regex("""<activity\b[^>]*android:name="\.MainActivity".*?</activity>""", RegexOption.DOT_MATCHES_ALL).find(manifest)?.value
            ?: error("no MainActivity")
    }

    @Test
    fun mainActivityHasExactlyOneNdefDiscoveredFilterWithOnlyTheFugaMimeAndIsSingleTask() {
        assertEquals(1, Regex("NDEF_DISCOVERED").findAll(manifest).count())
        val filters = Regex("""<intent-filter>.*?</intent-filter>""", RegexOption.DOT_MATCHES_ALL).findAll(mainActivity).map { it.value }.toList()
        val ndef = filters.single { "NDEF_DISCOVERED" in it }
        assertEquals(listOf("application/vnd.fuga.space"), Regex("""android:mimeType="([^"]+)"""").findAll(ndef).map { it.groupValues[1] }.toList())
        assertEquals(1, Regex("<data ").findAll(ndef).count())
        assertEquals(true, ndef.contains("android.intent.category.DEFAULT"))
        assertEquals(true, mainActivity.contains("""android:launchMode="singleTask""""))
        assertEquals(true, mainActivity.contains("""android:exported="true""""))
        assertEquals(2, filters.size)
        assertEquals(true, mainActivity.contains("""android:configChanges="locale|layoutDirection""""))
    }

    @Test
    fun neverDeclaresInternetAndKeepsBackupOff() {
        assertFalse(manifest.contains("android.permission.INTERNET"))
        assertEquals(true, manifest.contains("""android:allowBackup="false""""))
    }

    @Test
    fun declaresOnlyTheLauncherQueryOfD11AndNeverQueryAllPackages() {
        assertFalse(manifest.contains("QUERY_ALL_PACKAGES"))
        val queries = Regex("""<queries>(.*?)</queries>""", RegexOption.DOT_MATCHES_ALL).find(manifest)?.groupValues?.get(1) ?: error("no <queries>")
        assertEquals(true, queries.contains("android.intent.action.MAIN") && queries.contains("android.intent.category.LAUNCHER"))
        assertEquals(false, queries.contains("<package") || queries.contains("<provider"))
    }
}
