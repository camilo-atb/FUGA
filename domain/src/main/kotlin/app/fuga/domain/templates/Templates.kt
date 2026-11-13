package app.fuga.domain.templates

import app.fuga.domain.model.Language
import app.fuga.domain.model.TextRules
import app.fuga.domain.text.Graphemes
import java.io.IOException
import java.text.Normalizer
import java.util.Locale

/** Source of the per-language template maps (key `templateId[.pluralCategory]` -> text with placeholders). */
interface TemplateSource {
    fun load(language: Language): Map<String, String>
}

/** The catalog is incomplete or inconsistent. Raised at construction, never hidden by falling back to another language (17.5). */
class TemplateCatalogException(message: String) : IllegalStateException(message)

/**
 * Production source: one UTF-8 resource per language on the module classpath, `templates/templates_en.properties`
 * and `templates/templates_es.properties`. Format: one `key=value` per line, `#` comments, blank lines ignored,
 * no escape sequences (the value is everything after the first `=`, trimmed). Uses `java.io` only.
 */
class ClasspathTemplateSource(
    private val classLoader: ClassLoader = ClasspathTemplateSource::class.java.classLoader,
) : TemplateSource {
    override fun load(language: Language): Map<String, String> {
        val path = "templates/templates_${language.code()}.properties"
        val stream = classLoader.getResourceAsStream(path) ?: throw TemplateCatalogException("missing resource for $language")
        val text = try {
            stream.use { String(it.readBytes(), Charsets.UTF_8) }
        } catch (e: IOException) {
            throw TemplateCatalogException("cannot read resource for $language")
        }
        return parse(text)
    }

    companion object {
        fun parse(text: String): Map<String, String> {
            val out = LinkedHashMap<String, String>()
            for (raw in text.removePrefix("\uFEFF").lines()) {
                val line = raw.trim()
                if (line.isEmpty() || line.startsWith("#")) continue
                val eq = line.indexOf('=')
                if (eq <= 0) throw TemplateCatalogException("malformed template line")
                val key = line.substring(0, eq).trim()
                val value = line.substring(eq + 1).trim()
                if (out.put(key, value) != null) throw TemplateCatalogException("duplicate template key $key")
            }
            return out
        }
    }
}

/** Resource code of a language (`en`, `es`). Locale-independent. */
fun Language.code(): String = name.lowercase(Locale.ROOT)

/** Plural categories (both shipped languages use `zero`, `one`, `other`). */
enum class PluralCategory { ZERO, ONE, OTHER;
    val suffix: String get() = name.lowercase(Locale.ROOT)
}

object Placeholders {
    const val APP = "app"
    const val MINUTES = "n"
    const val INTENTION = "intention"
    val regex = Regex("<(app|n|intention)>")

    fun of(template: String): Set<String> = regex.findAll(template).map { it.groupValues[1] }.toSet()
}

/**
 * Catalog of Templates built from a [TemplateSource]. Construction validates every shipped language: required keys
 * present and non-empty, and the same key set and placeholder sets in all languages. A problem raises
 * [TemplateCatalogException]; there is no silent fallback to another language.
 */
class TemplateCatalog(source: TemplateSource) {
    private val byLanguage: Map<Language, Map<String, String>> = Language.entries.associateWith { source.load(it) }

    init {
        for ((lang, map) in byLanguage) {
            for (key in REQUIRED_KEYS) {
                val v = map[key] ?: throw TemplateCatalogException("missing template $key for $lang")
                if (v.isBlank()) throw TemplateCatalogException("empty template $key for $lang")
            }
        }
        val reference = byLanguage.getValue(Language.entries.first())
        for ((lang, map) in byLanguage) {
            if (map.keys != reference.keys) throw TemplateCatalogException("key set of $lang differs from the reference language")
            for ((key, text) in map) {
                if (Placeholders.of(text) != Placeholders.of(reference.getValue(key))) {
                    throw TemplateCatalogException("placeholders of $key differ in $lang")
                }
            }
        }
    }

    fun keys(language: Language): Set<String> = byLanguage.getValue(language).keys

    fun text(language: Language, key: String): String =
        byLanguage.getValue(language)[key] ?: throw TemplateCatalogException("missing template $key for $language")

    /** Template for the rotation id (plural categories) or the linked id (single text). */
    fun resolve(language: Language, templateId: String, minutes: Long): String =
        if (templateId == ID_ROTATION) text(language, "$templateId.${pluralCategory(minutes).suffix}") else text(language, templateId)

    companion object {
        const val ID_ROTATION = "go_back_rotation"
        const val ID_LINKED = "linked_intention"

        val REQUIRED_KEYS: List<String> = listOf(
            "$ID_ROTATION.zero", "$ID_ROTATION.one", "$ID_ROTATION.other", ID_LINKED,
        )

        fun pluralCategory(minutes: Long): PluralCategory = when (minutes) {
            0L -> PluralCategory.ZERO
            1L -> PluralCategory.ONE
            else -> PluralCategory.OTHER
        }
    }
}

/** The rendered body and the id of the Template that produced it. */
data class RenderedTemplate(val templateId: String, val body: String)

/**
 * Fills a Template: placeholder substitution in a single pass over the Template (substituted values are never
 * rescanned), `<app>` trimmed to [TextRules.appNameMaxCodePoints] code points plus the ellipsis, and the body limited
 * to [TextRules.bodyMaxCodePoints] code points by truncating ONLY the Intention text. Holds structure, no wording.
 */
class TemplateRenderer(private val catalog: TemplateCatalog, private val rules: TextRules = TextRules()) {

    fun render(templateId: String, language: Language, appName: String, minutes: Long, intentionText: String): RenderedTemplate {
        val template = catalog.resolve(language, templateId, minutes)
        val app = limit(appName, rules.appNameMaxCodePoints)
        val digits = minutes.toString()
        val fixedOnly = fill(template, app, digits, "")
        val room = rules.bodyMaxCodePoints - fixedOnly.codePointCount(0, fixedOnly.length)
        val intention = truncateIntention(intentionText, room)
        return RenderedTemplate(templateId, fill(template, app, digits, intention))
    }

    private fun fill(template: String, app: String, digits: String, intention: String): String =
        Placeholders.regex.replace(template) { m ->
            when (m.groupValues[1]) {
                Placeholders.APP -> app
                Placeholders.MINUTES -> digits
                else -> intention
            }
        }

    private fun limit(text: String, maxCodePoints: Int): String =
        if (text.codePointCount(0, text.length) <= maxCodePoints) text
        else text.substring(0, text.offsetByCodePoints(0, maxCodePoints)) + ELLIPSIS

    /**
     * Whole text if it fits in [room] code points. Otherwise keep the longest run of whole grapheme clusters that
     * uses at most `room - 1` code points (D19-N1: never split a flag, ZWJ sequence or combining mark), strip trailing
     * spaces, add the ellipsis. The body limit stays in code points (7.3).
     */
    private fun truncateIntention(text: String, room: Int): String {
        if (text.codePointCount(0, text.length) <= room) return text
        val budget = maxOf(0, room - 1)
        val bounds = Graphemes.boundaries(text)
        var end = 0
        for (b in bounds) {
            if (text.codePointCount(0, b) > budget) break
            end = b
        }
        return text.substring(0, end).trimEnd() + ELLIPSIS
    }
    companion object {
        /** Fixed truncation mark; not wording. */
        const val ELLIPSIS = "\u2026"
    }
}

enum class ForbiddenSet { NEUTRALITY, INVITATION_TONE }

/**
 * Forbidden-term sets per language (design.md, "Template catalog"). Comparison is on normalized text: lowercase with
 * `Locale.ROOT`, diacritics removed. They apply to FIXED text only; the Intention text belongs to the Person.
 * The sets are reviewed on approval.
 */
object ForbiddenTerms {
    private val neutralityEn = listOf("success", "failure", "fulfilment", "fulfillment", "mission completed", "streak", "penalty")
    private val neutralityEs = listOf("exito", "fracaso", "cumplimiento", "mision completada", "racha", "penalizacion")
    private val toneEn = neutralityEn + listOf("punishment", "guilt", "wasted", "you lost", "you should", "you must", "you have to", "you can't", "block")
    private val toneEs = neutralityEs + listOf("castigo", "culpa", "desperdici", "perdiste", "deberias", "debes", "tienes que", "no puedes", "bloque")

    fun normalize(text: String): String =
        Normalizer.normalize(text.lowercase(Locale.ROOT), Normalizer.Form.NFD).replace(Regex("\\p{M}+"), "")
            .replace('\u2019', '\'')

    /** Terms (already normalized) of [set] for [language]. */
    fun terms(language: Language, set: ForbiddenSet): List<String> = when (language) {
        Language.EN -> if (set == ForbiddenSet.NEUTRALITY) neutralityEn else toneEn
        Language.ES -> if (set == ForbiddenSet.NEUTRALITY) neutralityEs else toneEs
    }

    /** Forbidden terms found in [text] (normalized comparison, substring match on the roots). Empty when clean. */
    fun find(language: Language, set: ForbiddenSet, text: String): List<String> {
        val n = normalize(text)
        return terms(language, set).filter { n.contains(it) }
    }
}
