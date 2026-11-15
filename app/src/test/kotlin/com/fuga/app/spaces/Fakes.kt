package com.fuga.app.spaces

import android.content.Context
import app.fuga.domain.spaces.Space
import app.fuga.domain.spaces.SpaceBook
import app.fuga.domain.spaces.SpaceState
import app.fuga.domain.spaces.SpaceTransition
import app.fuga.domain.spaces.SpaceWriteResult
import com.fuga.app.data.repo.SpaceRepository
import com.fuga.app.intentions.FakeIntentionRepository
import com.fuga.app.platform.nfc.NfcAvailability
import com.fuga.app.platform.nfc.NfcSpaceManager
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import java.io.IOException

/** Test-only in-memory store over the pure domain [SpaceBook]; the Intentions come from the Intention fake. */
class FakeSpaceRepository(private val intentions: FakeIntentionRepository = FakeIntentionRepository()) : SpaceRepository {
    private val book = SpaceBook()
    val store = MutableStateFlow(SpaceState())
    var failWrites = false
    var failReads = false
    val items: List<Space> get() = store.value.spaces

    override fun observeAll(): Flow<List<Space>> =
        if (failReads) flow { throw IOException("simulated read failure") } else store.map { it.spaces }

    override suspend fun register(name: String, tokenHash: ByteArray, intentionId: Long?) =
        apply { book.register(store.value, name, tokenHash, intentionId, ::intention) }

    override suspend fun rename(id: Long, name: String) = apply { book.rename(store.value, id, name) }
    override suspend fun setIntention(id: Long, intentionId: Long?) = apply { book.setIntention(store.value, id, intentionId, ::intention) }
    override suspend fun delete(id: Long) = apply { book.delete(store.value, id) }
    override suspend fun findByHash(tokenHash: ByteArray): Space? = store.value.findByHash(tokenHash)

    private fun intention(id: Long) = intentions.items.firstOrNull { it.id == id }

    private fun apply(op: () -> SpaceTransition): SpaceWriteResult {
        if (failWrites) return SpaceWriteResult.Failed
        val t = op()
        store.value = t.state
        return t.result
    }
}

/** Test-only NFC adapter: the state is set by the test; settings openings are counted. */
class FakeNfcSpaceManager(initial: NfcAvailability = NfcAvailability.Available) : NfcSpaceManager {
    val flow = MutableStateFlow(initial)
    override val availability: StateFlow<NfcAvailability> = flow
    var refreshCount = 0
    var settingsOpened = 0
    var settingsCanOpen = true

    override fun refresh() {
        refreshCount++
    }

    override fun openNfcSettings(context: Context): Boolean {
        settingsOpened++
        return settingsCanOpen
    }
}

/** A 32-byte hash filled with [seed], for tests (never a real token hash). */
fun fakeHash(seed: Int): ByteArray = ByteArray(32) { seed.toByte() }
