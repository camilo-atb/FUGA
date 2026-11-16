package app.fuga.domain.invitation

/** A published Invitation with no response, as the reconciliation sees it. No text, no names. */
data class PendingPublished(val recordId: Long, val notificationId: Int, val publishedAtMs: Long)

/**
 * Which pending published Invitations to close as "ignored" (design "reconcilePending", 7.17, 7.18). Pure: the caller
 * supplies the rows, the notification ids the system lists, the instant and the grace period.
 *
 * A row is closed when its notification id is NOT among [activeNotificationIds] and its publication is older than
 * [graceMs] (the post is asynchronous, so a very recent row may not be listed yet). Rows in [protectedRecordIds]
 * (an options screen is open for them) are left alone. Ids FUGA did not post (the auto-group summary id 0, the service
 * notification) never match a row and are never acted on: only ids of the given rows decide anything.
 */
object Reconciliation {
    fun toIgnore(
        rows: List<PendingPublished>,
        activeNotificationIds: Set<Int>,
        nowMs: Long,
        graceMs: Long,
        protectedRecordIds: Set<Long> = emptySet(),
    ): List<Long> = rows
        .filter { it.recordId !in protectedRecordIds }
        .filter { it.notificationId !in activeNotificationIds }
        .filter { nowMs - it.publishedAtMs >= graceMs }
        .map { it.recordId }
}

/** Notification id of an Invitation record (10.1 `notification_id`): stable, positive, never the service id (1). */
object InvitationNotificationIds {
    /** The service notification id (fixed, `MonitorService`). */
    const val SERVICE_ID = 1

    /**
     * Record ids start at 1 and are never reused. The result is at least [MIN_ID], so ids 0 (the system group summary)
     * and 1 (the service notification) are never produced. The range keeps `id * 8 + slot` inside an Int (request codes).
     */
    fun of(recordId: Long): Int {
        require(recordId > 0) { "record id must be positive" }
        val folded = (recordId % MODULUS).toInt()
        return folded + MIN_ID
    }

    const val MIN_ID = 1_000
    private const val MODULUS = 100_000_000L
}
