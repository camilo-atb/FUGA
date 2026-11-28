package com.fuga.app.home

import app.fuga.domain.intentions.Intention
import app.fuga.domain.spaces.Space
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** Which Intention Home shows as the protagonist (most recently created active one, no pinning). Fake texts only. */
class HomeIntentionsTest {
    private fun space(id: Long, name: String, intentionId: Long?) = Space(id, name, intentionId, ByteArray(32))

    @Test
    fun noActiveIntentionGivesNothing() {
        assertNull(homeIntentions(emptyList(), emptyList()))
        assertNull(homeIntentions(listOf(Intention(1, "Read a few pages", false)), emptyList()))
    }

    @Test
    fun theHighestIdIsTheMostRecentAndWinsRegardlessOfListOrder() {
        val all = listOf(
            Intention(3, "Third", true),
            Intention(1, "First", true),
            Intention(2, "Second", true),
        )
        val shown = homeIntentions(all, emptyList())!!
        assertEquals("Third", shown.protagonist)
        assertEquals(listOf("Second", "First"), shown.others)
    }

    @Test
    fun anArchivedNewerIntentionNeverLeads() {
        val shown = homeIntentions(listOf(Intention(1, "Old", true), Intention(2, "Newer but archived", false)), emptyList())!!
        assertEquals("Old", shown.protagonist)
        assertTrue(shown.others.isEmpty())
    }

    @Test
    fun theLinkedSpaceOfTheProtagonistIsShownAndOnlyThatOne() {
        val all = listOf(Intention(1, "Old", true), Intention(2, "New", true))
        val onlyOldLinked = homeIntentions(all, listOf(space(1, "Reading chair", 1)))!!
        assertNull(onlyOldLinked.spaceName)
        val newLinked = homeIntentions(all, listOf(space(1, "Reading chair", 1), space(2, "Desk", 2)))!!
        assertEquals("Desk", newLinked.spaceName)
        assertNull(homeIntentions(all, listOf(space(5, "Unlinked", null)))!!.spaceName)
    }

    @Test
    fun toStringNeverPrintsTheTexts() {
        val shown = homeIntentions(listOf(Intention(1, "Secret words", true), Intention(2, "More words", true)), listOf(space(1, "Hidden place", 2)))!!
        assertFalse(shown.toString().contains("words"))
        assertFalse(shown.toString().contains("Hidden"))
    }
}
