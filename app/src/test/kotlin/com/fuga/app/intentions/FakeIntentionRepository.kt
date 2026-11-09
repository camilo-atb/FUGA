package com.fuga.app.intentions

import app.fuga.domain.intentions.Intention
import app.fuga.domain.intentions.IntentionBook
import app.fuga.domain.intentions.IntentionState
import app.fuga.domain.intentions.IntentionTransition
import app.fuga.domain.intentions.IntentionWriteResult
import com.fuga.app.data.repo.IntentionRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import java.io.IOException

/**
 * Test-only fake (never part of the app): an in-memory store over the pure domain [IntentionBook], so it applies the
 * same rules as the Room store. [failWrites] and [failReads] simulate storage errors.
 */
class FakeIntentionRepository(initial: List<String> = emptyList()) : IntentionRepository {
    private val book = IntentionBook()
    val store = MutableStateFlow(IntentionState())
    var failWrites = false
    var failReads = false

    init {
        initial.forEach { store.value = book.create(store.value, it).state }
    }

    val items: List<Intention> get() = store.value.items

    override val activeCount: StateFlow<Int?> = MutableStateFlow<Int?>(null)

    override fun observeAll(): Flow<List<Intention>> =
        if (failReads) flow { throw IOException("simulated read failure") } else store.map { it.items }

    override suspend fun create(raw: String) = apply { book.create(store.value, raw) }
    override suspend fun archive(id: Long) = apply { book.archive(store.value, id) }
    override suspend fun reactivate(id: Long) = apply { book.reactivate(store.value, id) }
    override suspend fun delete(id: Long) = apply { book.delete(store.value, id) }

    private fun apply(op: () -> IntentionTransition): IntentionWriteResult {
        if (failWrites) return IntentionWriteResult.Failed
        val t = op()
        store.value = t.state
        return t.result
    }
}
