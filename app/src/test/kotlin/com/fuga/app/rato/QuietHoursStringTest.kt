package com.fuga.app.rato

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Test
import org.w3c.dom.Element
import java.io.File
import javax.xml.parsers.DocumentBuilderFactory

/** Quiet-hours strings carry no article before the hours ("De 1:05 p. m. a 6:24 p. m.", never "desde las 1:05"). */
class QuietHoursStringTest {
    private fun string(dir: String, name: String): String {
        val root = System.getProperty("app.res.dir") ?: error("app.res.dir not set")
        val doc = DocumentBuilderFactory.newInstance().newDocumentBuilder().parse(File(root, "$dir/strings.xml"))
        val nodes = doc.getElementsByTagName("string")
        for (i in 0 until nodes.length) {
            val el = nodes.item(i) as Element
            if (el.getAttribute("name") == name) return el.textContent
        }
        error("missing $name")
    }

    private val pairs = listOf(
        "1:05 p. m." to "6:24 p. m.",
        "6:24 p. m." to "12:00 a. m.",
        "12:00 a. m." to "1:05 p. m.",
    )

    @Test
    fun spanishQuietDescriptionHasNoArticleAndMatchesTheVisibleValueShape() {
        for ((start, end) in pairs) {
            val cd = String.format(string("values-es", "settings_limits_quiet_value_cd"), start, end)
            assertEquals("De $start a $end", cd)
            assertFalse(cd.contains("las ${start.substringBefore(':')}:"), cd)
            assertFalse(Regex("(desde|hasta|de) las ", RegexOption.IGNORE_CASE).containsMatchIn(cd), cd)
        }
    }

    @Test
    fun englishQuietDescriptionKeepsItsShape() {
        for ((start, end) in pairs) {
            assertEquals("From $start to $end", String.format(string("values", "settings_limits_quiet_value_cd"), start, end))
        }
    }
}
