package com.fuga.app.history

import app.fuga.domain.model.Language
import app.fuga.domain.templates.ForbiddenSet
import app.fuga.domain.templates.ForbiddenTerms
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.w3c.dom.Element
import java.io.File
import javax.xml.parsers.DocumentBuilderFactory

/**
 * Every string of the History screen is neutral and positive in both shipped languages (10.5, 17.6, product vocabulary):
 * both forbidden-term sets of the design (the existing ones, reused) plus the other retired and judging words, applied to ALL
 * the screen's strings, not a sample.
 */
class HistoryStringsTest {
    private fun strings(dir: String): Map<String, String> {
        val root = System.getProperty("app.res.dir") ?: error("app.res.dir not set")
        val doc = DocumentBuilderFactory.newInstance().newDocumentBuilder().parse(File(root, "$dir/strings.xml"))
        val nodes = doc.getElementsByTagName("string")
        return (0 until nodes.length).associate { (nodes.item(it) as Element).getAttribute("name") to nodes.item(it).textContent }
    }

    /** Every string that belongs to the History screen or names it. */
    private fun historyKeys(all: Map<String, String>) =
        all.filterKeys { it.startsWith("history_") || it in setOf("title_history", "body_history", "nav_history") }

    /** Retired concepts and words that judge (product steering), normalized (no accents, lower case). */
    private val extraEn = listOf(
        "mission", "obligation", "penalt", "fail", "miss", "achiev", "score", "point", "badge", "chart", "trend",
        "streak", "compliance", "reward", "lost", "wasted", "should", "must",
    )
    private val extraEs = listOf(
        "mision", "obligacion", "penaliz", "fall", "perdid", "logr", "puntuacion", "punto", "insignia", "grafic",
        "tendencia", "racha", "cumplimiento", "recompensa", "desperdici", "deberi", "debes",
    )

    @Test
    fun bothLanguagesDefineTheSameHistoryKeysAndEveryOneHasText() {
        val en = historyKeys(strings("values"))
        val es = historyKeys(strings("values-es"))
        assertEquals(en.keys, es.keys)
        assertTrue(en.size >= 30, "expected the full History string set, found ${en.size}")
        (en + es.mapKeys { "es:" + it.key }).forEach { (key, text) -> assertTrue(text.isNotBlank(), "empty $key") }
    }

    @Test
    fun noHistoryStringContainsAForbiddenTermInEitherLanguage() {
        for ((dir, language, extra) in listOf(Triple("values", Language.EN, extraEn), Triple("values-es", Language.ES, extraEs))) {
            val found = historyKeys(strings(dir)).flatMap { (key, text) ->
                val normalized = ForbiddenTerms.normalize(text)
                ForbiddenSet.entries.flatMap { set -> ForbiddenTerms.find(language, set, text).map { "$key: $it" } } +
                    extra.filter { normalized.contains(it) }.map { "$key: $it" }
            }
            assertTrue(found.isEmpty(), "forbidden terms in $dir: $found")
        }
    }

    @Test
    fun placeholdersMatchBetweenLanguages() {
        val en = historyKeys(strings("values"))
        val es = historyKeys(strings("values-es"))
        val slot = Regex("%\\d\\$[sd]")
        for (key in en.keys) assertEquals(slot.findAll(en.getValue(key)).map { it.value }.toList(), slot.findAll(es.getValue(key)).map { it.value }.toList(), key)
    }

    @Test
    fun theFixedLabelsOfTheRequirementsAreExact() {
        val en = strings("values")
        val es = strings("values-es")
        assertEquals("Demo", en.getValue("history_demo"))
        assertEquals("Demo", es.getValue("history_demo"))
        assertEquals("Intention deleted", en.getValue("history_intention_deleted"))
        assertEquals("Space removed", en.getValue("history_space_removed"))
        // F11 day headings (covered by the neutrality checks above, which take every history_ key).
        assertEquals("Today", en.getValue("history_day_today"))
        assertEquals("Yesterday", en.getValue("history_day_yesterday"))
        assertEquals("Hoy", es.getValue("history_day_today"))
        assertEquals("Ayer", es.getValue("history_day_yesterday"))
        // The same label the Spaces screen promises when a Space is deleted (spaces_delete_arrivals_kept).
        assertTrue(es.getValue("spaces_delete_arrivals_kept").contains(es.getValue("history_space_removed")))
        assertTrue(en.getValue("spaces_delete_arrivals_kept").contains(en.getValue("history_space_removed")))
    }

    @Test
    fun theDeleteConfirmationSaysWhatIsAndIsNotDeletedInBothLanguages() {
        val en = strings("values").getValue("history_delete_body")
        val es = strings("values-es").getValue("history_delete_body")
        listOf("Invitation records", "arrivals", "Intentions", "Spaces", "observed apps", "tags").forEach { assertTrue(en.contains(it), it) }
        listOf("registros de Invitaciones", "llegadas", "Intenciones", "Espacios", "apps observadas", "etiquetas").forEach { assertTrue(es.contains(it), it) }
    }

    @Test
    fun theOnlyStringsWithASlotAreTheResponseTheAppLabelTheIntentionTheSpaceAndTheRatoTime() {
        // No string has a slot for a package name: the app slot receives a label or "an observed app". The Rato time slot receives a whole-minute text.
        val slots = strings("values").filterKeys { it.startsWith("history_") }.filterValues { it.contains("%1$") }.keys
        assertEquals(setOf("history_invitation_line", "history_app_line", "history_intention_line", "history_arrival_line", "history_rato_duration"), slots)
    }
}
