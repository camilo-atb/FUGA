package com.fuga.app.rato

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

/**
 * Every Rato string (tasks 20.13; requirements 18.20, 17.1, 17.6, 17.14; D32-N1, N10): both languages define the same keys with the
 * same slots, none is blank, none uses a forbidden, judging or praising word (N10), the vocabulary is "stay" in English and "Rato"
 * in Spanish, an Arrival is never a "visit", and no source of the Rato has a hard-coded user-visible text.
 */
class RatoStringsTest {
    private fun strings(dir: String): Map<String, String> {
        val root = System.getProperty("app.res.dir") ?: error("app.res.dir not set")
        val doc = DocumentBuilderFactory.newInstance().newDocumentBuilder().parse(File(root, "$dir/strings.xml"))
        val out = LinkedHashMap<String, String>()
        for (tag in listOf("string", "item")) {
            val nodes = doc.getElementsByTagName(tag)
            for (i in 0 until nodes.length) {
                val el = nodes.item(i) as Element
                if (tag == "string") out[el.getAttribute("name")] = el.textContent
                else out[(el.parentNode as Element).getAttribute("name") + "#" + el.getAttribute("quantity")] = el.textContent
            }
        }
        return out
    }

    private fun isRato(key: String) = key.startsWith("rato_") || key.startsWith("home_rato_") || key.startsWith("history_kind_rato") ||
        key.startsWith("history_rato_")

    private fun ratoKeys(all: Map<String, String>) = all.filterKeys(::isRato)

    /** Praise, activity claims and judging words, normalized (no accents, lower case). D32-N10 plus the retired concepts. */
    private val extraEn = listOf(
        "you read", "great job", "good job", "well done", "congrat", "you did it", "completed", "accomplish", "achiev", "successfully",
        "goal", "streak", "score", "point", "reward", "mission", "should", "must", "wasted", "lost", "visit", "session",
    )
    private val extraEs = listOf(
        "leiste", "lo lograste", "buen trabajo", "completaste", "terminaste con exito", "felicit", "excelente", "meta", "racha",
        "puntuacion", "punto", "recompensa", "mision", "deberias", "debes", "desperdici", "perdid", "visita", "sesion",
    )

    @Test
    fun bothLanguagesDefineTheSameRatoKeysAndEveryOneHasText() {
        val en = ratoKeys(strings("values"))
        val es = ratoKeys(strings("values-es"))
        // Spanish has one more plural form ("many") than English.
        assertEquals(en.keys + "rato_active_cd#many", es.keys)
        assertTrue(en.size >= 25, "expected the full Rato string set, found ${en.size}")
        (en + es.mapKeys { "es:" + it.key }).forEach { (key, text) -> assertTrue(text.isNotBlank(), "empty $key") }
    }

    @Test
    fun placeholdersMatchBetweenLanguages() {
        val en = ratoKeys(strings("values"))
        val es = ratoKeys(strings("values-es"))
        val slot = Regex("%\\d\\$[sd]|%\\d\\$02d")
        for (key in en.keys) assertEquals(slot.findAll(en.getValue(key)).map { it.value }.sorted().toList(), slot.findAll(es.getValue(key)).map { it.value }.sorted().toList(), key)
    }

    @Test
    fun noRatoStringUsesAForbiddenJudgingOrPraisingTermInEitherLanguage() {
        for ((dir, language, extra) in listOf(Triple("values", Language.EN, extraEn), Triple("values-es", Language.ES, extraEs))) {
            val found = ratoKeys(strings(dir)).flatMap { (key, text) ->
                val normalized = ForbiddenTerms.normalize(text)
                ForbiddenSet.entries.flatMap { set -> ForbiddenTerms.find(language, set, text).map { "$key: $it" } } +
                    extra.filter { normalized.contains(it) }.map { "$key: $it" }
            }
            assertTrue(found.isEmpty(), "forbidden terms in $dir: $found")
        }
    }

    @Test
    fun theVocabularyIsStayInEnglishRatoInSpanishAndNeverVisitOrSession() {
        val en = strings("values")
        val es = strings("values-es")
        assertEquals("Start a stay", en.getValue("rato_start"))
        assertEquals("End the stay", en.getValue("rato_end"))
        assertEquals("Unfinished stay", en.getValue("rato_unfinished"))
        assertEquals("Less than 1 min", en.getValue("rato_duration_less"))
        assertEquals("Just log the arrival", en.getValue("rato_skip_start"))
        assertEquals("Empezar un rato", es.getValue("rato_start"))
        assertEquals("Terminar el rato", es.getValue("rato_end"))
        assertEquals("Rato sin cerrar", es.getValue("rato_unfinished"))
        assertEquals("Menos de 1 min", es.getValue("rato_duration_less"))
        assertEquals("Solo registrar la llegada", es.getValue("rato_skip_start"))
        assertTrue(en.getValue("rato_ended_space").startsWith("Stay ended"))
        assertTrue(es.getValue("rato_ended_space").startsWith("Rato terminado"))
    }

    @Test
    fun noStringOfTheAppSaysVisitOrVisitaForAnArrival() {
        for (dir in listOf("values", "values-es")) {
            val bad = strings(dir).filter { (_, text) -> Regex("\\b(visit|visita)s?\\b", RegexOption.IGNORE_CASE).containsMatchIn(text) }.keys
            assertTrue(bad.isEmpty(), "$dir uses visit/visita: $bad")
        }
    }

    /** English product nouns keep their capital (visual-design 12: Intention, Space, Invitation). */
    private val productNouns = setOf("Intention", "Space", "Invitation", "FUGA")

    @Test
    fun theRatoStringsAreInSentenceCaseAndHaveNoExclamationNoEmojiAndNoArrows() {
        for (dir in listOf("values", "values-es")) {
            for ((key, text) in ratoKeys(strings(dir))) {
                assertFalse(text.contains('!') || text.contains('¡'), "$dir/$key has an exclamation")
                assertFalse(text.contains('→') || text.any { Character.getType(it) == Character.SURROGATE.toInt() }, "$dir/$key has an arrow or emoji")
                // Sentence case: in every sentence only the first word is capitalized (product nouns excepted).
                val sentences = text.replace(Regex("%\\d\\$\\w+"), "x").split(Regex("\\.\\s+"))
                val caps = sentences.flatMap { sentence ->
                    sentence.split(Regex("[\\s:,]+")).filter { it.isNotBlank() }.drop(1)
                        .filter { it.first().isUpperCase() && it.trimEnd('s') !in productNouns }
                }
                assertTrue(caps.isEmpty(), "$dir/$key capitalizes $caps")
            }
        }
    }

    @Test
    fun noRatoSourceHardCodesAUserVisibleText() {
        val root = File(System.getProperty("app.res.dir") ?: error("app.res.dir not set")).parentFile // .../src/main
        val files = listOf(
            "rato/RatoController.kt", "rato/RatoScreen.kt", "rato/RatoNoticeCard.kt", "rato/RatoText.kt",
        ).map { File(root, "kotlin/com/fuga/app/$it") }
        val literal = Regex("(Text|PrimaryAction|SecondaryAction|TertiaryAction)\\(\\s*\"")
        for (f in files) assertFalse(literal.containsMatchIn(f.readText()), "${f.name} has a hard-coded text")
    }
}
