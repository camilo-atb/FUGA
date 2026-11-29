package com.fuga.app.rato

import com.fuga.app.history.HistoryTimeFormatter
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.w3c.dom.Element
import java.io.File
import java.time.ZoneId
import java.time.ZonedDateTime
import java.util.Locale
import javax.xml.parsers.DocumentBuilderFactory

/**
 * The "since" lines of the Rato carry no article before the time (Spanish "desde 1:05 p. m.", never "desde las 1:05"),
 * whatever the hour (PASO 1; visual-design 8.1 and 8.10).
 */
class RatoTimeLineTest {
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

    private val es = listOf("rato_since_space", "rato_since_manual", "home_rato_line_space", "home_rato_line_manual")

    private fun lines(dir: String, time: String): List<String> = listOf(
        String.format(string(dir, "rato_since_space"), "Desk", time),
        String.format(string(dir, "rato_since_manual"), time),
        String.format(string(dir, "home_rato_line_space"), "Desk", time, "42 min"),
        String.format(string(dir, "home_rato_line_manual"), time, "42 min"),
    )

    @Test
    fun spanishLinesHaveNoArticleBeforeAnyHour() {
        for (time in listOf("1:05 p. m.", "6:24 p. m.", "12:00 a. m.", "9:10 a. m.")) {
            for (line in lines("values-es", time)) {
                assertTrue(line.contains("desde $time", ignoreCase = true), line)
                assertFalse(Regex("desde (las?|el) ", RegexOption.IGNORE_CASE).containsMatchIn(line), line)
                assertFalse(line.contains("las ${time.substringBefore(':')}:"), line)
            }
        }
    }

    @Test
    fun englishLinesKeepTheirShapeForAnyHour() {
        for (time in listOf("1:05 PM", "6:24 PM", "12:00 AM", "9:10 AM")) {
            for (line in lines("values", time)) {
                assertTrue(line.contains("since $time", ignoreCase = true), line)
                assertFalse(line.contains("at the ") || line.contains("since the "), line)
            }
        }
    }

    @Test
    fun noSpanishRatoStringStillSaysDesdeLasOrDesdeLa() {
        for (key in es) assertFalse(Regex("desde las? ", RegexOption.IGNORE_CASE).containsMatchIn(string("values-es", key)), key)
    }

    @Test
    fun theRealTimeFormatterFeedsTheLinesWithoutAnArticle() {
        val zone = ZoneId.of("UTC")
        for ((locale, dir) in listOf(Locale.forLanguageTag("es-US") to "values-es", Locale.US to "values")) {
            val formatter = HistoryTimeFormatter({ zone }, { locale })
            for ((hour, minute) in listOf(1 to 5, 18 to 24, 0 to 0, 9 to 10)) {
                val ms = ZonedDateTime.of(2026, 11, 28, hour, minute, 0, 0, zone).toInstant().toEpochMilli()
                val label = formatter.timeOnly(ms)
                assertTrue(label.startsWith("${if (hour % 12 == 0) 12 else hour % 12}:"), label)
                val line = lines(dir, label)[2]
                assertFalse(line.contains("las ${label.substringBefore(':')}:"), line)
                assertEquals(1, Regex(Regex.escape(label)).findAll(line).count(), line)
            }
        }
    }
}
