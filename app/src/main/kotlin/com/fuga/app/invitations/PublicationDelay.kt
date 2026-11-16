package com.fuga.app.invitations

import com.fuga.app.data.repo.InvitationRecord

/**
 * Delay between "Threshold reached" and the publication of the notification, in milliseconds (owner measurement,
 * 7.1 target 2 s). Threshold reached = Session start event time + Threshold; publication = `published_at_ms`.
 * Null when the record has no Session start (older rows) or was never published. Pure: used by tests and the
 * validation sheet only. The Threshold is the one in effect at the decision (15 s in Demo_Mode).
 *
 * The polling latency is included on purpose: the loop sees the Threshold at the next tick, then decides and publishes.
 */
fun publicationDelayMs(record: InvitationRecord, thresholdSeconds: Long): Long? {
    val start = record.sessionStartedAtMs ?: return null
    val published = record.publishedAtMs ?: return null
    return published - (start + thresholdSeconds * 1_000L)
}
