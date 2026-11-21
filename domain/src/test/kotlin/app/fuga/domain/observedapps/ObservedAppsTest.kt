package app.fuga.domain.observedapps

import app.fuga.domain.intentions.Intention
import app.fuga.domain.intentions.IntentionBook
import app.fuga.domain.intentions.IntentionState
import app.fuga.domain.model.ThresholdConfig
import app.fuga.domain.support.propRandom
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class ObservedAppsTest {
    private val rules = ObservedAppRules()
    private val book = ObservedAppBook(rules)
    private val empty = ObservedAppState()

    @Test
    fun selectingGivesTheInjectedDefaultThresholdAndNoIntention() {
        val s = book.select(empty, "a.b", "A").state
        assertEquals(ObservedApp("a.b", "A", rules.defaultThresholdMinutes, null), s.find("a.b"))
        val custom = ObservedAppBook(ObservedAppRules(ThresholdConfig(defaultMinutes = 20, minMinutes = 10, maxMinutes = 30)))
        assertEquals(20, custom.select(empty, "a.b", "A").state.find("a.b")!!.thresholdMinutes)
    }

    @Test
    fun thresholdBoundsAreInclusiveAndOutsideKeepsTheState() {
        val s = book.select(empty, "a.b", "A").state
        for (ok in listOf(rules.minMinutes, rules.maxMinutes, rules.defaultThresholdMinutes)) {
            assertEquals(ok, book.setThreshold(s, "a.b", ok).state.find("a.b")!!.thresholdMinutes)
        }
        for (bad in listOf(rules.minMinutes - 1, rules.maxMinutes + 1, 0, -5, Int.MAX_VALUE)) {
            val t = book.setThreshold(s, "a.b", bad)
            assertEquals(ObservedAppWriteResult.Rejected(ObservedAppRejection.ThresholdOutOfRange(rules.minMinutes, rules.maxMinutes)), t.result)
            assertEquals(s, t.state)
        }
    }

    @Test
    fun rangeComesFromTheInjectedConfig() {
        val custom = ObservedAppRules(ThresholdConfig(defaultMinutes = 20, minMinutes = 10, maxMinutes = 30))
        assertNull(custom.checkThreshold(10))
        assertEquals(ObservedAppRejection.ThresholdOutOfRange(10, 30), custom.checkThreshold(9))
    }

    @Test
    fun preferredIntentionMustBeActiveAndTheAppSelected() {
        val s = book.select(empty, "a.b", "A").state
        assertEquals(ObservedAppRejection.IntentionNotActive, rules.checkPreferred(s.find("a.b"), Intention(1, "x", false)))
        assertEquals(ObservedAppRejection.IntentionNotFound, rules.checkPreferred(s.find("a.b"), null))
        assertEquals(ObservedAppRejection.AppNotSelected, rules.checkPreferred(null, Intention(1, "x", true)))
        val t = book.setPreferred(s, "a.b", Intention(1, "x", true))
        assertEquals(1L, t.state.find("a.b")!!.preferredIntentionId)
        assertNull(book.clearPreferred(t.state, "a.b").state.find("a.b")!!.preferredIntentionId)
    }

    // B2-H2: deselecting keeps the configuration; the app is just not observed.
    @Test
    fun deselectKeepsTheConfigurationAndReselectRestoresIt() {
        var s = book.select(empty, "a.b", "A").state
        s = book.setThreshold(s, "a.b", 40).state
        s = book.setPreferred(s, "a.b", Intention(7, "x", true)).state
        val off = book.deselect(s, "a.b").state
        assertEquals(ObservedAppWriteResult.Saved, book.deselect(s, "a.b").result)
        assertNull(off.find("a.b")) // not observed
        assertEquals(0, off.count)
        assertTrue(off.observed.isEmpty())
        assertEquals(ObservedApp("a.b", "A", 40, 7L, observed = false), off.findStored("a.b")) // row and settings kept
        val on = book.select(off, "a.b", "A renamed").state
        assertEquals(ObservedApp("a.b", "A", 40, 7L, observed = true), on.find("a.b"))
        assertEquals(1, on.count)
        assertEquals(1, on.apps.size)
    }

    @Test
    fun aDeselectedAppIsNotCountedAndRefusesConfigurationWrites() {
        var s = book.select(empty, "a.b", "A").state
        s = book.select(s, "c.d", "C").state
        s = book.deselect(s, "a.b").state
        assertEquals(1, s.count)
        assertEquals(listOf("c.d"), s.observed.map { it.packageName })
        val t = book.setThreshold(s, "a.b", 30)
        assertEquals(ObservedAppWriteResult.Rejected(ObservedAppRejection.AppNotSelected), t.result)
        assertEquals(s, t.state)
        assertEquals(ObservedAppRejection.AppNotSelected, book.setPreferred(s, "a.b", Intention(1, "x", true)).let { (it.result as ObservedAppWriteResult.Rejected).reason })
        // Deselecting an unknown app changes nothing.
        assertEquals(s, book.deselect(s, "z.z").state)
    }

    @Test
    fun clearingAnIntentionAlsoClearsItFromADeselectedApp() {
        var s = book.select(empty, "a.b", "A").state
        s = book.setPreferred(s, "a.b", Intention(7, "x", true)).state
        s = book.deselect(s, "a.b").state
        assertNull(book.clearAssociationsTo(s, 7).findStored("a.b")!!.preferredIntentionId)
    }

    @Test
    fun toStringDoesNotRevealPackageOrLabel() {
        assertTrue("a.b" !in ObservedApp("a.b", "Label", 15).toString() && "Label" !in ObservedApp("a.b", "Label", 15).toString())
    }

    /**
     * **Validates: Requirements 1.8, 1.10** (Property 24, Observed_App part; the Space part comes with Increment F).
     * Random operations on Intentions and Observed_Apps: after every step no app prefers an archived or missing
     * Intention; archiving or deleting keeps the Threshold; a set with an archived Intention is rejected and changes
     * nothing; reactivating restores no association.
     */
    @Test
    fun property24AssociationsNeverPointToInactiveIntentions() = propRandom { r ->
        val intentions = IntentionBook()
        var i = IntentionState()
        var a = ObservedAppState()
        val pkgs = listOf("p.one", "p.two", "p.three")
        repeat(60) {
            when (r.nextInt(8)) {
                0 -> i = intentions.create(i, "Intention ${r.nextInt(100)}").state
                1, 2 -> { // archive or delete: the association cleaner runs with it (1.10)
                    val id = pickId(r, i)
                    val before = a
                    val next = if (r.nextBoolean()) intentions.archive(i, id) else intentions.delete(i, id)
                    if (next.state != i) {
                        a = book.clearAssociationsTo(a, id)
                        assertEquals(before.apps.map { it.packageName to it.thresholdMinutes }, a.apps.map { it.packageName to it.thresholdMinutes })
                    }
                    i = next.state
                }
                3 -> {
                    val id = pickId(r, i)
                    val before = a
                    i = intentions.reactivate(i, id).state
                    assertEquals(before, a) // reactivation restores nothing
                }
                4 -> a = book.select(a, pkgs.random(r), "L").state
                5 -> a = book.deselect(a, pkgs.random(r)).state
                6 -> {
                    val pkg = pkgs.random(r)
                    val id = pickId(r, i)
                    val target = i.find(id)
                    val t = book.setPreferred(a, pkg, target)
                    if (a.find(pkg) == null || target == null || !target.isActive) {
                        assertTrue(t.result is ObservedAppWriteResult.Rejected)
                        assertEquals(a, t.state)
                    }
                    a = t.state
                }
                else -> a = book.setThreshold(a, pkgs.random(r), r.nextInt(-10, 200)).state
            }
            a.apps.forEach { app ->
                app.preferredIntentionId?.let { id -> assertTrue(i.find(id)?.isActive == true, "app prefers an inactive or missing Intention") }
                assertTrue(rules.checkThreshold(app.thresholdMinutes) == null)
            }
        }
    }

    private fun pickId(r: kotlin.random.Random, i: IntentionState): Long =
        if (i.items.isEmpty() || r.nextInt(10) == 0) 999L else i.items.random(r).id
}
