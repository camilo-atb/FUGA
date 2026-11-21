package com.fuga.app.observedapps

import android.graphics.Bitmap
import app.fuga.domain.observedapps.ObservedApp
import app.fuga.domain.observedapps.ObservedAppBook
import app.fuga.domain.observedapps.ObservedAppState
import app.fuga.domain.observedapps.ObservedAppTransition
import app.fuga.domain.observedapps.ObservedAppWriteResult
import com.fuga.app.data.repo.ObservedAppRepository
import com.fuga.app.intentions.FakeIntentionRepository
import com.fuga.app.platform.catalog.AppCatalog
import com.fuga.app.platform.catalog.CatalogApp
import com.fuga.app.platform.catalog.sortedForDisplay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import java.io.IOException

/**
 * Test-only stand-in list (task 6.1, "FakeAppCatalog first"). It is never wired into the app: the APK uses
 * `PackageManagerAppCatalog`. [simulated] true exercises the "Simulated list" label.
 */
class FakeAppCatalog(
    private val apps: List<CatalogApp> = listOf(
        CatalogApp("fake.zeta", "zeta app"),
        CatalogApp("fake.alpha", "Alpha app"),
        CatalogApp("fake.beta", "beta app"),
    ),
    private val simulated: Boolean = true,
) : AppCatalog {
    var failList = false
    override val isSimulated: Boolean get() = simulated
    override suspend fun list(): List<CatalogApp> {
        if (failList) throw IOException("simulated catalog failure")
        return apps.sortedForDisplay()
    }
    override suspend fun icon(packageName: String): Bitmap? = null
}

/** In-memory store over the pure domain [ObservedAppBook]; the Intentions come from the Intention fake. */
class FakeObservedAppRepository(private val intentions: FakeIntentionRepository = FakeIntentionRepository()) : ObservedAppRepository {
    private val book = ObservedAppBook()
    val store = MutableStateFlow(ObservedAppState())
    var failWrites = false
    var failReads = false
    val items: List<ObservedApp> get() = store.value.observed

    override val count: StateFlow<Int?> = MutableStateFlow<Int?>(null)
    override fun observeAll(): Flow<List<ObservedApp>> =
        if (failReads) flow { throw IOException("simulated read failure") } else store.map { it.observed }

    override suspend fun select(packageName: String, displayName: String) = apply { book.select(store.value, packageName, displayName) }
    override suspend fun deselect(packageName: String) = apply { book.deselect(store.value, packageName) }
    override suspend fun setThreshold(packageName: String, minutes: Int) = apply { book.setThreshold(store.value, packageName, minutes) }
    override suspend fun setPreferredIntention(packageName: String, intentionId: Long?) = apply {
        if (intentionId == null) book.clearPreferred(store.value, packageName)
        else book.setPreferred(store.value, packageName, intentions.items.firstOrNull { it.id == intentionId })
    }

    private fun apply(op: () -> ObservedAppTransition): ObservedAppWriteResult {
        if (failWrites) return ObservedAppWriteResult.Failed
        val t = op()
        store.value = t.state
        return t.result
    }
}
