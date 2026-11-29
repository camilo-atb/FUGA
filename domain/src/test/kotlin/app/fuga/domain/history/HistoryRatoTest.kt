package app.fuga.domain.history

import app.fuga.domain.model.UserResponse
import app.fuga.domain.rato.RatoDisplay
import app.fuga.domain.support.propRandom
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

/**
 * The Rato in the History (task 20.9; requirements 18.14, 18.15, 18.18, 10.16; D32-N7, N9, N14): the time of a row, the merge
 * order with a third kind, and that nothing is lost or duplicated.
 */
class HistoryRatoTest {
    private fun inv(id: Long, at: Long) =
        HistoryEntry.Invitation(id, at, false, UserResponse.ACCEPTED, HistoryApp.Unknown, HistoryIntention.None)

    private fun arr(id: Long, at: Long, rato: HistoryRatoTime? = null) =
        HistoryEntry.Arrival(id, at, false, HistorySpace.Named("Desk"), false, rato)

    private fun rato(id: Long, at: Long, time: HistoryRatoTime = HistoryRatoTime.Closed(RatoDisplay.Minutes(5))) =
        HistoryEntry.RatoEntry(id, at, false, "Read", null, time)

    private fun key(e: HistoryEntry) = when (e) {
        is HistoryEntry.Arrival -> "A"
        is HistoryEntry.RatoEntry -> "R"
        is HistoryEntry.Invitation -> "I"
    } + e.id

    // ---- the time of a row

    @Test
    fun anUnclosedRatoIsUnfinishedAndNeverCarriesTheTwelveHours() {
        assertEquals(HistoryRatoTime.Unfinished, HistoryRatoTime.of(durationSeconds = 43_200, unclosed = true))
        assertEquals(HistoryRatoTime.Unfinished, HistoryRatoTime.of(durationSeconds = null, unclosed = true))
    }

    @Test
    fun aClosedRatoShowsWholeMinutesAndLessThanOneMinuteBelowSixtySeconds() {
        assertEquals(HistoryRatoTime.Closed(RatoDisplay.LessThanOneMinute), HistoryRatoTime.of(59, false))
        assertEquals(HistoryRatoTime.Closed(RatoDisplay.Minutes(1)), HistoryRatoTime.of(60, false))
        assertEquals(HistoryRatoTime.Closed(RatoDisplay.Minutes(42)), HistoryRatoTime.of(42 * 60L + 59, false))
        assertEquals(HistoryRatoTime.Closed(RatoDisplay.HoursMinutes(1, 5)), HistoryRatoTime.of(65 * 60L, false))
        assertEquals(HistoryRatoTime.Closed(RatoDisplay.LessThanOneMinute), HistoryRatoTime.of(0, false))
    }

    @Test
    fun anActiveRatoHasNoTimeAndNoRow() {
        // The repository never lists an active Rato; the domain helper treats a missing duration of a closed one as less than a minute.
        assertEquals(HistoryRatoTime.Closed(RatoDisplay.LessThanOneMinute), HistoryRatoTime.of(null, false))
    }

    // ---- redaction

    @Test
    fun theRatoEntryNeverPrintsTheIntentionOrTheSpace() {
        val text = HistoryEntry.RatoEntry(1, 1, false, "private words", "private place", HistoryRatoTime.Unfinished).toString()
        assertFalse(text.contains("private"))
    }

    // ---- merge order with three kinds

    @Test
    fun equalTimesGoArrivalThenRatoThenInvitationThenTheHigherIdFirst() {
        val merged = HistoryMerger.merge(
            invitations = listOf(inv(1, 100), inv(2, 100)),
            arrivals = listOf(arr(1, 100), arr(2, 100)),
            ratos = listOf(rato(1, 100), rato(2, 100)),
        )
        assertEquals(listOf("A2", "A1", "R2", "R1", "I2", "I1"), merged.map(::key))
    }

    @Test
    fun theCapKeepsTheNewestAcrossAllThreeKinds() {
        val merged = HistoryMerger.merge(
            invitations = listOf(inv(1, 10)),
            arrivals = listOf(arr(1, 30)),
            ratos = listOf(rato(1, 20), rato(2, 40)),
            limit = 3,
        )
        assertEquals(listOf("R2", "A1", "R1"), merged.map(::key))
    }

    @Test
    fun withoutRatosTheMergeIsTheOldOne() {
        val merged = HistoryMerger.merge(listOf(inv(1, 100)), listOf(arr(1, 100)))
        assertEquals(listOf("A1", "I1"), merged.map(::key))
    }

    @Test
    fun mergeLosesNothingDuplicatesNothingAndIgnoresInputOrder() = propRandom { r ->
        val invs = (1..r.nextInt(0, 20)).map { inv(it.toLong(), r.nextLong(0, 8)) }
        val arrs = (1..r.nextInt(0, 20)).map { arr(it.toLong(), r.nextLong(0, 8)) }
        val ratos = (1..r.nextInt(0, 20)).map { rato(it.toLong(), r.nextLong(0, 8)) }
        val merged = HistoryMerger.merge(invs, arrs, ratos = ratos)
        assertEquals(invs.size + arrs.size + ratos.size, merged.size)
        assertEquals((invs + arrs + ratos).map(::key).sorted(), merged.map(::key).sorted())
        assertTrue(merged.zipWithNext().all { (a, b) -> a.atMs >= b.atMs })
        assertEquals(merged, HistoryMerger.merge(invs.shuffled(r), arrs.shuffled(r), ratos = ratos.shuffled(r)))
    }

    @Test
    fun theArrivalKeepsItsTimeWhenTheRatoIsAttachedAndItIsStillOneEntry() {
        val withTime = arr(1, 100, HistoryRatoTime.Closed(RatoDisplay.Minutes(42)))
        val merged = HistoryMerger.merge(emptyList(), listOf(withTime))
        assertEquals(1, merged.size)
        assertEquals(HistoryRatoTime.Closed(RatoDisplay.Minutes(42)), (merged.single() as HistoryEntry.Arrival).rato)
    }
}
