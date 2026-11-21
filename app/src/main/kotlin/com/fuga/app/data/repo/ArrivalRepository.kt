package com.fuga.app.data.repo

import androidx.room.withTransaction
import app.fuga.domain.nfc.ArrivalLinker
import app.fuga.domain.nfc.LinkCandidate
import com.fuga.app.data.db.ArrivalEntity
import com.fuga.app.data.db.FugaDatabase
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

/**
 * An Arrival as the app sees it (9.4, 10.16). [spaceId] is null when the Space was deleted: the screen then shows "Space
 * removed" (A6). [invitationId] is null for an independent Arrival. It proves proximity to a Space, nothing else (9.17).
 */
data class ArrivalRecord(
    val id: Long,
    val spaceId: Long?,
    val arrivedAtMs: Long,
    val invitationId: Long?,
    val demo: Boolean,
)

/** Outcome of [ArrivalRepository.record]. A storage error is thrown: nothing was written then. */
sealed interface ArrivalCommit {
    data class Recorded(val id: Long, val invitationId: Long?) : ArrivalCommit

    /** The Space no longer exists (deleted between the read and the write). Nothing was written. */
    data object SpaceMissing : ArrivalCommit
}

/** Arrival store (design "Repositories", DD3). Recording never touches the Invitation record or the limit state. */
interface ArrivalRepository {
    /**
     * ONE transaction: reads the Space's Intention and the accepted Invitations, applies the link rule of DD3 and inserts the
     * Arrival with the Space reference, [atMs] and [demo]. Only these are stored: never the token, its hash or a name.
     */
    suspend fun record(spaceId: Long, atMs: Long, demo: Boolean): ArrivalCommit

    /** Newest first. */
    fun observeAll(): Flow<List<ArrivalRecord>>

    suspend fun count(): Int
}

/**
 * Room implementation. [linker] holds the link window, injected from the container (DD3: a parameter, 60 minutes).
 *
 * Link rule as built: the acceptance response of an Invitation is its `responded_at_ms` with `response = 'accepted'`. The
 * window is counted from that instant to [atMs]. An Invitation that already has an Arrival is never linked again.
 */
class RoomArrivalRepository(
    private val db: FugaDatabase,
    private val linker: ArrivalLinker = ArrivalLinker(),
) : ArrivalRepository {
    private val dao = db.arrivals()

    override suspend fun record(spaceId: Long, atMs: Long, demo: Boolean): ArrivalCommit = db.withTransaction {
        val space = db.spaces().byId(spaceId) ?: return@withTransaction ArrivalCommit.SpaceMissing
        val windowMs = linker.windowMinutes * 60_000L
        val candidates = dao.acceptedSince(atMs - windowMs).map {
            LinkCandidate(it.invitationId, it.chosenIntentionId, it.acceptedAtMs, it.hasArrival, it.demo)
        }
        val invitationId = linker.link(atMs, space.intentionId, candidates, arrivalDemo = demo)
        val id = dao.insert(ArrivalEntity(spaceId = spaceId, arrivedAtMs = atMs, invitationId = invitationId, demo = demo))
        ArrivalCommit.Recorded(id, invitationId)
    }

    override fun observeAll(): Flow<List<ArrivalRecord>> =
        dao.observeAll().map { rows -> rows.map { ArrivalRecord(it.id, it.spaceId, it.arrivedAtMs, it.invitationId, it.demo) } }

    override suspend fun count(): Int = dao.count()
}
