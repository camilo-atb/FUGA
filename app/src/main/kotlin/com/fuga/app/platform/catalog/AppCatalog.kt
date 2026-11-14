package com.fuga.app.platform.catalog

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.Canvas
import android.util.LruCache
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** An installed app with a launcher. The label is what the Person sees; the package name is never shown or logged. */
data class CatalogApp(val packageName: String, val label: String) {
    // Package names and labels are never logged.
    override fun toString(): String = "CatalogApp()"
}

/**
 * Source of the apps the Person can choose to observe (R1, design "AppCatalog"). Platform adapter behind an interface,
 * so screens and tests do not depend on the PackageManager.
 */
interface AppCatalog {
    /** True only for a stand-in list. The UI then says "Simulated list" and never presents it as the installed apps. */
    val isSimulated: Boolean

    /** Launcher apps, FUGA itself excluded, sorted by [sortedForDisplay]. Throws if the system query fails. */
    suspend fun list(): List<CatalogApp>

    /** The icon of [packageName], or null if it has none or the app is gone. Memory only, never persisted. */
    suspend fun icon(packageName: String): Bitmap?
}

/** Alphabetical by label ignoring case (1.1); the package name only breaks ties so the order is stable. */
fun List<CatalogApp>.sortedForDisplay(): List<CatalogApp> =
    sortedWith(compareBy<CatalogApp, String>(String.CASE_INSENSITIVE_ORDER) { it.label }.thenBy { it.packageName })

/**
 * The real catalog (D11): a `MAIN/LAUNCHER` query that the manifest `<queries>` element makes visible. No
 * QUERY_ALL_PACKAGES. Icons come from a small in-memory LRU cache and are never written anywhere.
 */
class PackageManagerAppCatalog(context: Context) : AppCatalog {
    private val appContext = context.applicationContext
    private val iconCache = LruCache<String, Bitmap>(ICON_CACHE_SIZE)

    override val isSimulated: Boolean = false

    override suspend fun list(): List<CatalogApp> = withContext(Dispatchers.IO) {
        val pm = appContext.packageManager
        val query = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
        @Suppress("DEPRECATION")
        val found = if (android.os.Build.VERSION.SDK_INT >= 33) {
            pm.queryIntentActivities(query, PackageManager.ResolveInfoFlags.of(0))
        } else {
            pm.queryIntentActivities(query, 0)
        }
        found.mapNotNull { info ->
            val pkg = info.activityInfo?.packageName ?: return@mapNotNull null
            if (pkg == appContext.packageName) return@mapNotNull null
            CatalogApp(pkg, info.loadLabel(pm).toString().ifBlank { pkg })
        }.distinctBy { it.packageName }.sortedForDisplay()
    }

    @Suppress("UseKtx") // core-ktx is not a dependency; one Bitmap.createBitmap call does not justify it.
    override suspend fun icon(packageName: String): Bitmap? {
        iconCache.get(packageName)?.let { return it }
        return withContext(Dispatchers.IO) {
            try {
                val drawable = appContext.packageManager.getApplicationIcon(packageName)
                val bitmap = Bitmap.createBitmap(ICON_PX, ICON_PX, Bitmap.Config.ARGB_8888)
                val canvas = Canvas(bitmap)
                drawable.setBounds(0, 0, ICON_PX, ICON_PX)
                drawable.draw(canvas)
                iconCache.put(packageName, bitmap)
                bitmap
            } catch (e: PackageManager.NameNotFoundException) {
                null
            }
        }
    }

    private companion object {
        const val ICON_PX = 96
        const val ICON_CACHE_SIZE = 128
    }
}
