package com.fuga.app.data.db

import android.content.Context
import androidx.room.ColumnInfo
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.Transaction
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import app.fuga.domain.intentions.Intention
import app.fuga.domain.observedapps.ObservedApp
import app.fuga.domain.spaces.Space
import kotlinx.coroutines.flow.Flow

/**
 * Intention row (design "Room entities"). `autoGenerate = true` makes Room declare `INTEGER PRIMARY KEY
 * AUTOINCREMENT`, so ids are never reused after a delete. [text] is already trimmed and 1..80 code points (D19).
 * No date, subtasks, checkbox or reminder columns (5.11).
 */
@Entity(tableName = "intention")
data class IntentionEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    @ColumnInfo(name = "text") val text: String,
    @ColumnInfo(name = "is_active") val isActive: Boolean,
) {
    fun toDomain() = Intention(id, text, isActive)

    // Intention text is never logged (5.8).
    override fun toString(): String = "IntentionEntity(id=$id, active=$isActive)"
}

@Dao
interface IntentionDao {
    /** Creation order. */
    @Query("SELECT * FROM intention ORDER BY id")
    fun observeAll(): Flow<List<IntentionEntity>>

    @Query("SELECT COUNT(*) FROM intention WHERE is_active = 1")
    fun observeActiveCount(): Flow<Int>

    @Query("SELECT COUNT(*) FROM intention WHERE is_active = 1")
    suspend fun activeCount(): Int

    @Query("SELECT * FROM intention WHERE id = :id")
    suspend fun byId(id: Long): IntentionEntity?

    @Insert
    suspend fun insert(entity: IntentionEntity): Long

    @Query("UPDATE intention SET is_active = :active WHERE id = :id")
    suspend fun setActive(id: Long, active: Boolean): Int

    @Query("DELETE FROM intention WHERE id = :id")
    suspend fun delete(id: Long): Int
}
/**
 * Observed_App row (design "Room entities", R1). The package name is the key, so an app cannot be selected twice.
 * [displayName] is only a label cache. `preferred_intention_id` references an Intention with ON DELETE SET NULL and
 * is indexed (1.10); the Intention repository also clears it on archive. No icon, no usage data is stored.
 */
@Entity(
    tableName = "observed_app",
    foreignKeys = [
        ForeignKey(
            entity = IntentionEntity::class,
            parentColumns = ["id"],
            childColumns = ["preferred_intention_id"],
            onDelete = ForeignKey.SET_NULL,
        ),
    ],
    indices = [Index("preferred_intention_id")],
)
data class ObservedAppEntity(
    @PrimaryKey @ColumnInfo(name = "package_name") val packageName: String,
    @ColumnInfo(name = "display_name") val displayName: String,
    @ColumnInfo(name = "threshold_minutes") val thresholdMinutes: Int,
    @ColumnInfo(name = "preferred_intention_id") val preferredIntentionId: Long?,
    /** B2-H2: false = deselected. The row keeps the configuration; the app is not observed. Rows from before version 6 are observed. */
    @ColumnInfo(name = "observed", defaultValue = "1") val observed: Boolean = true,
) {
    fun toDomain() = ObservedApp(packageName, displayName, thresholdMinutes, preferredIntentionId, observed)

    // Package names and labels are never logged.
    override fun toString(): String = "ObservedAppEntity(threshold=$thresholdMinutes, observed=$observed)"
}

@Dao
interface ObservedAppDao {
    /** OBSERVED apps only (B2-H2): the monitor, the evaluation and the list of selected apps read this. */
    @Query("SELECT * FROM observed_app WHERE observed = 1 ORDER BY package_name")
    fun observeAll(): Flow<List<ObservedAppEntity>>

    /** Observed apps only: a deselected app that keeps its configuration does not count. */
    @Query("SELECT COUNT(*) FROM observed_app WHERE observed = 1")
    fun observeCount(): Flow<Int>

    /** The OBSERVED app with that package, or null if it is unknown or deselected. */
    @Query("SELECT * FROM observed_app WHERE package_name = :packageName AND observed = 1")
    suspend fun byPackage(packageName: String): ObservedAppEntity?

    /** The stored row, observed or deselected. Used by select, which restores a deselected row. */
    @Query("SELECT * FROM observed_app WHERE package_name = :packageName")
    suspend fun anyByPackage(packageName: String): ObservedAppEntity?

    /** Returns the new row id, or -1 if a row for the app exists (nothing changes then). */
    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertIfAbsent(entity: ObservedAppEntity): Long

    /** Deselect (observed = 0) or select again (observed = 1). Never touches the Threshold, the Intention or the name. */
    @Query("UPDATE observed_app SET observed = :observed WHERE package_name = :packageName")
    suspend fun setObserved(packageName: String, observed: Boolean): Int

    /** Removes the row. Not used by deselect (B2-H2); reserved for the uninstall path (1.9). */
    @Query("DELETE FROM observed_app WHERE package_name = :packageName")
    suspend fun delete(packageName: String): Int

    @Query("UPDATE observed_app SET threshold_minutes = :minutes WHERE package_name = :packageName")
    suspend fun setThreshold(packageName: String, minutes: Int): Int

    @Query("UPDATE observed_app SET preferred_intention_id = :intentionId WHERE package_name = :packageName")
    suspend fun setPreferred(packageName: String, intentionId: Long?): Int

    /** Used by the Intention cleaner (1.10): the Threshold stays. */
    @Query("UPDATE observed_app SET preferred_intention_id = NULL WHERE preferred_intention_id = :intentionId")
    suspend fun clearPreferredFor(intentionId: Long): Int
}

/**
 * Space row (design "Room entities", R9). [tokenHash] is the SHA-256 of the tag's random value (32 bytes), never the
 * value itself, and is unique: a tag is registered once. `intention_id` references an Intention with ON DELETE SET NULL
 * and is unique too: an Intention has at most one Space (D22); SQLite allows many NULLs. Archiving an Intention clears
 * the link through the Space cleaner (5.6, 5.7). No times are stored: the Space has no date, and Arrivals are a later table.
 */
@Entity(
    tableName = "space",
    foreignKeys = [
        ForeignKey(
            entity = IntentionEntity::class,
            parentColumns = ["id"],
            childColumns = ["intention_id"],
            onDelete = ForeignKey.SET_NULL,
        ),
    ],
    indices = [Index("token_hash", unique = true), Index("intention_id", unique = true)],
)
class SpaceEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    @ColumnInfo(name = "name") val name: String,
    @ColumnInfo(name = "token_hash") val tokenHash: ByteArray,
    @ColumnInfo(name = "intention_id") val intentionId: Long?,
) {
    fun toDomain() = Space(id, name, intentionId, tokenHash)

    // Space names and hashes are never logged (13.7).
    override fun toString(): String = "SpaceEntity(id=$id, linked=${intentionId != null})"
}

@Dao
interface SpaceDao {
    /** Creation order. */
    @Query("SELECT * FROM space ORDER BY id")
    fun observeAll(): Flow<List<SpaceEntity>>

    @Query("SELECT COUNT(*) FROM space")
    suspend fun count(): Int

    @Query("SELECT * FROM space WHERE id = :id")
    suspend fun byId(id: Long): SpaceEntity?

    @Query("SELECT * FROM space WHERE token_hash = :hash")
    suspend fun byHash(hash: ByteArray): SpaceEntity?

    @Query("SELECT * FROM space WHERE intention_id = :intentionId")
    suspend fun byIntention(intentionId: Long): SpaceEntity?

    @Insert
    suspend fun insert(entity: SpaceEntity): Long

    @Query("UPDATE space SET name = :name WHERE id = :id")
    suspend fun rename(id: Long, name: String): Int

    @Query("UPDATE space SET intention_id = :intentionId WHERE id = :id")
    suspend fun setIntention(id: Long, intentionId: Long?): Int

    /** Deleting the row deletes the hash: the tag then reads as unregistered (9.8, 9.23). */
    @Query("DELETE FROM space WHERE id = :id")
    suspend fun delete(id: Long): Int

    /** Used by the Intention cleaner (5.6, 5.7): the Space stays. */
    @Query("UPDATE space SET intention_id = NULL WHERE intention_id = :intentionId")
    suspend fun clearIntentionFor(intentionId: Long): Int
}

/**
 * Arrival row (design "Room entities", R9, 10.16, DD3, A6). An Arrival records that a registered tag was read: proximity
 * to a Space, never proof of an activity (9.17). It is its own record and can exist without an Invitation.
 *
 * - [spaceId]: the Space, with ON DELETE SET NULL. Deleting a Space keeps the Arrival and its time; a null [spaceId]
 *   is shown as "Space removed" (A6, 9.8). No Space name, token or hash is copied here. (design.md draws "no FK"; task
 *   3.2 asks for SET NULL; SET NULL is used so a deleted Space cannot be confused with a live one.)
 * - [arrivedAtMs]: UTC epoch from the injected Clock at the moment the read was accepted.
 * - [invitationId]: the linked accepted Invitation, with ON DELETE SET NULL (retention may delete the record, the Arrival
 *   stays). UNIQUE: an Invitation links at most one Arrival; SQLite allows many NULLs. NO foreign key to `intention`
 *   (10.14).
 * - [demo]: the Arrival was recorded in Demo_Mode (like `invitation_record.demo`), so the History can mark it.
 */
@Entity(
    tableName = "arrival",
    foreignKeys = [
        ForeignKey(entity = SpaceEntity::class, parentColumns = ["id"], childColumns = ["space_id"], onDelete = ForeignKey.SET_NULL),
        ForeignKey(
            entity = InvitationRecordEntity::class,
            parentColumns = ["id"],
            childColumns = ["invitation_id"],
            onDelete = ForeignKey.SET_NULL,
        ),
    ],
    indices = [Index("space_id"), Index("arrived_at_ms"), Index("invitation_id", unique = true)],
)
data class ArrivalEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    @ColumnInfo(name = "space_id") val spaceId: Long?,
    @ColumnInfo(name = "arrived_at_ms") val arrivedAtMs: Long,
    @ColumnInfo(name = "invitation_id") val invitationId: Long?,
    @ColumnInfo(name = "demo") val demo: Boolean,
)

/** An Arrival as the History reads it (a query row, not a table). The Space name is never logged. */
data class HistoryArrivalRow(
    @ColumnInfo(name = "id") val id: Long,
    @ColumnInfo(name = "at_ms") val atMs: Long,
    @ColumnInfo(name = "demo") val demo: Boolean,
    @ColumnInfo(name = "space_name") val spaceName: String?,
    @ColumnInfo(name = "linked") val linked: Boolean,
    /** Seconds of the CLOSED Rato that started from this Arrival, or null when there is none (an active Rato is not listed). */
    @ColumnInfo(name = "rato_seconds") val ratoSeconds: Long? = null,
    @ColumnInfo(name = "rato_unclosed") val ratoUnclosed: Boolean = false,
    @ColumnInfo(name = "rato_closed") val ratoClosed: Boolean = false,
) {
    override fun toString(): String = "HistoryArrivalRow(id=$id)"
}

/** A closed Rato without an Arrival row, as the History reads it (a query row, not a table). The copies are never logged. */
data class HistoryRatoRow(
    @ColumnInfo(name = "id") val id: Long,
    @ColumnInfo(name = "at_ms") val atMs: Long,
    @ColumnInfo(name = "demo") val demo: Boolean,
    @ColumnInfo(name = "intention_text") val intentionText: String,
    @ColumnInfo(name = "space_name") val spaceName: String?,
    @ColumnInfo(name = "seconds") val seconds: Long?,
    @ColumnInfo(name = "unclosed") val unclosed: Boolean,
) {
    override fun toString(): String = "HistoryRatoRow(id=$id)"
}

/** An ended Invitation record as the History reads it (a query row, not a table). Texts and labels are never logged. */
data class HistoryInvitationRow(
    @ColumnInfo(name = "id") val id: Long,
    @ColumnInfo(name = "at_ms") val atMs: Long,
    @ColumnInfo(name = "demo") val demo: Boolean,
    @ColumnInfo(name = "response") val response: String,
    @ColumnInfo(name = "app_label") val appLabel: String?,
    @ColumnInfo(name = "chosen_id") val chosenId: Long?,
    @ColumnInfo(name = "intention_text") val intentionText: String?,
) {
    override fun toString(): String = "HistoryInvitationRow(id=$id, response=$response)"
}

/** What the local counts need from one Invitation record (10.11). */
data class RecordFactRow(
    @ColumnInfo(name = "response") val response: String?,
    @ColumnInfo(name = "has_chosen") val hasChosen: Boolean,
    @ColumnInfo(name = "published") val published: Boolean,
)

/** An accepted Invitation as the link rule sees it (a query row, not a table). */
data class LinkCandidateRow(
    @ColumnInfo(name = "invitation_id") val invitationId: Long,
    @ColumnInfo(name = "chosen_intention_id") val chosenIntentionId: Long?,
    @ColumnInfo(name = "accepted_at_ms") val acceptedAtMs: Long,
    @ColumnInfo(name = "demo") val demo: Boolean,
    @ColumnInfo(name = "has_arrival") val hasArrival: Boolean,
)

@Dao
interface ArrivalDao {
    @Insert
    suspend fun insert(entity: ArrivalEntity): Long

    @Query("SELECT * FROM arrival WHERE id = :id")
    suspend fun byId(id: Long): ArrivalEntity?

    /** Newest first. */
    @Query("SELECT * FROM arrival ORDER BY arrived_at_ms DESC, id DESC")
    fun observeAll(): Flow<List<ArrivalEntity>>

    @Query("SELECT COUNT(*) FROM arrival")
    suspend fun count(): Int

    /**
     * The History rows (B3 part 2, 10.16, A6): newest first, at most [limit]. The Space name comes from a LEFT JOIN on the
     * id, so an Arrival whose Space was deleted (`space_id` NULL) has a NULL [HistoryArrivalRow.spaceName]. Ids are never
     * reused (AUTOINCREMENT), so a new Space with the same name is another row and never picks up an old Arrival.
     */
    @Query(
        "SELECT a.id AS id, a.arrived_at_ms AS at_ms, a.demo AS demo, s.name AS space_name, " +
            "(a.invitation_id IS NOT NULL) AS linked, r.duration_seconds AS rato_seconds, " +
            "COALESCE(r.unclosed, 0) AS rato_unclosed, (r.id IS NOT NULL) AS rato_closed " +
            "FROM arrival a LEFT JOIN space s ON s.id = a.space_id " +
            // D32-N7: the closed Rato that started from this Arrival adds its time to the row. `arrival_id` is unique, so no
            // Arrival is repeated, and an active Rato (no end yet) is not joined.
            "LEFT JOIN rato r ON r.arrival_id = a.id AND r.ended_at_ms IS NOT NULL " +
            "ORDER BY a.arrived_at_ms DESC, a.id DESC LIMIT :limit",
    )
    fun observeHistoryRows(limit: Int): Flow<List<HistoryArrivalRow>>

    /** Arrivals linked to an Invitation record (10.11). */
    @Query("SELECT COUNT(*) FROM arrival WHERE invitation_id IS NOT NULL")
    suspend fun countLinked(): Int

    @Query("DELETE FROM arrival")
    suspend fun deleteAll(): Int

    /** Arrivals strictly older than [cutoffMs] (retention, 10.8). */
    @Query("DELETE FROM arrival WHERE arrived_at_ms < :cutoffMs")
    suspend fun deleteOlderThan(cutoffMs: Long): Int

    /**
     * Accepted Invitations whose acceptance response (`responded_at_ms`) is at or after [sinceMs]. The domain rule picks the
     * one to link; this only narrows the rows. No package name or Intention text leaves the query.
     */
    @Query(
        "SELECT r.id AS invitation_id, r.chosen_intention_id AS chosen_intention_id, r.responded_at_ms AS accepted_at_ms, " +
            "r.demo AS demo, EXISTS(SELECT 1 FROM arrival a WHERE a.invitation_id = r.id) AS has_arrival " +
            "FROM invitation_record r WHERE r.response = 'accepted' AND r.responded_at_ms IS NOT NULL AND r.responded_at_ms >= :sinceMs",
    )
    suspend fun acceptedSince(sinceMs: Long): List<LinkCandidateRow>
}

/**
 * Monitor checkpoint (design "MonitorCheckpoint", task 3.2/7.3): ONE row (`id` is always 1) written on every monitor tick.
 *
 * - [cursorMs]: Event_Cursor, inclusive start of the next query (D2-N3).
 * - [keysAtCursor]: SHA-256 digests of the events already processed at exactly [cursorMs], comma separated. No package or
 *   class name is stored (13.5).
 * - [trackerState]: open Sessions of Observed_Apps only (start, leave, tolerance flag) and the last event timestamp, as text.
 * - [heartbeatMs]: wall time of the last committed tick, or null. One timestamp, no usage data (4.26).
 *
 * Raw usage events and anything of a non-observed app are never stored. Excluded from backup like the whole database.
 */
@Entity(tableName = "monitor_checkpoint")
data class MonitorCheckpointEntity(
    @PrimaryKey @ColumnInfo(name = "id") val id: Int = SINGLE_ROW,
    @ColumnInfo(name = "cursor_ms") val cursorMs: Long,
    @ColumnInfo(name = "keys_at_cursor") val keysAtCursor: String,
    @ColumnInfo(name = "tracker_state") val trackerState: String,
    @ColumnInfo(name = "heartbeat_ms") val heartbeatMs: Long?,
) {
    // Tracker state holds Observed_App ids: never print the row.
    override fun toString(): String = "MonitorCheckpointEntity(cursorMs=$cursorMs, heartbeat=${heartbeatMs != null})"

    companion object {
        const val SINGLE_ROW = 1
    }
}

@Dao
interface MonitorCheckpointDao {
    @Query("SELECT * FROM monitor_checkpoint WHERE id = 1")
    suspend fun load(): MonitorCheckpointEntity?

    @Query("SELECT heartbeat_ms FROM monitor_checkpoint WHERE id = 1")
    suspend fun heartbeat(): Long?

    /** Replaces the single row in one statement. */
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entity: MonitorCheckpointEntity)
}

/**
 * Invitation record (design "Room entities", R10, DD5). Written PENDING (`response` NULL) in the same transaction that
 * advances `limit_state`; the response, the publication time and the notification id are filled in later.
 *
 * - [sessionKey]: SHA-256 digest of the Observed_App id and the Session start, UNIQUE. This index makes a second
 *   Invitation for the same Session impossible even after a process restart (4.5, 4.7, DD2).
 * - [decidedAtMs]: UTC epoch of the decision; [localDay]: ISO local date at that instant, never recomputed (8.12, CL8).
 * - [packageName]: the Observed_App of 10.1 (design: the name is resolved on screen; the key is never logged).
 * - [offeredIntentionId], [chosenIntentionId]: references, never a copy of the text (10.2). NO foreign key on purpose
 *   (design, 10.14): a deleted Intention leaves the id dangling and the History shows "Intention deleted"; ids are
 *   never reused (AUTOINCREMENT), so the id cannot point at another Intention later.
 * - [response]: accepted, not_now, later, ignored, not_delivered, closed_no_intention; NULL while pending.
 * - [publishedAtMs], [respondedAtMs], [notificationId]: technical columns (B2b fills the first and the last).
 * - [sessionStartedAtMs]: the Session start event time. "Threshold reached" = start + Threshold seconds; the delay to
 *   [publishedAtMs] is computed offline (`publicationDelayMs`). No other usage data is stored.
 *
 * Skip results are never stored (6.12, 10.17).
 */
@Entity(
    tableName = "invitation_record",
    indices = [Index("session_key", unique = true), Index("decided_at_ms")],
)
data class InvitationRecordEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    @ColumnInfo(name = "session_key") val sessionKey: String,
    @ColumnInfo(name = "decided_at_ms") val decidedAtMs: Long,
    @ColumnInfo(name = "local_day") val localDay: String,
    @ColumnInfo(name = "package_name") val packageName: String,
    @ColumnInfo(name = "session_duration_seconds") val sessionDurationSeconds: Long,
    /** Session start event time (wall clock), nullable. With the Threshold it gives the publication delay offline. */
    @ColumnInfo(name = "session_started_at_ms") val sessionStartedAtMs: Long?,
    @ColumnInfo(name = "offered_intention_id") val offeredIntentionId: Long,
    @ColumnInfo(name = "chosen_intention_id") val chosenIntentionId: Long?,
    @ColumnInfo(name = "response") val response: String?,
    @ColumnInfo(name = "demo") val demo: Boolean,
    @ColumnInfo(name = "published_at_ms") val publishedAtMs: Long?,
    @ColumnInfo(name = "responded_at_ms") val respondedAtMs: Long?,
    @ColumnInfo(name = "notification_id") val notificationId: Int?,
) {
    // Package names are never logged.
    override fun toString(): String = "InvitationRecordEntity(id=$id, response=$response, demo=$demo)"
}

@Dao
interface InvitationRecordDao {
    /** Returns the new row id, or -1 when the Session already has a record (unique `session_key`; nothing changes). */
    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertIfAbsent(entity: InvitationRecordEntity): Long

    @Query("SELECT COUNT(*) FROM invitation_record WHERE session_key = :sessionKey")
    suspend fun countForSession(sessionKey: String): Int

    @Query("SELECT * FROM invitation_record WHERE id = :id")
    suspend fun byId(id: Long): InvitationRecordEntity?

    /** Newest first (10.3). */
    @Query("SELECT * FROM invitation_record ORDER BY decided_at_ms DESC, id DESC")
    fun observeAll(): Flow<List<InvitationRecordEntity>>

    @Query("SELECT COUNT(*) FROM invitation_record")
    suspend fun count(): Int

    /**
     * The ENDED Invitation records for the History (B3 part 2): newest first, at most [limit]. A pending record (no response
     * yet) is not an ended Invitation and is not listed. The app label comes from the Person's own Observed_App row (the key
     * is never selected); the chosen Intention text comes from a LEFT JOIN on the id, so a deleted Intention gives NULL text.
     */
    @Query(
        "SELECT r.id AS id, r.decided_at_ms AS at_ms, r.demo AS demo, r.response AS response, o.display_name AS app_label, " +
            "r.chosen_intention_id AS chosen_id, i.text AS intention_text FROM invitation_record r " +
            "LEFT JOIN observed_app o ON o.package_name = r.package_name LEFT JOIN intention i ON i.id = r.chosen_intention_id " +
            "WHERE r.response IS NOT NULL ORDER BY r.decided_at_ms DESC, r.id DESC LIMIT :limit",
    )
    fun observeHistoryRows(limit: Int): Flow<List<HistoryInvitationRow>>

    /** Every record's counting facts (10.11). A projection of three columns: no package name, no text. */
    @Query("SELECT response AS response, (chosen_intention_id IS NOT NULL) AS has_chosen, (published_at_ms IS NOT NULL) AS published FROM invitation_record")
    suspend fun recordFacts(): List<RecordFactRow>

    /** Ended records only: a pending record is a live Invitation and keeps its Session key (4.5). */
    @Query("DELETE FROM invitation_record WHERE response IS NOT NULL")
    suspend fun deleteEnded(): Int

    /**
     * Ended records strictly older than [cutoffMs] (retention, 10.8), except those whose Session key is in [protectedKeys]
     * (a Session that is still open must not lose its unique key, 4.5).
     */
    @Query("DELETE FROM invitation_record WHERE response IS NOT NULL AND decided_at_ms < :cutoffMs AND session_key NOT IN (:protectedKeys)")
    suspend fun deleteEndedOlderThan(cutoffMs: Long, protectedKeys: List<String>): Int

    /** Only a pending, unpublished row can be marked published. */
    @Query(
        "UPDATE invitation_record SET published_at_ms = :atMs, notification_id = :notificationId " +
            "WHERE id = :id AND response IS NULL AND published_at_ms IS NULL",
    )
    suspend fun markPublished(id: Long, notificationId: Int, atMs: Long): Int

    /** Published records that still have no response (reconciliation input). */
    @Query("SELECT * FROM invitation_record WHERE response IS NULL AND notification_id IS NOT NULL AND published_at_ms IS NOT NULL")
    suspend fun pendingPublished(): List<InvitationRecordEntity>

    /** Only the first response is kept (`response IS NULL`), so a late or repeated callback changes nothing. */
    @Query(
        "UPDATE invitation_record SET response = :response, chosen_intention_id = :chosenIntentionId, " +
            "responded_at_ms = :atMs WHERE id = :id AND response IS NULL",
    )
    suspend fun finalize(id: Long, response: String, chosenIntentionId: Long?, atMs: Long): Int
}

/**
 * LimitState (design "LimitState", 13.6): ONE row (`id` is always 1). Mirrors the domain `LimitsState`. It changes in
 * the same transaction as the Invitation record (DD5), so deleting the History cannot reset a counter (RN10).
 * Date keys are ISO local dates the counters refer to. No row means the empty state.
 */
@Entity(tableName = "limit_state")
data class LimitStateEntity(
    @PrimaryKey @ColumnInfo(name = "id") val id: Int = SINGLE_ROW,
    @ColumnInfo(name = "daily_count") val dailyCount: Int,
    @ColumnInfo(name = "daily_date_key") val dailyDateKey: String?,
    @ColumnInfo(name = "consecutive_rejections") val consecutiveRejections: Int,
    @ColumnInfo(name = "rejections_date_key") val rejectionsDateKey: String?,
    @ColumnInfo(name = "paused_until_ms") val pausedUntilMs: Long?,
    @ColumnInfo(name = "last_offered_intention_id") val lastOfferedIntentionId: Long?,
) {
    companion object {
        const val SINGLE_ROW = 1
    }
}

@Dao
interface LimitStateDao {
    @Query("SELECT * FROM limit_state WHERE id = 1")
    suspend fun load(): LimitStateEntity?

    /** Only the Pause end of the normal row (null: no row or no Pause). Home shows it (8.13). */
    @Query("SELECT paused_until_ms FROM limit_state WHERE id = 1")
    fun observePausedUntil(): kotlinx.coroutines.flow.Flow<Long?>

    /** Replaces the single row in one statement. */
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entity: LimitStateEntity)
}

/**
 * Demo LimitState (version 8; owner approval 21 Nov 2026): ONE row (`id` is always 1) with the same columns as `limit_state`,
 * kept in its own table so the normal row is never read, written or reset by anything Demo. Invitations decided while
 * Demo_Mode is on read and write only this row; "Reset demo limits" deletes only this row. No row means the empty state.
 * Date keys are ISO local dates. Excluded from backup like the whole database.
 */
@Entity(tableName = "demo_limit_state")
data class DemoLimitStateEntity(
    @PrimaryKey @ColumnInfo(name = "id") val id: Int = SINGLE_ROW,
    @ColumnInfo(name = "daily_count") val dailyCount: Int,
    @ColumnInfo(name = "daily_date_key") val dailyDateKey: String?,
    @ColumnInfo(name = "consecutive_rejections") val consecutiveRejections: Int,
    @ColumnInfo(name = "rejections_date_key") val rejectionsDateKey: String?,
    @ColumnInfo(name = "paused_until_ms") val pausedUntilMs: Long?,
    @ColumnInfo(name = "last_offered_intention_id") val lastOfferedIntentionId: Long?,
) {
    companion object {
        const val SINGLE_ROW = 1
    }
}

@Dao
interface DemoLimitStateDao {
    @Query("SELECT * FROM demo_limit_state WHERE id = 1")
    suspend fun load(): DemoLimitStateEntity?

    /** Replaces the single row in one statement. */
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entity: DemoLimitStateEntity)

    /** "Reset demo limits": removes the Demo row (the empty state). It never names another table. */
    @Query("DELETE FROM demo_limit_state")
    suspend fun clear(): Int
}

/**
 * Rato row (D32, requirement 18; version 9). Time the Person chose to spend at a Space or with an Intention. It records
 * time only: it never proves an activity (9.17). A Rato is NOT a usage Session of an Observed_App.
 *
 * - [endedAtMs] NULL means active. At most one active row exists; Room has no partial unique index, so [RatoDao.startIfNoneActive]
 *   checks and writes inside one transaction (18.3).
 * - [durationSeconds]: `max(0, end - start)`, set when the Rato ends. For an automatic close it is 43 200 (D32-N9).
 * - [startedBy]: NFC or MANUAL. [endedBy]: NFC, MANUAL or AUTO_CAP; NULL while active. [unclosed]: 1 when FUGA closed it at 12 h.
 * - [intentionId]: a reference WITHOUT a foreign key (10.14): ids are never reused. [spaceId] and [arrivalId] use ON DELETE SET NULL
 *   (deleting either keeps the Rato). [arrivalId] is UNIQUE: an Arrival offered at most one Rato.
 * - The two snapshots are copies taken at the start (D32-N14). They are erased only by "Delete history" or by the 90-day
 *   retention, and are never logged.
 * - [demo]: the Demo flag of the Arrival that started it, or the Demo_Mode in effect for a manual start (D32-N15).
 */
@Entity(
    tableName = "rato",
    foreignKeys = [
        ForeignKey(entity = SpaceEntity::class, parentColumns = ["id"], childColumns = ["space_id"], onDelete = ForeignKey.SET_NULL),
        ForeignKey(entity = ArrivalEntity::class, parentColumns = ["id"], childColumns = ["arrival_id"], onDelete = ForeignKey.SET_NULL),
    ],
    indices = [Index("started_at_ms"), Index("ended_at_ms"), Index("space_id"), Index("arrival_id", unique = true)],
)
data class RatoEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    @ColumnInfo(name = "started_at_ms") val startedAtMs: Long,
    @ColumnInfo(name = "ended_at_ms") val endedAtMs: Long?,
    @ColumnInfo(name = "duration_seconds") val durationSeconds: Long?,
    @ColumnInfo(name = "started_by") val startedBy: String,
    @ColumnInfo(name = "ended_by") val endedBy: String?,
    @ColumnInfo(name = "unclosed", defaultValue = "0") val unclosed: Boolean = false,
    @ColumnInfo(name = "intention_id") val intentionId: Long?,
    @ColumnInfo(name = "space_id") val spaceId: Long?,
    @ColumnInfo(name = "arrival_id") val arrivalId: Long?,
    @ColumnInfo(name = "intention_text_snapshot") val intentionTextSnapshot: String,
    @ColumnInfo(name = "space_name_snapshot") val spaceNameSnapshot: String?,
    @ColumnInfo(name = "demo") val demo: Boolean,
) {
    // The snapshots are Intention text and Space names: never logged.
    override fun toString(): String = "RatoEntity(id=$id, active=${endedAtMs == null}, unclosed=$unclosed, demo=$demo)"
}

@Dao
abstract class RatoDao {
    /** The active Rato (the newest if a corrupt state ever had two), or null. */
    @Query("SELECT * FROM rato WHERE ended_at_ms IS NULL ORDER BY started_at_ms DESC, id DESC LIMIT 1")
    abstract suspend fun active(): RatoEntity?

    @Query("SELECT * FROM rato WHERE ended_at_ms IS NULL ORDER BY started_at_ms DESC, id DESC LIMIT 1")
    abstract fun observeActive(): Flow<RatoEntity?>

    /** Every active row, newest first (normally zero or one). */
    @Query("SELECT * FROM rato WHERE ended_at_ms IS NULL ORDER BY started_at_ms DESC, id DESC")
    abstract suspend fun allActive(): List<RatoEntity>

    @Query("SELECT * FROM rato WHERE id = :id")
    abstract suspend fun byId(id: Long): RatoEntity?

    @Query("SELECT COUNT(*) FROM rato")
    abstract suspend fun count(): Int

    @Insert
    abstract suspend fun insert(entity: RatoEntity): Long

    /** Closes only a row that is still active, so a repeated close changes nothing. */
    @Query(
        "UPDATE rato SET ended_at_ms = :endedAtMs, duration_seconds = :durationSeconds, ended_by = :endedBy, unclosed = :unclosed " +
            "WHERE id = :id AND ended_at_ms IS NULL",
    )
    abstract suspend fun close(id: Long, endedAtMs: Long, durationSeconds: Long, endedBy: String, unclosed: Boolean): Int

    /**
     * The one-active-Rato rule (18.3): ONE transaction that checks and writes. Returns the new row id, or -1 when a Rato is
     * already active (nothing is written). SQLite serializes writers, so two concurrent starts end with one row.
     */
    @Transaction
    open suspend fun startIfNoneActive(entity: RatoEntity): Long = if (active() != null) -1L else insert(entity)

    /**
     * The History rows of Ratos that have NO Arrival row (D32-N7): started by hand, or their Arrival was removed by the
     * retention. A closed Rato with an Arrival shows through that Arrival's row. The active Rato is not listed (18.14). Newest
     * first by start. The texts are the copies taken at the start (D32-N14).
     */
    @Query(
        "SELECT id, started_at_ms AS at_ms, demo, intention_text_snapshot AS intention_text, " +
            "space_name_snapshot AS space_name, duration_seconds AS seconds, unclosed " +
            "FROM rato WHERE ended_at_ms IS NOT NULL AND arrival_id IS NULL " +
            "ORDER BY started_at_ms DESC, id DESC LIMIT :limit",
    )
    abstract fun observeHistoryRows(limit: Int): Flow<List<HistoryRatoRow>>

    /** "Delete history" (10.7): every CLOSED Rato. The active one stays. */
    @Query("DELETE FROM rato WHERE ended_at_ms IS NOT NULL")
    abstract suspend fun deleteClosed(): Int

    /** Retention (10.8): closed Ratos that started strictly before [cutoffMs]. The active one is never purged. */
    @Query("DELETE FROM rato WHERE ended_at_ms IS NOT NULL AND started_at_ms < :cutoffMs")
    abstract suspend fun deleteClosedOlderThan(cutoffMs: Long): Int
}
/**
 * The app database (task 2.4 / 3.2). Version 2 adds the Observed_App table (Increment E); version 3 adds the Space
 * table (Increment F, F1); version 4 adds the single-row monitor checkpoint (B1); version 5 adds the Invitation record
 * and the single-row limit state (B2a); version 6 adds `observed_app.observed` (B2-H2, deselect keeps the configuration); version 7 adds the `arrival` table (B3); version 8 adds the separate `demo_limit_state` table (Demo limits profile); version 9 adds the `rato` table (D32). The schema is exported to `app/schemas`.
 * There is no destructive fallback: a missing Migration fails loudly instead of erasing data (13.8).
 */
@Database(
    entities = [
        IntentionEntity::class, ObservedAppEntity::class, SpaceEntity::class, MonitorCheckpointEntity::class,
        InvitationRecordEntity::class, LimitStateEntity::class, ArrivalEntity::class, DemoLimitStateEntity::class,
        RatoEntity::class,
    ],
    version = 9,
    exportSchema = true,
)
abstract class FugaDatabase : RoomDatabase() {
    abstract fun intentions(): IntentionDao
    abstract fun observedApps(): ObservedAppDao
    abstract fun spaces(): SpaceDao
    abstract fun monitorCheckpoint(): MonitorCheckpointDao
    abstract fun invitations(): InvitationRecordDao
    abstract fun limitState(): LimitStateDao
    abstract fun arrivals(): ArrivalDao
    abstract fun demoLimitState(): DemoLimitStateDao
    abstract fun ratos(): RatoDao

    companion object {
        const val NAME = "fuga.db"

        /** Version 1 (Intentions) to 2 (Observed_Apps). Existing Intentions are untouched. */
        val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS `observed_app` (`package_name` TEXT NOT NULL, " +
                        "`display_name` TEXT NOT NULL, `threshold_minutes` INTEGER NOT NULL, " +
                        "`preferred_intention_id` INTEGER, PRIMARY KEY(`package_name`), " +
                        "FOREIGN KEY(`preferred_intention_id`) REFERENCES `intention`(`id`) " +
                        "ON UPDATE NO ACTION ON DELETE SET NULL )",
                )
                db.execSQL(
                    "CREATE INDEX IF NOT EXISTS `index_observed_app_preferred_intention_id` " +
                        "ON `observed_app` (`preferred_intention_id`)",
                )
            }
        }

        /** Version 2 to 3 (Spaces). Intentions and Observed_Apps are untouched; the new table starts empty. */
        val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS `space` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
                        "`name` TEXT NOT NULL, `token_hash` BLOB NOT NULL, `intention_id` INTEGER, " +
                        "FOREIGN KEY(`intention_id`) REFERENCES `intention`(`id`) " +
                        "ON UPDATE NO ACTION ON DELETE SET NULL )",
                )
                db.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS `index_space_token_hash` ON `space` (`token_hash`)")
                db.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS `index_space_intention_id` ON `space` (`intention_id`)")
            }
        }

        /** Version 3 to 4 (monitor checkpoint). Existing tables are untouched; the new table starts empty (no row = first run). */
        val MIGRATION_3_4 = object : Migration(3, 4) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS `monitor_checkpoint` (`id` INTEGER NOT NULL, " +
                        "`cursor_ms` INTEGER NOT NULL, `keys_at_cursor` TEXT NOT NULL, `tracker_state` TEXT NOT NULL, " +
                        "`heartbeat_ms` INTEGER, PRIMARY KEY(`id`))",
                )
            }
        }

        /**
         * Version 4 to 5 (Invitation record, limit state). Existing tables are untouched; both new tables start empty
         * (no limit_state row = empty counters, no record = no History).
         */
        val MIGRATION_4_5 = object : Migration(4, 5) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS `invitation_record` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
                        "`session_key` TEXT NOT NULL, `decided_at_ms` INTEGER NOT NULL, `local_day` TEXT NOT NULL, " +
                        "`package_name` TEXT NOT NULL, `session_duration_seconds` INTEGER NOT NULL, " +
                        "`session_started_at_ms` INTEGER, `offered_intention_id` INTEGER NOT NULL, `chosen_intention_id` INTEGER, `response` TEXT, " +
                        "`demo` INTEGER NOT NULL, `published_at_ms` INTEGER, `responded_at_ms` INTEGER, " +
                        "`notification_id` INTEGER)",
                )
                db.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS `index_invitation_record_session_key` ON `invitation_record` (`session_key`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_invitation_record_decided_at_ms` ON `invitation_record` (`decided_at_ms`)")
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS `limit_state` (`id` INTEGER NOT NULL, `daily_count` INTEGER NOT NULL, " +
                        "`daily_date_key` TEXT, `consecutive_rejections` INTEGER NOT NULL, `rejections_date_key` TEXT, " +
                        "`paused_until_ms` INTEGER, `last_offered_intention_id` INTEGER, PRIMARY KEY(`id`))",
                )
            }
        }

        /**
         * Version 5 to 6 (B2-H2): `observed_app.observed`. Every existing row is an observed app (DEFAULT 1), so nothing
         * changes for the Person; a deselected app now keeps its row with `observed = 0`.
         */
        val MIGRATION_5_6 = object : Migration(5, 6) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE `observed_app` ADD COLUMN `observed` INTEGER NOT NULL DEFAULT 1")
            }
        }

        /**
         * Version 6 to 7 (B3, Arrival): the `arrival` table. Existing tables are untouched; the new table starts empty.
         * Space and Invitation references use ON DELETE SET NULL, so deleting either keeps the Arrival (A6, 9.8).
         */
        val MIGRATION_6_7 = object : Migration(6, 7) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS `arrival` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
                        "`space_id` INTEGER, `arrived_at_ms` INTEGER NOT NULL, `invitation_id` INTEGER, `demo` INTEGER NOT NULL, " +
                        "FOREIGN KEY(`space_id`) REFERENCES `space`(`id`) ON UPDATE NO ACTION ON DELETE SET NULL , " +
                        "FOREIGN KEY(`invitation_id`) REFERENCES `invitation_record`(`id`) ON UPDATE NO ACTION ON DELETE SET NULL )",
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_arrival_space_id` ON `arrival` (`space_id`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_arrival_arrived_at_ms` ON `arrival` (`arrived_at_ms`)")
                db.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS `index_arrival_invitation_id` ON `arrival` (`invitation_id`)")
            }
        }

        /**
         * Version 7 to 8 (Demo limits profile): the separate `demo_limit_state` table. It only creates a new empty table
         * (no row = the empty Demo state): `limit_state` and every other table are not read, altered or copied, so the
         * normal limit row stays byte-identical.
         */
        val MIGRATION_7_8 = object : Migration(7, 8) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS `demo_limit_state` (`id` INTEGER NOT NULL, `daily_count` INTEGER NOT NULL, " +
                        "`daily_date_key` TEXT, `consecutive_rejections` INTEGER NOT NULL, `rejections_date_key` TEXT, " +
                        "`paused_until_ms` INTEGER, `last_offered_intention_id` INTEGER, PRIMARY KEY(`id`))",
                )
            }
        }

        /**
         * Version 8 to 9 (Rato, D32): the `rato` table and its indices. It only creates a new empty table (no row = no Rato):
         * no other table is read, altered or copied, so `limit_state`, `demo_limit_state`, `arrival` and every existing row stay
         * byte-identical. No destructive step.
         */
        val MIGRATION_8_9 = object : Migration(8, 9) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS `rato` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
                        "`started_at_ms` INTEGER NOT NULL, `ended_at_ms` INTEGER, `duration_seconds` INTEGER, " +
                        "`started_by` TEXT NOT NULL, `ended_by` TEXT, `unclosed` INTEGER NOT NULL DEFAULT 0, " +
                        "`intention_id` INTEGER, `space_id` INTEGER, `arrival_id` INTEGER, " +
                        "`intention_text_snapshot` TEXT NOT NULL, `space_name_snapshot` TEXT, `demo` INTEGER NOT NULL, " +
                        "FOREIGN KEY(`space_id`) REFERENCES `space`(`id`) ON UPDATE NO ACTION ON DELETE SET NULL , " +
                        "FOREIGN KEY(`arrival_id`) REFERENCES `arrival`(`id`) ON UPDATE NO ACTION ON DELETE SET NULL )",
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_rato_started_at_ms` ON `rato` (`started_at_ms`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_rato_ended_at_ms` ON `rato` (`ended_at_ms`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_rato_space_id` ON `rato` (`space_id`)")
                db.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS `index_rato_arrival_id` ON `rato` (`arrival_id`)")
            }
        }
        val ALL_MIGRATIONS: Array<Migration> =
            arrayOf(
                MIGRATION_1_2, MIGRATION_2_3, MIGRATION_3_4, MIGRATION_4_5, MIGRATION_5_6, MIGRATION_6_7, MIGRATION_7_8,
                MIGRATION_8_9,
            )

        fun build(context: Context, name: String = NAME): FugaDatabase =
            Room.databaseBuilder(context.applicationContext, FugaDatabase::class.java, name)
                .addMigrations(*ALL_MIGRATIONS)
                .build()
    }
}

