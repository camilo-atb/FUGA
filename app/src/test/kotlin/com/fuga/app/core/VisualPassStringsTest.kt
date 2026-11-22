package com.fuga.app.core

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
 * Visual pass 1: the strings of Home, the three empty states and the screen titles and bodies exist in English and Spanish
 * and stay neutral and positive (no mission, success/failure, obligation, penalty, streak, points, badge, score,
 * "complete" or "achieved", and no "you must"). The pass added no new key; the rule covers any key added later under
 * these prefixes. Literal strings in UI code are covered by the repository's literal check.
 */
class VisualPassStringsTest {
    private fun strings(dir: String): Map<String, String> {
        val root = System.getProperty("app.res.dir") ?: error("app.res.dir not set")
        val doc = DocumentBuilderFactory.newInstance().newDocumentBuilder().parse(File(root, "$dir/strings.xml"))
        val nodes = doc.getElementsByTagName("string")
        return (0 until nodes.length).associate { (nodes.item(it) as Element).getAttribute("name") to nodes.item(it).textContent }
    }

    private fun keys(all: Map<String, String>) = all.filterKeys {
        it.startsWith("home_") || it.startsWith("title_") || it.startsWith("body_") || it.startsWith("nav_") ||
            it.endsWith("_empty_title") || it.endsWith("_empty_body") || it.endsWith("_empty_action") || it == "demo_banner"
    }

    private val extraEn = listOf(
        "mission", "success", "failure", "fail", "obligation", "penalt", "streak", "point", "badge", "score", "complete", "achiev",
        "must", "should", "reward",
    )
    private val extraEs = listOf(
        "mision", "exito", "fracaso", "fall", "obligacion", "penaliz", "racha", "punto", "insignia", "puntuacion", "complet",
        "logr", "debes", "deberias", "recompensa",
    )

    @Test
    fun bothLanguagesDefineTheSameSurfaceStringsAndEveryOneHasText() {
        val en = keys(strings("values"))
        val es = keys(strings("values-es"))
        assertEquals(en.keys, es.keys)
        for (key in listOf("intentions_empty_title", "intentions_empty_body", "intentions_empty_action", "spaces_empty_title", "spaces_empty_body", "history_empty_title", "history_empty_body")) {
            assertTrue(en[key].orEmpty().isNotBlank(), "en $key")
            assertTrue(es[key].orEmpty().isNotBlank(), "es $key")
        }
        // History has no empty-state action by design (visual-direction.md).
        assertTrue("history_empty_action" !in en.keys)
    }

    @Test
    fun noSurfaceStringUsesAForbiddenOrJudgingTermInEitherLanguage() {
        for ((dir, language, extra) in listOf(Triple("values", Language.EN, extraEn), Triple("values-es", Language.ES, extraEs))) {
            val found = keys(strings(dir)).flatMap { (key, text) ->
                val normalized = ForbiddenTerms.normalize(text)
                ForbiddenSet.entries.flatMap { set -> ForbiddenTerms.find(language, set, text).map { "$key: $it" } } +
                    extra.filter { normalized.contains(it) }.map { "$key: $it" }
            }
            assertTrue(found.isEmpty(), "forbidden terms in $dir: $found")
        }
    }
}
