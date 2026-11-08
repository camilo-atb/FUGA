package app.fuga.domain

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import java.io.File

/**
 * Architecture rules for :domain main sources (DD1, technical conventions): no android.* / androidx.*, no
 * java.util.Random, no default Locale, no direct clock access, no logging. Comments are stripped before scanning.
 */
class ArchitectureTest {
    private val mainDir: File = File(System.getProperty("domain.main.dir") ?: "src/main")

    private val forbidden: List<Pair<String, Regex>> = listOf(
        "android.* import or use" to Regex("""\bandroid\.[a-z]"""),
        "androidx.* import or use" to Regex("""\bandroidx\."""),
        "java.util.Random" to Regex("""java\.util\.Random\b"""),
        "kotlin.random" to Regex("""kotlin\.random"""),
        "Random() call" to Regex("""(?<![A-Za-z])Random\s*\("""),
        "Math.random" to Regex("""Math\.random"""),
        "Locale.getDefault" to Regex("""Locale\.getDefault"""),
        "Locale.setDefault" to Regex("""Locale\.setDefault"""),
        "System.currentTimeMillis" to Regex("""System\.currentTimeMillis"""),
        "System.nanoTime" to Regex("""System\.nanoTime"""),
        "java.time now()" to Regex("""\b(Instant|LocalDate|LocalDateTime|LocalTime|ZonedDateTime|OffsetDateTime|Year|YearMonth)\.now\s*\("""),
        "java.time.Clock" to Regex("""Clock\.system"""),
        "ZoneId.systemDefault" to Regex("""ZoneId\.systemDefault|TimeZone\.getDefault"""),
        "default charset" to Regex("""Charset\.defaultCharset|\bString\(\s*[A-Za-z]+\s*\)"""),
        "String.format (default Locale)" to Regex("""\.format\(|String\.format"""),
        "logging" to Regex("""\bprintln\s*\(|\bprint\s*\(|java\.util\.logging|android\.util\.Log|System\.(out|err)"""),
    )

    private fun stripComments(text: String): String =
        text.replace(Regex("""/\*.*?\*/""", RegexOption.DOT_MATCHES_ALL), " ").replace(Regex("""//[^\n]*"""), " ")

    private fun sources(): List<File> = mainDir.walkTopDown().filter { it.isFile && it.extension == "kt" }.toList()

    @Test
    fun mainSourcesExist() {
        assertTrue(sources().size >= 10, "domain main sources not found at ${mainDir.path}")
    }

    @Test
    fun domainMainRespectsTheArchitectureRules() {
        val violations = ArrayList<String>()
        for (f in sources()) {
            val text = stripComments(f.readText(Charsets.UTF_8))
            for ((name, regex) in forbidden) if (regex.containsMatchIn(text)) violations += "${f.name}: $name"
        }
        assertEquals(emptyList<String>(), violations)
    }

    @Test
    fun theRulesActuallyDetectViolations() {
        val sample = "import android.util.Log\nval r = java.util.Random()\nval t = System.currentTimeMillis()\nLocale.getDefault()"
        val hits = forbidden.count { (_, regex) -> regex.containsMatchIn(stripComments(sample)) }
        assertTrue(hits >= 4)
        assertEquals(0, forbidden.count { (_, regex) -> regex.containsMatchIn(stripComments("// android.util.Log in a comment\n/* System.currentTimeMillis */")) })
    }

    @Test
    fun noUrlsOrManifestInDomain() {
        val urls = Regex("""https?://""")
        val offenders = mainDir.walkTopDown().filter { it.isFile }.filter { urls.containsMatchIn(it.readText(Charsets.UTF_8)) }.map { it.name }.toList()
        assertEquals(emptyList<String>(), offenders)
    }
}
