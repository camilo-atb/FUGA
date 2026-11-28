package com.fuga.app.spaces

import app.fuga.domain.model.Language
import app.fuga.domain.templates.ForbiddenSet
import app.fuga.domain.templates.ForbiddenTerms
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.w3c.dom.Element
import java.io.File
import javax.xml.parsers.DocumentBuilderFactory

/** The Arrival strings (9.4, 9.17) are neutral and positive in both shipped languages and never claim an activity. */
class ArrivalStringsTest {
    private val keys = listOf("spaces_arrival_noted", "spaces_arrival_not_saved", "spaces_read_setup_open", "spaces_delete_arrivals_kept")

    private fun strings(dir: String): Map<String, String> {
        val root = System.getProperty("app.res.dir") ?: error("app.res.dir not set")
        val doc = DocumentBuilderFactory.newInstance().newDocumentBuilder().parse(File(root, "$dir/strings.xml"))
        val nodes = doc.getElementsByTagName("string")
        return (0 until nodes.length).associate { (nodes.item(it) as Element).getAttribute("name") to nodes.item(it).textContent }
    }

    @Test
    fun bothLanguagesDefineEveryArrivalStringAndNoneUsesAForbiddenTerm() {
        for ((dir, language) in listOf("values" to Language.EN, "values-es" to Language.ES)) {
            val all = strings(dir)
            for (key in keys) {
                val text = all[key]
                assertTrue(text != null && text.isNotBlank(), "$dir is missing $key")
                for (set in ForbiddenSet.entries) {
                    assertTrue(ForbiddenTerms.find(language, set, text!!).isEmpty(), "$dir/$key uses a forbidden term")
                }
            }
        }
    }

    @Test
    fun theConfirmationHasTheSpaceNameSlotAndSaysProximityOnly() {
        val en = strings("values").getValue("spaces_arrival_noted")
        val es = strings("values-es").getValue("spaces_arrival_noted")
        assertTrue(en.contains("%1\$s") && es.contains("%1\$s"))
        assertEquals("Arrival noted: %1\$s. Only that you were near is recorded.", en)
        assertEquals("Llegada anotada: %1\$s. Solo se anota que estuviste cerca.", es)
        // It never says that something was done, achieved or verified.
        listOf("did", "done", "completed", "achieved", "verified", "hecho", "completado", "logrado", "verificado").forEach {
            assertFalse(en.contains(it, ignoreCase = true) || es.contains(it, ignoreCase = true), it)
        }
    }

    @Test
    fun noStringInEitherLanguageSaysVisitOrVisita() {
        val root = System.getProperty("app.res.dir") ?: error("app.res.dir not set")
        val word = Regex("\\bvisit(s|a|as)?\\b", RegexOption.IGNORE_CASE)
        for (dir in listOf("values", "values-es")) {
            val doc = DocumentBuilderFactory.newInstance().newDocumentBuilder().parse(File(root, "$dir/strings.xml"))
            for (tag in listOf("string", "item")) {
                val nodes = doc.getElementsByTagName(tag)
                for (i in 0 until nodes.length) {
                    val text = nodes.item(i).textContent
                    assertFalse(word.containsMatchIn(text), "$dir uses the retired word: $text")
                }
            }
        }
    }

    @Test
    fun theRetiredRecognizedStringIsGone() {
        assertFalse(strings("values").containsKey("spaces_read_recognized"))
        assertFalse(strings("values-es").containsKey("spaces_read_recognized"))
    }
}
