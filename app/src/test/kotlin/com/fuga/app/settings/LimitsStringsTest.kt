package com.fuga.app.settings

import app.fuga.domain.model.Language
import app.fuga.domain.templates.ForbiddenSet
import app.fuga.domain.templates.ForbiddenTerms
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.w3c.dom.Element
import java.io.File
import javax.xml.parsers.DocumentBuilderFactory

/** Task 8.7: the Limits and Pause strings exist in both languages, keep their placeholders and stay neutral and positive. */
class LimitsStringsTest {
    private fun strings(dir: String): Map<String, String> {
        val root = System.getProperty("app.res.dir") ?: error("app.res.dir not set")
        val doc = DocumentBuilderFactory.newInstance().newDocumentBuilder().parse(File(root, "$dir/strings.xml"))
        val out = LinkedHashMap<String, String>()
        for (tag in listOf("string", "plurals")) {
            val nodes = doc.getElementsByTagName(tag)
            for (i in 0 until nodes.length) {
                val e = nodes.item(i) as Element
                out[e.getAttribute("name")] = e.textContent
            }
        }
        return out
    }

    private fun keys(all: Map<String, String>) = all.filterKeys { it.startsWith("settings_limits_") || it.startsWith("settings_pause_") }

    private val extraEn = listOf("mission", "obligation", "penalt", "streak", "badge", "score", "achiev", "must", "should", "reward", "limit", "block")
    private val extraEs = listOf("mision", "obligacion", "penaliz", "racha", "insignia", "puntuacion", "logr", "debes", "deberias", "recompensa", "limit", "bloque")

    private fun placeholders(text: String) = Regex("%\\d\\$[ds]").findAll(text).map { it.value }.distinct().sorted().toList()

    @Test
    fun bothLanguagesDefineTheSameKeysWithTheSamePlaceholders() {
        val en = keys(strings("values"))
        val es = keys(strings("values-es"))
        assertTrue(en.size >= 40)
        assertEquals(en.keys, es.keys)
        for (key in en.keys) {
            assertTrue(en[key].orEmpty().isNotBlank(), "en $key")
            assertTrue(es[key].orEmpty().isNotBlank(), "es $key")
            assertEquals(placeholders(en[key]!!), placeholders(es[key]!!), "placeholders of $key")
        }
    }

    @Test
    fun noLimitsOrPauseStringUsesAForbiddenOrJudgingTerm() {
        for ((dir, language, extra) in listOf(Triple("values", Language.EN, extraEn), Triple("values-es", Language.ES, extraEs))) {
            val found = keys(strings(dir)).flatMap { (key, text) ->
                val normalized = ForbiddenTerms.normalize(text)
                ForbiddenSet.entries.flatMap { set -> ForbiddenTerms.find(language, set, text).map { "$key: $it" } } +
                    extra.filter { normalized.contains(it) }.map { "$key: $it" }
            }
            assertTrue(found.isEmpty(), "forbidden terms in $dir: $found")
        }
    }

    @Test
    fun sentenceCaseAndNoExclamationsInTheShortLabels() {
        for (dir in listOf("values", "values-es")) {
            for ((key, text) in keys(strings(dir))) {
                assertTrue('!' !in text, "$dir/$key has an exclamation mark")
                if (key.startsWith("settings_pause_option") || key.endsWith("_restore") || key.endsWith("_thresholds")) {
                    val words = text.split(' ').drop(1).filter { it.length > 3 && it[0].isUpperCase() && it.drop(1).any { c -> c.isLowerCase() } }
                    assertTrue(words.isEmpty(), "$dir/$key is not in sentence case: $words")
                }
            }
        }
    }
}
