package com.fuga.app.core

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Test
import java.io.File

/** Source manifest of Increment C: only the two permissions it needs, never INTERNET, backup stays off (13.3, 13.4). */
class ManifestPermissionsTest {
    private val manifest: String by lazy {
        val res = System.getProperty("app.res.dir") ?: error("app.res.dir not set")
        File(res).parentFile!!.resolve("AndroidManifest.xml").readText(Charsets.UTF_8)
    }

    @Test
    fun declaresExactlyTheIncrementCPermissions() {
        val declared = Regex("""<uses-permission[^>]*android:name="([^"]+)"""").findAll(manifest).map { it.groupValues[1] }.toSet()
        assertEquals(setOf("android.permission.PACKAGE_USAGE_STATS", "android.permission.POST_NOTIFICATIONS"), declared)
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
