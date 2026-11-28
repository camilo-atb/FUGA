package com.fuga.app.core.theme

import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontListFontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.font.ResourceFont
import androidx.compose.ui.unit.sp
import com.fuga.app.R
import java.io.File
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertSame
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

/** Task 19.1: packaged fonts, OFL notices, no downloadable fonts, and the typography scale (D27). */
class FugaTypographyTest {
    private val resDir = File(System.getProperty("app.res.dir"))
    private val mainDir = resDir.parentFile
    private val assetsDir = File(mainDir, "assets/licenses")

    // 1. Resources
    @Test
    fun fontResourcesAreGeneratedAndFilesExist() {
        listOf(R.font.figtree_regular, R.font.figtree_medium, R.font.figtree_semibold, R.font.fraunces_soft_regular)
            .forEach { assertTrue(it != 0) }
        listOf("figtree_regular", "figtree_medium", "figtree_semibold", "fraunces_soft_regular").forEach {
            val file = File(resDir, "font/$it.ttf")
            assertTrue(file.isFile && file.length() > 10_000, "missing or empty font $it")
            // TrueType magic number.
            assertEquals(listOf(0, 1, 0, 0), file.readBytes().take(4).map { b -> b.toInt() })
        }
    }

    @Test
    fun oflNoticePerFamilyIsShipped() {
        mapOf("OFL-Figtree.txt" to "The Figtree Project Authors", "OFL-Fraunces.txt" to "The Fraunces Project Authors").forEach { (name, owner) ->
            val text = File(assetsDir, name).readText()
            assertTrue(text.contains("Copyright"), name)
            assertTrue(text.contains(owner), name)
            assertTrue(text.contains("SIL OPEN FONT LICENSE Version 1.1"), name)
        }
    }

    // 2. No downloadable fonts
    @Test
    fun noDownloadableFontsInSourcesResourcesOrDependencies() {
        val forbidden = listOf("fontProvider", "font-certificates", "GoogleFont", "google-fonts", "fonts.googleapis", "com.google.android.gms.fonts")
        val files = listOf(File(mainDir, "kotlin"), resDir, File(mainDir, "AndroidManifest.xml"))
            .flatMap { it.walkTopDown().filter { f -> f.isFile && f.extension in setOf("kt", "xml") }.toList() }
        assertTrue(files.isNotEmpty())
        files.forEach { f ->
            val text = f.readText()
            forbidden.forEach { assertFalse(text.contains(it), "${f.name} contains $it") }
        }
        val gradle = File(mainDir.parentFile.parentFile, "build.gradle.kts").readText()
        assertFalse(gradle.contains("google-fonts") || gradle.contains("ui-text-google-fonts"))
        val catalog = File(mainDir.parentFile.parentFile.parentFile, "gradle/libs.versions.toml").readText()
        assertFalse(catalog.contains("ui-text-google-fonts"))
    }

    // 4. Glyph coverage, read from the cmap (format 4) of each shipped file
    @Test
    fun everyShippedFontCoversTheSpanishCharacters() {
        val required = "ñÑáéíóúÁÉÍÓÚüÜ¿¡«»…—–“”‘’€.,;:!?()-0123456789"
        listOf("figtree_regular", "figtree_medium", "figtree_semibold", "fraunces_soft_regular").forEach { name ->
            val covered = cmapFormat4(File(resDir, "font/$name.ttf").readBytes())
            val missing = required.filter { it.code !in covered }
            assertEquals("", missing, "$name misses glyphs")
        }
    }

    private fun cmapFormat4(b: ByteArray): Set<Int> {
        fun u16(o: Int) = ((b[o].toInt() and 0xFF) shl 8) or (b[o + 1].toInt() and 0xFF)
        fun u32(o: Int) = (u16(o).toLong() shl 16) or u16(o + 2).toLong()
        val tables = u16(4)
        var cmap = -1
        for (i in 0 until tables) {
            val rec = 12 + i * 16
            if (String(b, rec, 4, Charsets.US_ASCII) == "cmap") cmap = u32(rec + 8).toInt()
        }
        check(cmap >= 0) { "no cmap table" }
        var sub = -1
        for (i in 0 until u16(cmap + 2)) {
            val rec = cmap + 4 + i * 8
            if (u16(rec) == 3 && u16(rec + 2) == 1) sub = cmap + u32(rec + 4).toInt()
        }
        check(sub >= 0 && u16(sub) == 4) { "no (3,1) format 4 subtable" }
        val segX2 = u16(sub + 6)
        val endBase = sub + 14
        val startBase = endBase + segX2 + 2
        val deltaBase = startBase + segX2
        val rangeBase = deltaBase + segX2
        val out = mutableSetOf<Int>()
        for (s in 0 until segX2 / 2) {
            val end = u16(endBase + 2 * s)
            val start = u16(startBase + 2 * s)
            val delta = u16(deltaBase + 2 * s)
            val range = u16(rangeBase + 2 * s)
            for (c in start..end) {
                if (c == 0xFFFF) continue
                val glyph = if (range == 0) (c + delta) and 0xFFFF else {
                    val g = u16(rangeBase + 2 * s + range + 2 * (c - start))
                    if (g == 0) 0 else (g + delta) and 0xFFFF
                }
                if (glyph != 0) out += c
            }
        }
        return out
    }

    // 3. Typography
    @Test
    fun figtreeFamilyDeclaresWeights400_500_600() {
        val fonts = (FigtreeFamily as FontListFontFamily).fonts
        assertEquals(
            listOf(FontWeight.Normal, FontWeight.Medium, FontWeight.SemiBold),
            fonts.map { it.weight },
        )
        assertEquals(
            listOf(R.font.figtree_regular, R.font.figtree_medium, R.font.figtree_semibold),
            fonts.map { (it as ResourceFont).resId },
        )
    }

    @Test
    fun scaleHasTheExpectedFamiliesSizesAndWeights() {
        val s = FugaTextStylesDefault
        data class Row(val family: FontFamily, val size: Int, val line: Int, val weight: FontWeight)
        val expected = mapOf(
            s.intencionDisplay to Row(FrauncesFamily, 30, 40, FontWeight.Normal),
            s.intencionMedia to Row(FrauncesFamily, 22, 30, FontWeight.Normal),
            s.tituloPantalla to Row(FigtreeFamily, 28, 34, FontWeight.SemiBold),
            s.tituloSeccion to Row(FigtreeFamily, 18, 24, FontWeight.SemiBold),
            s.cuerpo to Row(FigtreeFamily, 16, 24, FontWeight.Normal),
            s.cuerpoSuave to Row(FigtreeFamily, 15, 22, FontWeight.Normal),
            s.etiqueta to Row(FigtreeFamily, 15, 20, FontWeight.SemiBold),
            s.nota to Row(FigtreeFamily, 13, 18, FontWeight.Normal),
        )
        assertEquals(8, expected.size)
        expected.forEach { (style, row) ->
            assertSame(row.family, style.fontFamily)
            assertEquals(row.size.sp, style.fontSize)
            assertEquals(row.line.sp, style.lineHeight)
            assertEquals(row.weight, style.fontWeight)
            assertEquals(0.sp, style.letterSpacing)
        }
        assertTrue(s.nota.fontSize.value >= 12f)
    }

    @Test
    fun materialTypographyUsesFigtreeEverywhereAndMapsTheScale() {
        val t = fugaMaterialTypography()
        val s = FugaTextStylesDefault
        listOf(
            t.displayLarge, t.displayMedium, t.displaySmall, t.headlineLarge, t.headlineMedium, t.headlineSmall,
            t.titleLarge, t.titleMedium, t.titleSmall, t.bodyLarge, t.bodyMedium, t.bodySmall,
            t.labelLarge, t.labelMedium, t.labelSmall,
        ).forEach { assertSame(FigtreeFamily, it.fontFamily) }
        assertEquals(s.tituloPantalla, t.titleLarge)
        assertEquals(s.tituloSeccion, t.titleMedium)
        assertEquals(s.cuerpo, t.bodyLarge)
        assertEquals(s.cuerpoSuave, t.bodyMedium)
        assertEquals(s.nota, t.bodySmall)
        assertEquals(s.etiqueta, t.labelLarge)
    }
}
