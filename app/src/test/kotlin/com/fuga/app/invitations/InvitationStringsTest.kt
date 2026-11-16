package com.fuga.app.invitations

import app.fuga.domain.model.Language
import app.fuga.domain.templates.ForbiddenSet
import app.fuga.domain.templates.ForbiddenTerms
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.w3c.dom.Element
import java.io.File
import javax.xml.parsers.DocumentBuilderFactory

/** The Invitation and options-screen strings are neutral and positive in both shipped languages (7.4, 17.x, 14.6). */
class InvitationStringsTest {
    private fun strings(dir: String): Map<String, String> {
        val root = System.getProperty("app.res.dir") ?: error("app.res.dir not set")
        val doc = DocumentBuilderFactory.newInstance().newDocumentBuilder().parse(File(root, "$dir/strings.xml"))
        val nodes = doc.getElementsByTagName("string")
        return (0 until nodes.length).associate { (nodes.item(it) as Element).getAttribute("name") to nodes.item(it).textContent }
    }

    private fun invitationKeys(all: Map<String, String>) =
        all.filterKeys { it.startsWith("invitation_") || it.startsWith("options_") }

    @Test
    fun noInvitationOrOptionsStringContainsAForbiddenTermInEitherLanguage() {
        for ((dir, language) in listOf("values" to Language.EN, "values-es" to Language.ES)) {
            val found = invitationKeys(strings(dir)).flatMap { (key, text) ->
                ForbiddenTerms.find(language, ForbiddenSet.INVITATION_TONE, text).map { "$key: $it" }
            }
            assertTrue(found.isEmpty(), "forbidden terms in $dir: $found")
        }
    }

    @Test
    fun bothLanguagesDefineTheSameInvitationKeys() {
        val en = invitationKeys(strings("values")).keys
        val es = invitationKeys(strings("values-es")).keys
        assertEquals(en, es)
        assertTrue(en.size >= 15)
    }

    @Test
    fun theThreeActionLabelsAreTheExistingContract() {
        val en = strings("values")
        assertEquals("View options", en.getValue("invitation_action_view"))
        assertEquals("Later", en.getValue("invitation_action_later"))
        assertEquals("Not now", en.getValue("invitation_action_not_now"))
    }
}
