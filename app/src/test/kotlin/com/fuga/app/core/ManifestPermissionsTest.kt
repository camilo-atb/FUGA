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
    fun declaresExactlyTheUsageNotificationsNfcAndForegroundServicePermissions() {
        val declared = Regex("""<uses-permission[^>]*android:name="([^"]+)"""").findAll(manifest).map { it.groupValues[1] }.toSet()
        assertEquals(
            setOf(
                "android.permission.PACKAGE_USAGE_STATS",
                "android.permission.POST_NOTIFICATIONS",
                "android.permission.NFC",
                "android.permission.FOREGROUND_SERVICE",
                "android.permission.FOREGROUND_SERVICE_SPECIAL_USE",
            ),
            declared,
        )
        // The exact set above also keeps out RECEIVE_BOOT_COMPLETED (7.5, not in B1) and REQUEST_IGNORE_BATTERY_OPTIMIZATIONS (D12 open).
    }

    private val monitorService: String by lazy {
        Regex("""<service\b[^>]*android:name="\.monitor\.MonitorService".*?</service>""", RegexOption.DOT_MATCHES_ALL).find(manifest)?.value
            ?: error("no MonitorService")
    }

    @Test
    fun monitorServiceIsNotExportedIsSpecialUseAndExplainsTheSubtype() {
        assertEquals(true, monitorService.contains("""android:exported="false""""))
        assertEquals(true, monitorService.contains("""android:foregroundServiceType="specialUse""""))
        val property = Regex("""<property\b[^>]*>""").find(monitorService)?.value ?: error("no subtype property")
        assertEquals(true, property.contains("""android:name="android.app.PROPERTY_SPECIAL_USE_FGS_SUBTYPE""""))
        assertEquals(true, Regex("""android:value="[^"]{10,}"""").containsMatchIn(property))
        assertEquals(false, monitorService.contains("<intent-filter"))
        // The only other service is the AppCompat locale holder, and nothing else is exported besides MainActivity.
        assertEquals(2, Regex("<service\\b").findAll(manifest).count())
        assertEquals(0, Regex("<provider\\b").findAll(manifest).count())
    }

    @Test
    fun theOnlyReceiverIsTheInvitationActionReceiverAndItIsNotExported() {
        val receivers = Regex("""<receiver\b[^>]*?/?>""", RegexOption.DOT_MATCHES_ALL).findAll(manifest).map { it.value }.toList()
        assertEquals(1, receivers.size)
        val receiver = receivers.single()
        assertEquals(true, receiver.contains("""android:name=".invitations.ActionReceiver""""))
        assertEquals(true, receiver.contains("""android:exported="false""""))
        // No intent filter: only explicit PendingIntents reach it.
        assertEquals(false, Regex("""<receiver\b[^>]*android:name="\.invitations\.ActionReceiver".*?</receiver>""", RegexOption.DOT_MATCHES_ALL).containsMatchIn(manifest))
        // No full-screen intent permission, no overlay, no boot receiver permission (D3, 7.14).
        assertFalse(manifest.contains("USE_FULL_SCREEN_INTENT"))
        assertFalse(manifest.contains("SYSTEM_ALERT_WINDOW"))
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
