package app.fuga.domain.invitation

import app.fuga.domain.support.propRandom
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertThrows
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

/** Which pending published Invitations are closed as "ignored" (design "reconcilePending", 7.17, 7.18). */
class ReconciliationTest {
    private val now = 1_000_000L
    private val grace = 10_000L

    private fun row(id: Long, publishedAt: Long = now - 60_000) = PendingPublished(id, InvitationNotificationIds.of(id), publishedAt)

    @Test
    fun aRowWhoseNotificationIsGoneIsIgnored() {
        assertEquals(listOf(1L), Reconciliation.toIgnore(listOf(row(1)), emptySet(), now, grace))
    }

    @Test
    fun aRowWhoseNotificationIsStillShownIsNeverTouched() {
        val r = row(1)
        assertEquals(emptyList<Long>(), Reconciliation.toIgnore(listOf(r), setOf(r.notificationId), now, grace))
    }

    @Test
    fun idsFugaDidNotPostAreIgnored() {
        // 0 is the system group summary, 1 the service notification, 7 an unrelated id: none of them matches a row.
        val r = row(5)
        assertEquals(emptyList<Long>(), Reconciliation.toIgnore(listOf(r), setOf(0, 1, 7, r.notificationId), now, grace))
        assertEquals(listOf(5L), Reconciliation.toIgnore(listOf(r), setOf(0, 1, 7), now, grace))
    }

    @Test
    fun aRowPublishedWithinTheGracePeriodIsLeftAlone() {
        assertEquals(emptyList<Long>(), Reconciliation.toIgnore(listOf(row(1, now - 9_999)), emptySet(), now, grace))
        assertEquals(listOf(1L), Reconciliation.toIgnore(listOf(row(1, now - 10_000)), emptySet(), now, grace))
    }

    @Test
    fun aProtectedRecordWhoseOptionsScreenIsOpenIsLeftAlone() {
        assertEquals(listOf(2L), Reconciliation.toIgnore(listOf(row(1), row(2)), emptySet(), now, grace, protectedRecordIds = setOf(1)))
    }

    @Test
    fun notificationIdsAreStablePositiveAndNeverTheGroupSummaryOrTheService() {
        assertEquals(InvitationNotificationIds.of(42), InvitationNotificationIds.of(42))
        assertTrue(InvitationNotificationIds.of(1) >= InvitationNotificationIds.MIN_ID)
        assertTrue(InvitationNotificationIds.MIN_ID > InvitationNotificationIds.SERVICE_ID)
        assertThrows(IllegalArgumentException::class.java) { InvitationNotificationIds.of(0) }
    }

    // Feature: fuga-mvp, reconciliation: the selection is a pure function of rows, active ids, time and grace.
    // **Validates: Requirements 7.17, 7.18**
    @Test
    fun property_reconciliationClosesExactlyTheGoneOldUnprotectedRows() = propRandom { r ->
        val rows = (1L..r.nextLong(1, 12)).map { id -> row(id, now - r.nextLong(0, 40_000)) }
        val shown = rows.filter { r.nextBoolean() }.map { it.notificationId }.toSet() + setOf(0, 1, r.nextInt(2, 900))
        val protected = rows.filter { r.nextInt(4) == 0 }.map { it.recordId }.toSet()
        val got = Reconciliation.toIgnore(rows, shown, now, grace, protected)
        val expected = rows.filter { it.notificationId !in shown && it.recordId !in protected && now - it.publishedAtMs >= grace }.map { it.recordId }
        assertEquals(expected, got)
        // Never a record whose notification is shown, never a protected one.
        assertTrue(got.none { id -> rows.first { it.recordId == id }.notificationId in shown })
        assertTrue(got.none { it in protected })
    }

    // **Validates: Requirements 7.18**
    @Test
    fun property_notificationIdsAreUniqueAndOutsideTheReservedIds() = propRandom { r ->
        val a = r.nextLong(1, 5_000_000)
        val b = r.nextLong(1, 5_000_000)
        val ia = InvitationNotificationIds.of(a)
        assertTrue(ia >= InvitationNotificationIds.MIN_ID)
        assertTrue(ia.toLong() * 8 + 4 < Int.MAX_VALUE) // request codes `id * 8 + slot` fit an Int
        if (a != b) assertTrue(ia != InvitationNotificationIds.of(b))
    }
}
