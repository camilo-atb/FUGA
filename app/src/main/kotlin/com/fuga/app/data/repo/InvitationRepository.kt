package com.fuga.app.data.repo

import androidx.room.withTransaction
import app.fuga.domain.invitation.InvitationDraft
import app.fuga.domain.invitation.PendingPublished
import app.fuga.domain.model.LimitsState
import app.fuga.domain.model.UserResponse
import com.fuga.app.data.db.DemoLimitStateEntity
import com.fuga.app.data.db.FugaDatabase
import com.fuga.app.data.db.InvitationRecordEntity
import com.fuga.app.data.db.LimitStateEntity
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

/**
 * An Invitation record as the app sees it (10.1). The Intentions are references (10.2). [response] is null while the
 * record is pending. toString is redacted: [appId] is a package name.
 */
data class InvitationRecord(
    val id: Long,
    val sessionKey: String,
    val decidedAtMs: Long,
    val localDay: String,
    val appId: String,
    val sessionDurationSeconds: Long,
    val sessionStartedAtMs: Long?,
    val offeredIntentionId: Long,
    val chosenIntentionId: Long?,
    val response: UserResponse?,
    val demo: Boolean,
    val publishedAtMs: Long?,
    val respondedAtMs: Long?,
    val notificationId: Int?,
) {
    override fun toString(): String = "InvitationRecord(id=$id, response=$response, demo=$demo)"
}

/** Outcome of [InvitationRepository.commitDecision]. A storage error is thrown, not returned: nothing was written then. */
sealed interface DecisionCommit {
    data class Committed(val id: Long) : DecisionCommit

    /** The Session already has a record. Nothing was written, not even the limit state. */
    data object Duplicate : DecisionCommit
}

/** Outcome of [InvitationRepository.respond]. */
sealed interface ResponseCommit {
    /** The first response was stored together with the new limit state. */
    data object Applied : ResponseCommit

    /** The record already had a response: nothing was written (only the first response is kept). */
    data object AlreadyClosed : ResponseCommit

    data object NotFound : ResponseCommit
}

/** Invitation records (design "Repositories", DD5). Skip results are never written (10.17). */
interface InvitationRepository {
    /**
     * ONE transaction: inserts the pending record and stores [limitsAfter]. If the Session already has a record
     * ([DecisionCommit.Duplicate]) nothing is written. Any storage error rolls back both writes and is thrown.
     */
    suspend fun commitDecision(draft: InvitationDraft, limitsAfter: LimitsState): DecisionCommit

    suspend fun hasSession(sessionKey: String): Boolean

    /** Marks a pending, unpublished record as published. False if nothing changed. */
    suspend fun markPublished(id: Long, notificationId: Int, atMs: Long): Boolean

    /**
     * Closes a pending record with [response] (only the first response is kept). False if it already had one. B2a uses
     * it only for NOT_DELIVERED; the counters are NOT touched here (NOT_DELIVERED changes none).
     */
    suspend fun finalizeWithoutChoice(id: Long, response: UserResponse, atMs: Long): Boolean

    /**
     * ONE transaction (DD5): closes the record with [response] and stores `applyLimits(current state)`. Only the first
     * response is kept: if the record already has one, nothing is written and [ResponseCommit.AlreadyClosed] is returned.
     * A storage error rolls both writes back and is thrown.
     */
    suspend fun respond(
        id: Long,
        response: UserResponse,
        chosenIntentionId: Long?,
        atMs: Long,
        applyLimits: (LimitsState) -> LimitsState,
    ): ResponseCommit

    /** Published records with no response (reconciliation input). No text, no names. */
    suspend fun pendingPublished(): List<PendingPublished>

    suspend fun byId(id: Long): InvitationRecord?

    /** Newest first. */
    fun observeAll(): Flow<List<InvitationRecord>>

    suspend fun count(): Int
}

/** Single-row limit state (R8, 13.6). Writes happen only inside [InvitationRepository.commitDecision] and [InvitationRepository.respond]. */
interface LimitStateRepository {
    /**
     * The stored state of one mode, or the empty state when no row exists: the normal row when [demo] is false, the separate
     * Demo row when it is true. The two are never mixed. Callers on the decision path always pass [demo] explicitly.
     */
    suspend fun load(demo: Boolean = false): LimitsState

    /**
     * "Reset demo limits": removes ONLY the Demo row (daily count, consecutive Rejections and Pause). The normal row, the
     * History, Arrivals, Intentions, Spaces and the observed apps are not touched. A storage error is thrown and nothing changed.
     */
    suspend fun clearDemo()
}

/**
 * Room implementation. [beforeCommit] runs inside the transaction after both writes: a test seam to prove the rollback.
 * Production passes nothing.
 */
class RoomInvitationRepository(
    private val db: FugaDatabase,
    private val beforeCommit: () -> Unit = {},
) : InvitationRepository {
    private val dao = db.invitations()
    private val limitDao = db.limitState()
    private val demoLimitDao = db.demoLimitState()

    // The limit row follows the record's demo flag: a Demo decision writes only the Demo row, a normal one only the normal row.
    private suspend fun store(demo: Boolean, state: LimitsState) {
        if (demo) demoLimitDao.upsert(state.toDemoEntity()) else limitDao.upsert(state.toEntity())
    }

    private suspend fun stored(demo: Boolean): LimitsState =
        if (demo) demoLimitDao.load()?.toDomain() ?: LimitsState() else limitDao.load()?.toDomain() ?: LimitsState()

    override suspend fun commitDecision(draft: InvitationDraft, limitsAfter: LimitsState): DecisionCommit =
        db.withTransaction {
            val id = dao.insertIfAbsent(draft.toEntity())
            if (id == -1L) return@withTransaction DecisionCommit.Duplicate
            store(draft.demo, limitsAfter)
            beforeCommit()
            DecisionCommit.Committed(id)
        }

    override suspend fun hasSession(sessionKey: String): Boolean = dao.countForSession(sessionKey) > 0

    override suspend fun markPublished(id: Long, notificationId: Int, atMs: Long): Boolean =
        dao.markPublished(id, notificationId, atMs) > 0

    override suspend fun finalizeWithoutChoice(id: Long, response: UserResponse, atMs: Long): Boolean =
        dao.finalize(id, response.toStored(), null, atMs) > 0

    override suspend fun respond(
        id: Long,
        response: UserResponse,
        chosenIntentionId: Long?,
        atMs: Long,
        applyLimits: (LimitsState) -> LimitsState,
    ): ResponseCommit = db.withTransaction {
        val row = dao.byId(id) ?: return@withTransaction ResponseCommit.NotFound
        if (row.response != null) return@withTransaction ResponseCommit.AlreadyClosed
        if (dao.finalize(id, response.toStored(), chosenIntentionId, atMs) == 0) return@withTransaction ResponseCommit.AlreadyClosed
        // The response changes the state of the mode the Invitation was decided in (its demo flag), not the current mode.
        store(row.demo, applyLimits(stored(row.demo)))
        beforeCommit()
        ResponseCommit.Applied
    }

    override suspend fun pendingPublished(): List<PendingPublished> =
        dao.pendingPublished().mapNotNull { row ->
            val n = row.notificationId
            val p = row.publishedAtMs
            if (n == null || p == null) null else PendingPublished(row.id, n, p)
        }

    override suspend fun byId(id: Long): InvitationRecord? = dao.byId(id)?.toRecord()

    override fun observeAll(): Flow<List<InvitationRecord>> = dao.observeAll().map { rows -> rows.map { it.toRecord() } }

    override suspend fun count(): Int = dao.count()
}

class RoomLimitStateRepository(db: FugaDatabase) : LimitStateRepository {
    private val dao = db.limitState()
    private val demoDao = db.demoLimitState()

    override suspend fun load(demo: Boolean): LimitsState =
        if (demo) demoDao.load()?.toDomain() ?: LimitsState() else dao.load()?.toDomain() ?: LimitsState()

    override suspend fun clearDemo() {
        demoDao.clear()
    }
}

// --- mapping ---

/** Stored form of a response (10.1): lowercase with underscores. */
fun UserResponse.toStored(): String = when (this) {
    UserResponse.ACCEPTED -> "accepted"
    UserResponse.NOT_NOW -> "not_now"
    UserResponse.LATER -> "later"
    UserResponse.IGNORED -> "ignored"
    UserResponse.NOT_DELIVERED -> "not_delivered"
    UserResponse.CLOSED_NO_INTENTION -> "closed_no_intention"
}

/** Unknown stored text reads as a pending record (null), never as an invented response. */
fun responseFromStored(text: String?): UserResponse? = UserResponse.entries.firstOrNull { it.toStored() == text }

private fun InvitationDraft.toEntity() = InvitationRecordEntity(
    sessionKey = sessionKey,
    decidedAtMs = decidedAtMs,
    localDay = localDay,
    packageName = appId,
    sessionDurationSeconds = sessionDurationSeconds,
    sessionStartedAtMs = sessionStartedAtMs,
    offeredIntentionId = offeredIntentionId,
    chosenIntentionId = null,
    response = null,
    demo = demo,
    publishedAtMs = null,
    respondedAtMs = null,
    notificationId = null,
)

private fun InvitationRecordEntity.toRecord() = InvitationRecord(
    id = id,
    sessionKey = sessionKey,
    decidedAtMs = decidedAtMs,
    localDay = localDay,
    appId = packageName,
    sessionDurationSeconds = sessionDurationSeconds,
    sessionStartedAtMs = sessionStartedAtMs,
    offeredIntentionId = offeredIntentionId,
    chosenIntentionId = chosenIntentionId,
    response = responseFromStored(response),
    demo = demo,
    publishedAtMs = publishedAtMs,
    respondedAtMs = respondedAtMs,
    notificationId = notificationId,
)

internal fun LimitsState.toEntity() = LimitStateEntity(
    dailyCount = dailyCount,
    dailyDateKey = dailyDateKey,
    consecutiveRejections = consecutiveRejections,
    rejectionsDateKey = rejectionsDateKey,
    pausedUntilMs = pausedUntilMs,
    lastOfferedIntentionId = lastOfferedIntentionId,
)

private fun LimitsState.toDemoEntity() = DemoLimitStateEntity(
    dailyCount = dailyCount,
    dailyDateKey = dailyDateKey,
    consecutiveRejections = consecutiveRejections,
    rejectionsDateKey = rejectionsDateKey,
    pausedUntilMs = pausedUntilMs,
    lastOfferedIntentionId = lastOfferedIntentionId,
)

private fun DemoLimitStateEntity.toDomain() = LimitsState(
    dailyCount = dailyCount,
    dailyDateKey = dailyDateKey,
    consecutiveRejections = consecutiveRejections,
    rejectionsDateKey = rejectionsDateKey,
    pausedUntilMs = pausedUntilMs,
    lastOfferedIntentionId = lastOfferedIntentionId,
)

internal fun LimitStateEntity.toDomain() = LimitsState(
    dailyCount = dailyCount,
    dailyDateKey = dailyDateKey,
    consecutiveRejections = consecutiveRejections,
    rejectionsDateKey = rejectionsDateKey,
    pausedUntilMs = pausedUntilMs,
    lastOfferedIntentionId = lastOfferedIntentionId,
)
