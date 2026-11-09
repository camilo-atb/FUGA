package com.fuga.app.data.repo

import androidx.room.withTransaction
import app.fuga.domain.intentions.Intention
import app.fuga.domain.intentions.IntentionRules
import app.fuga.domain.intentions.IntentionWriteResult
import com.fuga.app.data.db.FugaDatabase
import com.fuga.app.data.db.IntentionEntity
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn

/**
 * Intention store (R5, task 3.4). Every write runs the domain [IntentionRules] inside one write transaction, so the
 * active maximum (D19: 5) holds even with concurrent writes. A refused or failed write keeps the previous state
 * (5.2, 5.3, 5.4, 5.9, 5.13).
 */
interface IntentionRepository {
    /** Number of active Intentions (Home, D16). Null until the first read from storage completes. */
    val activeCount: StateFlow<Int?>

    /** Every Intention in creation order. Fails (the Flow throws) if storage cannot be read. */
    fun observeAll(): Flow<List<Intention>>

    suspend fun create(raw: String): IntentionWriteResult
    suspend fun archive(id: Long): IntentionWriteResult
    suspend fun reactivate(id: Long): IntentionWriteResult
    suspend fun delete(id: Long): IntentionWriteResult
}

/**
 * Removes whatever points to an Intention that is being archived or deleted (1.10, 5.6, 5.7, D22). It runs inside
 * the same write transaction, so if it fails nothing changes. Increment E adds the Observed_App preferred-Intention
 * cleaner and Increment F the Space cleaner; in this build no table references an Intention yet, so the list is
 * empty. Reactivation never calls it and never restores anything (5.12).
 */
fun interface IntentionAssociationCleaner {
    suspend fun clearFor(intentionId: Long)
}

class RoomIntentionRepository(
    private val db: FugaDatabase,
    scope: CoroutineScope,
    private val rules: IntentionRules = IntentionRules(),
    private val cleaners: List<IntentionAssociationCleaner> = emptyList(),
) : IntentionRepository {
    private val dao = db.intentions()

    override val activeCount: StateFlow<Int?> = dao.observeActiveCount()
        .map<Int, Int?> { it }
        // Unknown stays unknown: Home does not claim "no active Intention" when storage could not be read.
        .catch { }
        .stateIn(scope, SharingStarted.Eagerly, null)

    override fun observeAll(): Flow<List<Intention>> = dao.observeAll().map { rows -> rows.map { it.toDomain() } }

    override suspend fun create(raw: String): IntentionWriteResult = write {
        when (val d = rules.checkCreate(raw, dao.activeCount())) {
            is IntentionRules.CreateDecision.Reject -> IntentionWriteResult.Rejected(d.reason)
            is IntentionRules.CreateDecision.Accept -> {
                dao.insert(IntentionEntity(text = d.text, isActive = true))
                IntentionWriteResult.Saved
            }
        }
    }

    override suspend fun archive(id: Long): IntentionWriteResult = write {
        val target = dao.byId(id)?.toDomain()
        val refusal = rules.checkExists(target)
        if (refusal != null) {
            IntentionWriteResult.Rejected(refusal)
        } else {
            if (target!!.isActive) dao.setActive(id, false)
            // Also for an already archived one: an archived Intention never keeps an association (D22).
            cleaners.forEach { it.clearFor(id) }
            IntentionWriteResult.Saved
        }
    }

    override suspend fun reactivate(id: Long): IntentionWriteResult = write {
        val target = dao.byId(id)?.toDomain()
        val refusal = rules.checkReactivate(target, dao.activeCount())
        if (refusal != null) {
            IntentionWriteResult.Rejected(refusal)
        } else {
            if (!target!!.isActive) dao.setActive(id, true)
            IntentionWriteResult.Saved
        }
    }

    override suspend fun delete(id: Long): IntentionWriteResult = write {
        val refusal = rules.checkExists(dao.byId(id)?.toDomain())
        if (refusal != null) {
            IntentionWriteResult.Rejected(refusal)
        } else {
            cleaners.forEach { it.clearFor(id) }
            dao.delete(id)
            IntentionWriteResult.Saved
        }
    }

    /** One write transaction. Any storage error rolls it back and is reported as [IntentionWriteResult.Failed]. */
    private suspend fun write(block: suspend () -> IntentionWriteResult): IntentionWriteResult =
        try {
            db.withTransaction { block() }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            IntentionWriteResult.Failed
        }
}
