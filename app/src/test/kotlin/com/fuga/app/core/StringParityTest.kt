package com.fuga.app.core

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import java.io.File
import java.io.StringReader
import javax.xml.parsers.DocumentBuilderFactory
import org.w3c.dom.Element
import org.xml.sax.InputSource

/** English/Spanish parity of the Android string resources (17.14): keys, placeholders, no blank values. */
class StringParityTest {

    private data class Entry(val value: String, val translatable: Boolean)

    private fun parse(xml: String): Map<String, Entry> {
        val doc = DocumentBuilderFactory.newInstance().newDocumentBuilder().parse(InputSource(StringReader(xml)))
        val nodes = doc.getElementsByTagName("string")
        return (0 until nodes.length).associate {
            val e = nodes.item(it) as Element
            e.getAttribute("name") to Entry(e.textContent, e.getAttribute("translatable") != "false")
        }
    }

    private val placeholder = Regex("%(\\d+\\$)?[sd]")

    /** Returns the list of problems; empty when the two sets agree. */
    private fun compare(en: Map<String, Entry>, es: Map<String, Entry>): List<String> {
        val problems = mutableListOf<String>()
        val enKeys = en.filterValues { it.translatable }.keys
        val esKeys = es.keys
        (enKeys - esKeys).forEach { problems += "missing in es: $it" }
        (esKeys - enKeys).forEach { problems += "only in es: $it" }
        for (key in enKeys intersect esKeys) {
            val a = en.getValue(key).value
            val b = es.getValue(key).value
            if (a.isBlank()) problems += "blank in en: $key"
            if (b.isBlank()) problems += "blank in es: $key"
            if (placeholder.findAll(a).map { it.value }.sorted().toList() !=
                placeholder.findAll(b).map { it.value }.sorted().toList()
            ) {
                problems += "placeholder mismatch: $key"
            }
        }
        return problems
    }

    private fun resFile(dir: String): String {
        val root = System.getProperty("app.res.dir") ?: error("app.res.dir not set")
        return File(root, "$dir/strings.xml").readText(Charsets.UTF_8)
    }

    @Test
    fun englishAndSpanishHaveTheSameKeysAndPlaceholders() {
        val problems = compare(parse(resFile("values")), parse(resFile("values-es")))
        assertTrue(problems.isEmpty(), problems.joinToString("; "))
    }

    @Test
    fun untranslatableStringsAreExplicit() {
        val en = parse(resFile("values"))
        val untranslatable = en.filterValues { !it.translatable }.keys.sorted()
        assertEquals(listOf("app_name", "language_english", "language_spanish"), untranslatable)
    }

    @Test
    fun theCheckReportsMissingKeyPlaceholderAndBlankValue() {
        val en = parse("""<resources><string name="a">x %1${'$'}s</string><string name="b">y</string><string name="c">z</string></resources>""")
        val es = parse("""<resources><string name="a">x</string><string name="c"> </string></resources>""")
        val problems = compare(en, es)
        assertTrue(problems.contains("missing in es: b"))
        assertTrue(problems.contains("placeholder mismatch: a"))
        assertTrue(problems.contains("blank in es: c"))
    }
}
