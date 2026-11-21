package app.fuga.domain.templates

import app.fuga.domain.model.IntentionRef
import app.fuga.domain.model.Language
import app.fuga.domain.model.SelectionSource
import app.fuga.domain.model.TextRules
import app.fuga.domain.model.VerifiableFacts
import app.fuga.domain.engine.RuleBasedInsightProvider
import app.fuga.domain.support.Fixtures
import app.fuga.domain.support.propRandom
import app.fuga.domain.support.graphemePieces
import app.fuga.domain.support.unicodeText
import app.fuga.domain.text.Graphemes
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Assertions.assertThrows
import org.junit.jupiter.api.Test

class TemplateTest {
    private val catalog = Fixtures.catalog
    private val renderer = Fixtures.renderer

    private fun cp(s: String) = s.codePointCount(0, s.length)

    /** The Intention as shown in a rendered body: after the lead "Back to: " and before the invitation separator. */
    private fun String.shownIntention() = substringAfter("Back to: ").substringBefore(" - Would you like")

    // Feature: fuga-mvp, Property 13: Templates respect length and forbidden terms in every language
    // **Validates: Requirements 7.3, 7.4, 6.6, 6.10, 10.5, 17.5, 17.6**
    @Test
    fun property13_lengthTruncationAndForbiddenTerms() = propRandom { r ->
        val language = Language.entries.random(r)
        val app = r.unicodeText(0, 120)
        val minutes = listOf(0L, 1L, 2L, r.nextLong(0, 100_000)).random(r)
        // Half of the Intentions mix flags, ZWJ sequences, skin tones and combining marks (D19-N1).
        val intention = (if (r.nextBoolean()) r.unicodeText(1, 80) else r.graphemePieces(1, 80).joinToString("")).trim().ifEmpty { "x" }
        val source = SelectionSource.entries.random(r)
        val provider = RuleBasedInsightProvider(renderer)
        val facts = VerifiableFacts("pkg.app", app, minutes * 60, minutes, 15, true)
        val body = provider.compose(facts, IntentionRef(1, intention, true), source, language).body
        assertTrue(cp(body) <= 160, "body has ${cp(body)} code points")

        // Untruncated body computed independently: app trimmed to 40 code points plus the mark.
        val appShown = if (cp(app) <= 40) app else app.substring(0, app.offsetByCodePoints(0, 40)) + "…"
        val id = if (source == SelectionSource.PREFERRED) TemplateCatalog.ID_LINKED else TemplateCatalog.ID_ROTATION
        val template = catalog.resolve(language, id, minutes)
        // Split the TEMPLATE around its single <intention>, then fill the other placeholders of each piece in one pass.
        fun fill(piece: String) = Regex("<(app|n)>").replace(piece) { if (it.groupValues[1] == "app") appShown else minutes.toString() }
        val (rawBefore, rawAfter) = template.split("<intention>")
        val before = fill(rawBefore)
        val after = fill(rawAfter)
        val full = before + intention + after
        if (cp(full) <= 160) {
            assertEquals(full, body)
        } else {
            // Only the Intention text was truncated: prefix and suffix of the Template are intact and the mark ends the Intention.
            assertTrue(body.startsWith(before) && body.endsWith(after), "fixed text changed")
            val shown = body.substring(before.length, body.length - after.length)
            assertTrue(shown.endsWith("…"))
            assertTrue(intention.startsWith(shown.removeSuffix("…")))
            // D19-N1: the cut lies on a grapheme boundary of the Intention (no split flag, ZWJ sequence or combining mark).
            assertTrue(Graphemes.boundaries(intention).contains(shown.removeSuffix("…").length), "cut inside a grapheme")
            assertTrue(cp(body) <= 160)
        }
    }

    @Test
    fun property13_allLanguagesDefineTheSamePlaceholdersAndNoToneTermsInFixedText() {
        val reference = catalog.keys(Language.EN)
        for (lang in Language.entries) {
            assertEquals(reference, catalog.keys(lang))
            for (key in reference) {
                assertEquals(Placeholders.of(catalog.text(Language.EN, key)), Placeholders.of(catalog.text(lang, key)), "$key in $lang")
                val fixed = catalog.text(lang, key).replace(Placeholders.regex, "")
                assertEquals(emptyList<String>(), ForbiddenTerms.find(lang, ForbiddenSet.INVITATION_TONE, fixed), "$key in $lang")
                assertEquals(emptyList<String>(), ForbiddenTerms.find(lang, ForbiddenSet.NEUTRALITY, fixed), "$key in $lang")
            }
        }
    }

    @Test
    fun literalExamplesInBothLanguages() {
        fun r(lang: Language, id: String, n: Long) = renderer.render(id, lang, "Feed", n, "Read").body
        assertEquals("Back to: Read - Would you like to pick it up? You have been in Feed for 20 minutes.", r(Language.EN, "go_back_rotation", 20))
        assertEquals("Back to: Read - Would you like to pick it up? You have been in Feed for 1 minute.", r(Language.EN, "go_back_rotation", 1))
        assertEquals("Back to: Read - Would you like to pick it up? You have been in Feed for less than a minute.", r(Language.EN, "go_back_rotation", 0))
        assertEquals("Volver a: Read - ¿Quieres retomarlo? Llevas 20 minutos en Feed.", r(Language.ES, "go_back_rotation", 20))
        assertEquals("Volver a: Read - ¿Quieres retomarlo? Llevas 1 minuto en Feed.", r(Language.ES, "go_back_rotation", 1))
        assertEquals("Volver a: Read - ¿Quieres retomarlo? Llevas menos de un minuto en Feed.", r(Language.ES, "go_back_rotation", 0))
        assertEquals("Back to: Read - Would you like to pick it up again? It is your intention for this moment.", r(Language.EN, "linked_intention", 20))
        assertEquals("Volver a: Read - ¿Quieres retomarlo? Es tu intención para este momento.", r(Language.ES, "linked_intention", 20))
    }

    // B2 decision (21 Nov 2026): the Intention comes first so that it shows in the collapsed notification (about 40 characters).
    private val leads = mapOf(Language.EN to "Back to: ", Language.ES to "Volver a: ")
    private val collapsedChars = 40
    private val intentionBound = 12 // index of the first Intention character: the lead is 9 or 10 characters

    @Test
    fun theIntentionComesFirstInTheLinkedAndTheRotationTemplatesInBothLanguages() {
        val sample = listOf("Read the Bible", "Leer la Biblia", "Walk")
        for (lang in Language.entries) for (id in listOf("go_back_rotation", "linked_intention")) for (minutes in listOf(0L, 1L, 20L)) {
            for (text in sample) {
                val body = renderer.render(id, lang, "Feed", minutes, text).body
                assertTrue(body.indexOf(text) in 0..intentionBound, "$lang $id: Intention at ${body.indexOf(text)}")
                assertTrue(body.startsWith(leads.getValue(lang) + text), "$lang $id")
                assertTrue(body.indexOf(text) + text.length <= collapsedChars, "$lang $id: a normal Intention is fully visible collapsed")
                assertTrue(cp(body) <= 160)
                // Deterministic: the same inputs give the same body.
                assertEquals(body, renderer.render(id, lang, "Feed", minutes, text).body)
            }
        }
    }

    @Test
    fun anIntentionOfNormalLengthShowsAtLeastItsFirst25CharactersInTheCollapsedView() {
        val normal = "Read a chapter of my book today" // 31 characters
        for (lang in Language.entries) for (id in listOf("go_back_rotation", "linked_intention")) {
            val body = renderer.render(id, lang, "Feed", 20, normal).body
            assertTrue(body.indexOf(normal) <= intentionBound)
            assertTrue(body.take(collapsedChars).contains(normal.take(25)), "$lang $id")
        }
    }

    @Test
    fun theFixedTextOfEveryTemplateHasNoForbiddenTermsAndTheLongestIntentionStillFits160() {
        val longest = "a".repeat(80)
        for (lang in Language.entries) for (id in listOf("go_back_rotation", "linked_intention")) for (minutes in listOf(0L, 1L, 99_999L)) {
            val body = renderer.render(id, lang, "A".repeat(60), minutes, longest).body
            assertTrue(cp(body) <= 160, "$lang $id has ${cp(body)} code points")
            assertTrue(body.startsWith(leads.getValue(lang)), "$lang $id: the Intention stays first after truncation")
            val fixed = renderer.render(id, lang, "A".repeat(60), minutes, "").body
            assertEquals(emptyList<String>(), ForbiddenTerms.find(lang, ForbiddenSet.INVITATION_TONE, fixed), "$lang $id")
            assertEquals(emptyList<String>(), ForbiddenTerms.find(lang, ForbiddenSet.NEUTRALITY, fixed), "$lang $id")
        }
    }

    @Test
    fun surrogatePairsCountAsOneCodePointAndAreNeverSplitByTruncation() {
        val emoji = "😀"
        val intention = emoji.repeat(80)
        assertTrue(cp(renderer.render("go_back_rotation", Language.EN, "Feed", 20, intention).body) <= 160) // fits whole
        val body = renderer.render("go_back_rotation", Language.EN, "A".repeat(40), 20, intention).body // forces truncation
        assertTrue(cp(body) <= 160)
        assertTrue(body.contains("…" + " - Would you like"), body)
        // No lone surrogate anywhere.
        var i = 0
        while (i < body.length) {
            val c = body[i]
            if (Character.isHighSurrogate(c)) { assertTrue(i + 1 < body.length && Character.isLowSurrogate(body[i + 1])); i++ }
            else assertTrue(!Character.isLowSurrogate(c))
            i++
        }
        // A longer app label is trimmed to 40 code points plus the mark.
        val longApp = renderer.render("go_back_rotation", Language.EN, "😀".repeat(60), 5, "Read").body
        assertTrue(longApp.contains("😀".repeat(40) + "…"))
    }

    @Test
    fun truncationKeepsKMinusOneCodePointsStripsTrailingSpacesAndAddsTheMark() {
        // Rendered with an empty Intention the EN rotation template for "Feed", 20 minutes has a fixed length; leave room 10.
        val fixedLength = cp(renderer.render("go_back_rotation", Language.EN, "Feed", 20, "").body)
        val room = 160 - fixedLength
        val intention = "abcdefgh " + "x".repeat(room) // longer than the room, with a space right at the cut
        val shown = renderer.render("go_back_rotation", Language.EN, "Feed", 20, intention).body.shownIntention()
        assertEquals(room, cp(shown)) // room - 1 kept code points plus the mark
        assertTrue(shown.endsWith("…"))
        val exact = "a".repeat(room)
        assertEquals(exact, renderer.render("go_back_rotation", Language.EN, "Feed", 20, exact).body.shownIntention())
    }

    // D19-N1: truncation of the Intention text cuts only on grapheme boundaries; the 160 limit stays in code points.
    @Test
    fun d19n1_truncationNeverSplitsFlagZwjOrCombiningMark() {
        val fixedLength = cp(renderer.render("go_back_rotation", Language.EN, "Feed", 20, "").body)
        val room = 160 - fixedLength
        val flag = "\uD83C\uDDEA\uD83C\uDDF8"
        val family = "\uD83D\uDC68\u200D\uD83D\uDC69\u200D\uD83D\uDC67"
        val acute = "e\u0301"
        for (cluster in listOf(flag, family, acute)) {
            val clusterCp = cp(cluster)
            // Put the cluster so that the code-point budget (room - 1) ends in the middle of it.
            val prefix = "a".repeat(room - 1 - clusterCp + 1)
            val intention = prefix + cluster + "z".repeat(5)
            val shown = renderer.render("go_back_rotation", Language.EN, "Feed", 20, intention).body
                .shownIntention()
            assertEquals(prefix + "\u2026", shown, "cluster of ${cluster.length} units must be dropped whole")
            assertTrue(cp(renderer.render("go_back_rotation", Language.EN, "Feed", 20, intention).body) <= 160)
        }
        // A cluster that fits exactly in the budget is kept whole.
        val fits = "a".repeat(room - 1 - cp(family)) + family + "z".repeat(5)
        val shown = renderer.render("go_back_rotation", Language.EN, "Feed", 20, fits).body.shownIntention()
        assertEquals("a".repeat(room - 1 - cp(family)) + family + "\u2026", shown)
    }
    @Test
    fun trailingSpacesBeforeTheMarkAreStripped() {
        val fixedLength = cp(renderer.render("go_back_rotation", Language.EN, "Feed", 20, "").body)
        val room = 160 - fixedLength
        val intention = "a".repeat(room - 2) + "  " + "b".repeat(10) // the cut (room - 1 code points) lands right after two spaces
        val shown = renderer.render("go_back_rotation", Language.EN, "Feed", 20, intention).body.shownIntention()
        assertEquals("a".repeat(room - 2) + "…", shown)
    }

    @Test
    fun substitutionIsSinglePass() {
        // A value that looks like a placeholder is not substituted again.
        val body = renderer.render("go_back_rotation", Language.EN, "<intention>", 5, "<n>").body
        assertEquals("Back to: <n> - Would you like to pick it up? You have been in <intention> for 5 minutes.", body)
    }

    @Test
    fun forbiddenTermsAreFoundAfterNormalization() {
        assertEquals(listOf("exito"), ForbiddenTerms.find(Language.ES, ForbiddenSet.NEUTRALITY, "El ÉXITO de hoy"))
        assertTrue(ForbiddenTerms.find(Language.EN, ForbiddenSet.INVITATION_TONE, "You SHOULD stop").isNotEmpty())
        assertTrue(ForbiddenTerms.find(Language.EN, ForbiddenSet.INVITATION_TONE, "You can\u2019t continue").isNotEmpty())
        assertTrue(ForbiddenTerms.find(Language.ES, ForbiddenSet.INVITATION_TONE, "Deberías parar").isNotEmpty())
        assertTrue(ForbiddenTerms.find(Language.EN, ForbiddenSet.NEUTRALITY, "Your streak ended").isNotEmpty())
        // INVITATION_TONE is a superset of NEUTRALITY; NEUTRALITY does not include tone-only roots.
        assertTrue(ForbiddenTerms.find(Language.EN, ForbiddenSet.NEUTRALITY, "You should").isEmpty())
        assertTrue(ForbiddenTerms.find(Language.ES, ForbiddenSet.NEUTRALITY, "Llevas 5 minutos").isEmpty())
    }

    @Test
    fun catalogFailsAtStartUpForMissingKeysEmptyValuesAndPlaceholderMismatch() {
        val good = Language.entries.associateWith { ClasspathTemplateSource().load(it) }
        fun source(edit: (Language, MutableMap<String, String>) -> Unit) = object : TemplateSource {
            override fun load(language: Language): Map<String, String> = good.getValue(language).toMutableMap().also { edit(language, it) }
        }
        assertThrows(TemplateCatalogException::class.java) { TemplateCatalog(source { l, m -> if (l == Language.ES) m.remove("linked_intention") }) }
        assertThrows(TemplateCatalogException::class.java) { TemplateCatalog(source { l, m -> if (l == Language.ES) m["go_back_rotation.one"] = "" }) }
        assertThrows(TemplateCatalogException::class.java) { TemplateCatalog(source { l, m -> if (l == Language.ES) m["linked_intention"] = "Sin marcador" }) }
        assertThrows(TemplateCatalogException::class.java) { TemplateCatalog(source { l, m -> if (l == Language.ES) m["extra"] = "x" }) }
        TemplateCatalog(source { _, _ -> }) // unchanged fixture is accepted
    }

    @Test
    fun inMemorySourceWorksWithoutTheClasspath() {
        val mem = object : TemplateSource {
            override fun load(language: Language): Map<String, String> = mapOf(
                "go_back_rotation.zero" to "Z <app> <intention>", "go_back_rotation.one" to "O <app> <n> <intention>",
                "go_back_rotation.other" to "T <app> <n> <intention>", "linked_intention" to "L <intention>",
            )
        }
        val rr = TemplateRenderer(TemplateCatalog(mem), TextRules())
        assertEquals("T Feed 7 Read", rr.render("go_back_rotation", Language.ES, "Feed", 7, "Read").body)
    }

    @Test
    fun parserHandlesCommentsBlankLinesBomAndDuplicates() {
        assertEquals(mapOf("a" to "x=y", "b" to "z"), ClasspathTemplateSource.parse("\uFEFF# c\n\na = x=y\nb=z\n"))
        assertThrows(TemplateCatalogException::class.java) { ClasspathTemplateSource.parse("a=1\na=2") }
        assertThrows(TemplateCatalogException::class.java) { ClasspathTemplateSource.parse("no equals") }
    }
}
