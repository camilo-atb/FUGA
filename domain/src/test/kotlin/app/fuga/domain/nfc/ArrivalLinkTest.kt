package app.fuga.domain.nfc

import io.kotest.property.PropTestConfig
import io.kotest.property.arbitrary.arbitrary
import io.kotest.property.checkAll
import kotlinx.coroutines.runBlocking
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNotNull
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertThrows
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

/**
 * The Arrival link rule (DD3, requirement 10.16) and the one-Arrival-per-touch rule (B3). Edge cases are examples; the rule
 * as a whole is a property with a fixed seed. The link rule has no number in design.md "Correctness Properties": this test
 * is named by its requirement, not given a new Property number.
 */
class ArrivalLinkTest {
    private val minute = 60_000L
    private val arrivalAt = 100_000_000L
    private val intention = 5L

    private fun accepted(id: Long, ago: Long, chosen: Long? = intention, has: Boolean = false, demo: Boolean = false) =
        LinkCandidate(id, chosen, arrivalAt - ago, has, demo)

    // ---- edge cases of the window

    @Test
    fun exactlySixtyMinutesLinksAndOneMillisecondMoreDoesNot() {
        val linker = ArrivalLinker(60)
        assertEquals(1L, linker.link(arrivalAt, intention, listOf(accepted(1, 60 * minute))))
        assertNull(linker.link(arrivalAt, intention, listOf(accepted(1, 60 * minute + 1))))
        assertEquals(1L, linker.link(arrivalAt, intention, listOf(accepted(1, 60 * minute - 1))))
        // The same instant links too (a zero delay).
        assertEquals(1L, linker.link(arrivalAt, intention, listOf(accepted(1, 0))))
    }

    @Test
    fun theMostRecentAcceptedInvitationWinsWhenTwoQualify() {
        val linker = ArrivalLinker(60)
        val two = listOf(accepted(1, 50 * minute), accepted(2, 10 * minute))
        assertEquals(2L, linker.link(arrivalAt, intention, two))
        assertEquals(2L, linker.link(arrivalAt, intention, two.reversed()))
        // The older one is not chosen even if the newer one already has an Arrival: it is skipped, so the older links.
        assertEquals(1L, linker.link(arrivalAt, intention, listOf(accepted(1, 50 * minute), accepted(2, 10 * minute, has = true))))
    }

    @Test
    fun anInvitationThatAlreadyHasAnArrivalIsNeverLinkedAgain() {
        assertNull(ArrivalLinker(60).link(arrivalAt, intention, listOf(accepted(1, 5 * minute, has = true))))
    }

    @Test
    fun noAcceptedInvitationOrNoIntentionOnTheSpaceMeansAnIndependentArrival() {
        val linker = ArrivalLinker(60)
        assertNull(linker.link(arrivalAt, intention, emptyList()))
        assertNull(linker.link(arrivalAt, null, listOf(accepted(1, minute, chosen = null))))
        assertNull(linker.link(arrivalAt, null, listOf(accepted(1, minute))))
        // An Invitation chosen for another Intention does not link.
        assertNull(linker.link(arrivalAt, intention, listOf(accepted(1, minute, chosen = 6))))
    }

    @Test
    fun aDemoInvitationLinksOnlyToADemoArrivalAndANormalOneOnlyToANormalArrival() {
        val linker = ArrivalLinker(60)
        val demoInvitation = listOf(accepted(1, minute, demo = true))
        val normalInvitation = listOf(accepted(1, minute, demo = false))
        assertNull(linker.link(arrivalAt, intention, demoInvitation, arrivalDemo = false))
        assertEquals(1L, linker.link(arrivalAt, intention, demoInvitation, arrivalDemo = true))
        assertNull(linker.link(arrivalAt, intention, normalInvitation, arrivalDemo = true))
        assertEquals(1L, linker.link(arrivalAt, intention, normalInvitation, arrivalDemo = false))
    }

    @Test
    fun anAcceptanceAfterTheArrivalNeverLinksSoAClockGoingBackwardsIsSafe() {
        val linker = ArrivalLinker(60)
        // The wall clock went back: the acceptance is stamped 1 ms and 30 minutes "in the future".
        assertNull(linker.link(arrivalAt, intention, listOf(accepted(1, -1))))
        assertNull(linker.link(arrivalAt, intention, listOf(accepted(1, -30 * minute))))
        // A valid older one still links.
        assertEquals(2L, linker.link(arrivalAt, intention, listOf(accepted(1, -minute), accepted(2, minute))))
    }

    @Test
    fun theWindowIsAParameter() {
        val inNinety = listOf(accepted(1, 90 * minute))
        assertNull(ArrivalLinker(60).link(arrivalAt, intention, inNinety))
        assertEquals(1L, ArrivalLinker(90).link(arrivalAt, intention, inNinety))
        assertNull(ArrivalLinker(0).link(arrivalAt, intention, listOf(accepted(1, 1))))
        assertEquals(1L, ArrivalLinker(0).link(arrivalAt, intention, listOf(accepted(1, 0))))
        assertThrows(IllegalArgumentException::class.java) { ArrivalLinker(-1) }
    }

    // ---- the rule as a property (fixed seed, 200 iterations)

    @Test
    fun linkRuleProperty() {
        val window = 60
        val windowMs = window * minute
        val linker = ArrivalLinker(window)
        val gen = arbitrary { rs ->
            val r = rs.random
            val at = r.nextLong(10_000_000, 1_000_000_000)
            val spaceIntention = if (r.nextInt(6) == 0) null else r.nextLong(1, 4)
            val demo = r.nextBoolean()
            val candidates = List(r.nextInt(0, 7)) { i ->
                // Offsets cluster on the window edge so the boundaries are hit often.
                val offset = when (r.nextInt(4)) {
                    0 -> windowMs + r.nextLong(-2, 3)
                    1 -> r.nextLong(-2 * minute, 0)
                    else -> r.nextLong(0, 2 * windowMs)
                }
                LinkCandidate(i + 1L, if (r.nextInt(8) == 0) null else r.nextLong(1, 4), at - offset, r.nextInt(5) == 0, r.nextBoolean())
            }
            Triple(at, spaceIntention to demo, candidates)
        }
        runBlocking {
            checkAll(PropTestConfig(iterations = 200, seed = 20261121L), gen) { (at, spaceAndDemo, candidates) ->
                val (spaceIntention, demo) = spaceAndDemo
                val result = linker.link(at, spaceIntention, candidates, demo)
                val qualifying = candidates.filter {
                    spaceIntention != null && it.chosenIntentionId == spaceIntention && !it.alreadyHasArrival &&
                        it.demo == demo && at - it.acceptedAtMs in 0..windowMs
                }
                if (qualifying.isEmpty()) {
                    assertNull(result)
                } else {
                    assertNotNull(result)
                    val chosen = qualifying.first { it.invitationId == result }
                    // The most recent acceptance wins; nothing qualifying is more recent.
                    assertTrue(qualifying.none { it.acceptedAtMs > chosen.acceptedAtMs })
                    // A wider window never loses a link.
                    assertNotNull(ArrivalLinker(window + 30).link(at, spaceIntention, candidates, demo))
                }
            }
        }
    }

    // ---- one Arrival per touch

    @Test
    fun theSameSpaceInsideTheWindowIsOneTouchAndTheWindowEdgeStartsANewOne() {
        val d = ArrivalDebounce(5_000)
        assertTrue(d.admit(1, 10_000))
        assertFalse(d.admit(1, 10_000)) // the same instant: a repeated delivery
        assertFalse(d.admit(1, 14_999))
        assertTrue(d.admit(1, 15_000)) // exactly the window: a new touch
        assertFalse(d.admit(1, 15_001))
    }

    @Test
    fun differentSpacesNeverSuppressEachOtherAndReleaseAllowsTheNextTouch() {
        val d = ArrivalDebounce(5_000)
        assertTrue(d.admit(1, 100))
        assertTrue(d.admit(2, 101))
        d.release(1)
        assertTrue(d.admit(1, 102))
    }

    @Test
    fun aTimeThatWentBackwardsCountsAsANewTouch() {
        val d = ArrivalDebounce(5_000)
        assertTrue(d.admit(1, 10_000))
        assertTrue(d.admit(1, 9_000))
        assertFalse(d.admit(1, 9_500))
    }

    @Test
    fun aZeroWindowSuppressesNothing() {
        val d = ArrivalDebounce(0)
        assertTrue(d.admit(1, 5))
        assertTrue(d.admit(1, 5))
        assertThrows(IllegalArgumentException::class.java) { ArrivalDebounce(-1) }
    }
}
