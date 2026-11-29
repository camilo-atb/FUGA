package com.fuga.app.data.repo

import androidx.room.withTransaction
import app.fuga.domain.history.HistoryApp
import app.fuga.domain.history.HistoryCounts
import app.fuga.domain.history.HistoryEntry
import app.fuga.domain.history.HistoryIntention
import app.fuga.domain.history.HistoryMerger
import app.fuga.domain.history.HistoryRatoTime
import app.fuga.domain.history.HistorySpace
import app.fuga.domain.history.RecordFact
import app.fuga.domain.history.RetentionPolicy
import app.fuga.domain.invitation.SessionKeys
import com.fuga.app.data.db.FugaDatabase
import com.fuga.app.data.db.HistoryArrivalRow
import com.fuga.app.data.db.HistoryInvitationRow
import com.fuga.app.data.db.HistoryRatoRow
import com.fuga.app.monitor.CheckpointCodec
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine

/** Result of a History deletion (manual or automatic). A failure keeps every record (10.10). */
sealed interface HistoryWrite {
    /** [removed] counts Invitation records, Arrivals and closed Ratos together. */
    data class Done(val removed: Int) : HistoryWrite

    data object Failed : HistoryWrite
}

/**
 * The local History (R10, tasks 10.1 to 10.5). One merged list of ended Invitation records and Arrivals, newest first.
 * It reads references only (10.2): the Intention text and the Space name are looked up when read, and a missing one
 * becomes "Intention deleted" (10.14) or "Space removed" (A6). Nothing here is logged.
 */
interface HistoryRepository {
    /** Newest first, at most the injected cap. Fails (the Flow throws) if storage cannot be read. */
    fun observeEntries(): Flow<List<HistoryEntry>>

    /**
     * Deletes every ended Invitation record, every Arrival and every CLOSED Rato in ONE transaction (10.7, 18.19; the active Rato stays). `limit_state` is NOT touched
     * (RN10, 10.7: counters and the Pause survive). A pending Invitation (no response yet) is a live Invitation, not a
     * History entry, and stays. On failure nothing changes.
     */
    suspend fun deleteAll(): HistoryWrite

    /**
     * Retention (10.8): deletes ended records and Arrivals strictly older than the policy, in ONE transaction. Idempotent.
     * A record whose Session is still open in the monitor checkpoint is kept, so the unique Session key still prevents a
     * second Invitation for it (4.5). Returns [HistoryWrite.Failed] without changing anything on a storage error; the
     * caller retries at the next check (10.10).
     */
    suspend fun purgeExpired(nowMs: Long): HistoryWrite

    /** The local counts of 10.11, computed on demand and never stored. No UI shows them. */
    suspend fun counts(): HistoryCounts
}

/**
 * Room implementation. [beforeCommit] runs inside each deleting transaction after its writes: a test seam that proves the
 * rollback. Production passes nothing.
 */
class RoomHistoryRepository(
    private val db: FugaDatabase,
    private val retention: RetentionPolicy,
    private val listCap: Int,
    private val beforeCommit: () -> Unit = {},
) : HistoryRepository {
    private val invitations = db.invitations()
    private val arrivals = db.arrivals()
    private val ratos = db.ratos()

    init {
        require(listCap > 0) { "listCap must be positive" }
    }

    override fun observeEntries(): Flow<List<HistoryEntry>> =
        combine(
            invitations.observeHistoryRows(listCap),
            arrivals.observeHistoryRows(listCap),
            ratos.observeHistoryRows(listCap),
        ) { inv, arr, rat ->
            HistoryMerger.merge(inv.mapNotNull { it.toEntry() }, arr.map { it.toEntry() }, listCap, rat.map { it.toEntry() })
        }

    override suspend fun deleteAll(): HistoryWrite = guarded {
        db.withTransaction {
            // Closed Ratos first (D32, 18.19): the active Rato stays. Arrivals next: no reference is left to a record that is about to go.
            val removed = ratos.deleteClosed() + arrivals.deleteAll() + invitations.deleteEnded()
            beforeCommit()
            removed
        }
    }

    override suspend fun purgeExpired(nowMs: Long): HistoryWrite = guarded {
        val cutoff = retention.cutoffMs(nowMs)
        db.withTransaction {
            val protectedKeys = openSessionKeys()
            // A closed Rato is purged by its start time; an active one never is (18.19).
            val removed = ratos.deleteClosedOlderThan(cutoff) + arrivals.deleteOlderThan(cutoff) + invitations.deleteEndedOlderThan(cutoff, protectedKeys)
            beforeCommit()
            removed
        }
    }

    override suspend fun counts(): HistoryCounts {
        val facts = invitations.recordFacts().map { RecordFact(responseFromStored(it.response), it.hasChosen, it.published) }
        return HistoryCounts.of(facts, arrivals.countLinked())
    }

    /**
     * Session keys of the Sessions the monitor still has open (saved with every tick). An unreadable checkpoint protects
     * nothing: the loop itself discards a checkpoint it cannot decode, so no open Session is lost with it.
     */
    private suspend fun openSessionKeys(): List<String> {
        val text = db.monitorCheckpoint().load()?.trackerState ?: return emptyList()
        return try {
            CheckpointCodec.decodeTracker(text).sessions.values.map { SessionKeys.of(it.appId, it.startedAtMs) }
        } catch (e: IllegalArgumentException) {
            emptyList()
        } catch (e: NumberFormatException) {
            emptyList()
        }
    }

    private suspend fun guarded(block: suspend () -> Int): HistoryWrite =
        try {
            HistoryWrite.Done(block())
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            HistoryWrite.Failed
        }
}

private fun HistoryInvitationRow.toEntry(): HistoryEntry.Invitation? {
    // An unknown stored response is never invented into a label: the row is not listed.
    val kind = responseFromStored(response) ?: return null
    return HistoryEntry.Invitation(
        id = id,
        atMs = atMs,
        demo = demo,
        response = kind,
        app = appLabel?.let { HistoryApp.Known(it) } ?: HistoryApp.Unknown,
        intention = when {
            chosenId == null -> HistoryIntention.None
            intentionText == null -> HistoryIntention.Deleted
            else -> HistoryIntention.Present(intentionText)
        },
    )
}

private fun HistoryArrivalRow.toEntry() = HistoryEntry.Arrival(
    id = id,
    atMs = atMs,
    demo = demo,
    space = spaceName?.let { HistorySpace.Named(it) } ?: HistorySpace.Removed,
    afterInvitation = linked,
    rato = if (ratoClosed) HistoryRatoTime.of(ratoSeconds, ratoUnclosed) else null,
)

private fun HistoryRatoRow.toEntry() = HistoryEntry.RatoEntry(
    id = id,
    atMs = atMs,
    demo = demo,
    intentionText = intentionText,
    spaceName = spaceName,
    time = HistoryRatoTime.of(seconds, unclosed),
)
