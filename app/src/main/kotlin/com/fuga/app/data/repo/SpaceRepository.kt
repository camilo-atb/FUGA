package com.fuga.app.data.repo

import androidx.room.withTransaction
import app.fuga.domain.spaces.Space
import app.fuga.domain.spaces.SpaceRejection
import app.fuga.domain.spaces.SpaceRules
import app.fuga.domain.spaces.SpaceWriteResult
import app.fuga.domain.validation.TextValidation
import com.fuga.app.data.db.FugaDatabase
import com.fuga.app.data.db.SpaceEntity
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

/**
 * Space store (R9, tasks 3.2 to 3.4). Every write runs the domain [SpaceRules] inside one write transaction. A refused
 * or failed write keeps the previous state and is returned as a result, never thrown. Only the SHA-256 of the token is
 * stored (9.1). Registering is refused with [SpaceRejection.LimitReached] when the maximum of [SpaceRules] is reached
 * (owner decision 15 Nov 2026).
 */
interface SpaceRepository {
    /** Every Space in creation order. Fails (the Flow throws) if storage cannot be read. */
    fun observeAll(): Flow<List<Space>>

    /** [tokenHash] is the 32-byte SHA-256 of the tag value. [intentionId] must be an active Intention with no Space. */
    suspend fun register(name: String, tokenHash: ByteArray, intentionId: Long?): SpaceWriteResult

    /** Changes the name only. The hash is untouched: the tag is never rewritten (9.23). */
    suspend fun rename(id: Long, name: String): SpaceWriteResult

    /** [intentionId] null removes the link. */
    suspend fun setIntention(id: Long, intentionId: Long?): SpaceWriteResult

    /** Erases the name and the hash: the tag then reads as unregistered (9.8, 9.23). */
    suspend fun delete(id: Long): SpaceWriteResult

    /** The Space registered with that hash, or null. Throws if storage cannot be read (unknown is not "unregistered"). */
    suspend fun findByHash(tokenHash: ByteArray): Space?
}

class RoomSpaceRepository(
    private val db: FugaDatabase,
    private val rules: SpaceRules = SpaceRules(),
) : SpaceRepository {
    private val dao = db.spaces()

    override fun observeAll(): Flow<List<Space>> = dao.observeAll().map { rows -> rows.map { it.toDomain() } }

    override suspend fun register(name: String, tokenHash: ByteArray, intentionId: Long?): SpaceWriteResult = write {
        val trimmed = when (val v = rules.checkName(name)) {
            is TextValidation.Invalid -> return@write rejected(SpaceRejection.InvalidName(v.problem))
            is TextValidation.Valid -> v.text
        }
        rules.checkHash(tokenHash)?.let { return@write rejected(it) }
        // The count is read inside the same transaction as the insert, so two registrations cannot both pass.
        rules.checkLimit(dao.count())?.let { return@write rejected(it) }
        if (dao.byHash(tokenHash) != null) return@write rejected(SpaceRejection.DuplicateTag)
        if (intentionId != null) {
            // Read inside the same transaction as the write, so the Intention cannot be archived in between.
            val refusal = rules.checkLink(db.intentions().byId(intentionId)?.toDomain(), dao.byIntention(intentionId)?.id, selfId = null)
            if (refusal != null) return@write rejected(refusal)
        }
        dao.insert(SpaceEntity(name = trimmed, tokenHash = tokenHash.copyOf(), intentionId = intentionId))
        SpaceWriteResult.Saved
    }

    override suspend fun rename(id: Long, name: String): SpaceWriteResult = write {
        if (dao.byId(id) == null) return@write rejected(SpaceRejection.NotFound)
        when (val v = rules.checkName(name)) {
            is TextValidation.Invalid -> rejected(SpaceRejection.InvalidName(v.problem))
            is TextValidation.Valid -> {
                dao.rename(id, v.text)
                SpaceWriteResult.Saved
            }
        }
    }

    override suspend fun setIntention(id: Long, intentionId: Long?): SpaceWriteResult = write {
        if (dao.byId(id) == null) return@write rejected(SpaceRejection.NotFound)
        if (intentionId != null) {
            val refusal = rules.checkLink(db.intentions().byId(intentionId)?.toDomain(), dao.byIntention(intentionId)?.id, selfId = id)
            if (refusal != null) return@write rejected(refusal)
        }
        dao.setIntention(id, intentionId)
        SpaceWriteResult.Saved
    }

    override suspend fun delete(id: Long): SpaceWriteResult = write {
        if (dao.delete(id) == 0) rejected(SpaceRejection.NotFound) else SpaceWriteResult.Saved
    }

    override suspend fun findByHash(tokenHash: ByteArray): Space? = dao.byHash(tokenHash)?.toDomain()

    private fun rejected(reason: SpaceRejection) = SpaceWriteResult.Rejected(reason)

    /** One write transaction. Any storage error rolls it back and is reported as [SpaceWriteResult.Failed]. */
    private suspend fun write(block: suspend () -> SpaceWriteResult): SpaceWriteResult =
        try {
            db.withTransaction { block() }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            SpaceWriteResult.Failed
        }
}

/**
 * The Space cleaner (5.6, 5.7, D22): archiving or deleting an Intention removes the link of its Space and keeps the
 * Space. It runs inside the Intention write transaction. Reactivation never calls it.
 */
fun spaceAssociationCleaner(db: FugaDatabase): IntentionAssociationCleaner =
    IntentionAssociationCleaner { intentionId -> db.spaces().clearIntentionFor(intentionId) }
