package com.fuga.app.core.theme

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import kotlin.math.pow

/**
 * Authoritative WCAG 2.x contrast check (D26, requirement 14.3) of the closed pair list of design.md "Contrast matrix",
 * for Bosque and Mar in dark and light (Páramo and Atardecer join in tasks 19.11 and 19.12). 26 pairs x 4 combinations.
 * Thresholds: 4.5:1 text, 3:1 graphics and borders. This test is authoritative over the documents.
 * The calculated ratios of the design.md table are pinned too (tolerance 0.011, they are rounded to 2 decimals).
 */
class ContrastTest {

    private fun channel(v: Int): Double {
        val s = v / 255.0
        return if (s <= 0.03928) s / 12.92 else ((s + 0.055) / 1.055).pow(2.4)
    }

    private fun luminance(argb: Long): Double {
        val r = ((argb shr 16) and 0xFF).toInt()
        val g = ((argb shr 8) and 0xFF).toInt()
        val b = (argb and 0xFF).toInt()
        return 0.2126 * channel(r) + 0.7152 * channel(g) + 0.0722 * channel(b)
    }

    private fun ratio(a: Long, b: Long): Double {
        val la = luminance(a)
        val lb = luminance(b)
        return (maxOf(la, lb) + 0.05) / (minOf(la, lb) + 0.05)
    }

    private class Pair(
        val name: String,
        val fg: (RoleTokens) -> Long,
        val bg: (RoleTokens) -> Long,
        val needs: Double,
        /** Ratio in design.md for Bosque dark and light. */
        val dark: Double,
        val light: Double,
    )

    private val text = 4.5
    private val graphic = 3.0

    /** The 26 pair names of design.md "Contrast matrix", in the same order, with Bosque D and L ratios. */
    private val pairs = listOf(
        Pair("text_on_fondo", { it.texto }, { it.fondo }, text, 14.86, 14.70),
        Pair("text_on_superficie", { it.texto }, { it.superficie }, text, 13.22, 13.59),
        Pair("text_on_superficieElevada", { it.texto }, { it.superficieElevada }, text, 11.33, 16.04),
        Pair("textSoft_on_fondo", { it.textoSuave }, { it.fondo }, text, 8.19, 6.09),
        Pair("textSoft_on_superficie", { it.textoSuave }, { it.superficie }, text, 7.28, 5.63),
        Pair("textSoft_on_superficieElevada", { it.textoSuave }, { it.superficieElevada }, text, 6.24, 6.64),
        Pair("onPrimary_on_primario", { it.sobrePrimario }, { it.primario }, text, 10.11, 6.38),
        Pair("onPrimarySoft_on_primarioSuave", { it.sobrePrimarioSuave }, { it.primarioSuave }, text, 8.08, 10.09),
        Pair("primaryText_on_fondo", { it.primario }, { it.fondo }, text, 9.91, 5.85),
        Pair("primaryText_on_superficie", { it.primario }, { it.superficie }, text, 8.81, 5.41),
        Pair("primaryText_on_superficieElevada", { it.primario }, { it.superficieElevada }, text, 7.55, 6.38),
        Pair("primaryGraphic_on_fondo", { it.primario }, { it.fondo }, graphic, 9.91, 5.85),
        Pair("primaryGraphic_on_superficie", { it.primario }, { it.superficie }, graphic, 8.81, 5.41),
        Pair("primaryIcon_on_primarioSuave", { it.primario }, { it.primarioSuave }, text, 5.64, 4.93),
        Pair("intention_on_fondo", { it.intencion }, { it.fondo }, text, 8.40, 6.61),
        Pair("intention_on_superficie", { it.intencion }, { it.superficie }, text, 7.47, 6.11),
        Pair("intention_on_intencionContenedor", { it.intencion }, { it.intencionContenedor }, text, 6.60, 5.56),
        Pair("onIntentionContainer_on_intencionContenedor", { it.sobreIntencionContenedor }, { it.intencionContenedor }, text, 10.59, 10.88),
        Pair("error_on_fondo", { it.error }, { it.fondo }, text, 8.70, 5.79),
        Pair("error_on_superficie", { it.error }, { it.superficie }, text, 7.74, 5.36),
        Pair("error_on_superficieElevada", { it.error }, { it.superficieElevada }, text, 6.63, 6.32),
        Pair("fieldBorder_on_fondo", { it.contornoCampo }, { it.fondo }, graphic, 4.22, 3.39),
        Pair("fieldBorder_on_superficie", { it.contornoCampo }, { it.superficie }, graphic, 3.75, 3.13),
        Pair("fieldBorder_on_superficieElevada", { it.contornoCampo }, { it.superficieElevada }, graphic, 3.21, 3.69),
        Pair("navLabel_on_navBar", { it.texto }, { it.superficie }, text, 13.22, 13.59),
        Pair("focusBorder_on_superficie", { it.primario }, { it.superficie }, graphic, 8.81, 5.41),
    )

    /** Decorative uses of design.md: listed, with no threshold. Bosque D and L. */
    private class Decorative(val name: String, val fg: (RoleTokens) -> Long, val bg: (RoleTokens) -> Long, val dark: Double, val light: Double)

    private val decorative = listOf(
        Decorative("divider_contorno_on_fondo", { it.contorno }, { it.fondo }, 1.81, 1.54),
        Decorative("divider_contorno_on_superficie", { it.contorno }, { it.superficie }, 1.61, 1.43),
        Decorative("navIndicator_primarioSuave_on_superficie", { it.primarioSuave }, { it.superficie }, 1.56, 1.10),
    )

    /** Mar [dark, light] ratios of design.md "Contrast matrix", by pair name. */
    private val marExpected = mapOf(
        "text_on_fondo" to doubleArrayOf(14.85, 14.38),
        "text_on_superficie" to doubleArrayOf(12.59, 13.31),
        "text_on_superficieElevada" to doubleArrayOf(10.59, 15.67),
        "textSoft_on_fondo" to doubleArrayOf(8.48, 6.19),
        "textSoft_on_superficie" to doubleArrayOf(7.19, 5.73),
        "textSoft_on_superficieElevada" to doubleArrayOf(6.05, 6.75),
        "onPrimary_on_primario" to doubleArrayOf(9.91, 6.59),
        "onPrimarySoft_on_primarioSuave" to doubleArrayOf(8.14, 10.13),
        "primaryText_on_fondo" to doubleArrayOf(9.52, 6.05),
        "primaryText_on_superficie" to doubleArrayOf(8.07, 5.60),
        "primaryText_on_superficieElevada" to doubleArrayOf(6.79, 6.59),
        "primaryGraphic_on_fondo" to doubleArrayOf(9.52, 6.05),
        "primaryGraphic_on_superficie" to doubleArrayOf(8.07, 5.60),
        "primaryIcon_on_primarioSuave" to doubleArrayOf(5.53, 5.05),
        "intention_on_fondo" to doubleArrayOf(8.38, 6.62),
        "intention_on_superficie" to doubleArrayOf(7.10, 6.13),
        "intention_on_intencionContenedor" to doubleArrayOf(6.60, 5.56),
        "onIntentionContainer_on_intencionContenedor" to doubleArrayOf(10.59, 10.88),
        "error_on_fondo" to doubleArrayOf(8.68, 5.80),
        "error_on_superficie" to doubleArrayOf(7.36, 5.37),
        "error_on_superficieElevada" to doubleArrayOf(6.19, 6.32),
        "fieldBorder_on_fondo" to doubleArrayOf(4.43, 3.56),
        "fieldBorder_on_superficie" to doubleArrayOf(3.76, 3.30),
        "fieldBorder_on_superficieElevada" to doubleArrayOf(3.16, 3.88),
        "navLabel_on_navBar" to doubleArrayOf(12.59, 13.31),
        "focusBorder_on_superficie" to doubleArrayOf(8.07, 5.60),
    )

    /** Mar [dark, light] decorative ratios of design.md. */
    private val marDecorative = mapOf(
        "divider_contorno_on_fondo" to doubleArrayOf(1.87, 1.53),
        "divider_contorno_on_superficie" to doubleArrayOf(1.58, 1.41),
        "navIndicator_primarioSuave_on_superficie" to doubleArrayOf(1.46, 1.11),
    )

    /** Names are "<landscape> dark" and "<landscape> light"; the expected ratio comes from the Landscape of the name. */
    private val modes = listOf(
        "bosque dark" to PaletteTokens.bosqueDark, "bosque light" to PaletteTokens.bosqueLight,
        "mar dark" to PaletteTokens.marDark, "mar light" to PaletteTokens.marLight,
    )

    private fun expectedOf(modeName: String, p: Pair): Double = when {
        modeName.startsWith("mar") -> marExpected.getValue(p.name)[if (modeName.endsWith("dark")) 0 else 1]
        modeName.endsWith("dark") -> p.dark
        else -> p.light
    }

    private fun expectedOf(modeName: String, d: Decorative): Double = when {
        modeName.startsWith("mar") -> marDecorative.getValue(d.name)[if (modeName.endsWith("dark")) 0 else 1]
        modeName.endsWith("dark") -> d.dark
        else -> d.light
    }

    @Test
    fun everyShippedLandscapeIsCoveredByThisTest() {
        for (landscape in Landscape.entries) {
            val name = landscape.name.lowercase()
            assertTrue(modes.any { it.first == "$name dark" && it.second == PaletteTokens.of(landscape, true) }, "$name dark")
            assertTrue(modes.any { it.first == "$name light" && it.second == PaletteTokens.of(landscape, false) }, "$name light")
        }
        assertEquals(26, marExpected.size)
        assertEquals(pairs.map { it.name }.toSet(), marExpected.keys)
    }

    @Test
    fun theListHasExactlyTheTwentySixNamesOfTheDesignMatrix() {
        val expected = listOf(
            "text_on_fondo", "text_on_superficie", "text_on_superficieElevada",
            "textSoft_on_fondo", "textSoft_on_superficie", "textSoft_on_superficieElevada",
            "onPrimary_on_primario", "onPrimarySoft_on_primarioSuave",
            "primaryText_on_fondo", "primaryText_on_superficie", "primaryText_on_superficieElevada",
            "primaryGraphic_on_fondo", "primaryGraphic_on_superficie", "primaryIcon_on_primarioSuave",
            "intention_on_fondo", "intention_on_superficie", "intention_on_intencionContenedor",
            "onIntentionContainer_on_intencionContenedor",
            "error_on_fondo", "error_on_superficie", "error_on_superficieElevada",
            "fieldBorder_on_fondo", "fieldBorder_on_superficie", "fieldBorder_on_superficieElevada",
            "navLabel_on_navBar", "focusBorder_on_superficie",
        )
        assertEquals(26, expected.size)
        assertEquals(expected, pairs.map { it.name })
        assertEquals(expected.size, pairs.map { it.name }.toSet().size, "duplicate pair name")
    }

    @Test
    fun everyPairMeetsItsThresholdInBothModes() {
        val failures = mutableListOf<String>()
        for ((modeName, tokens) in modes) {
            pairs.forEach { p ->
                val r = ratio(p.fg(tokens), p.bg(tokens))
                val ok = r >= p.needs
                println("CONTRAST | %-5s | %-46s | %6.2f | min %.1f | %s".format(modeName, p.name, r, p.needs, if (ok) "PASS" else "FAIL"))
                if (!ok) failures += "$modeName: ${p.name} = %.2f (< %.1f)".format(r, p.needs)
            }
        }
        assertTrue(failures.isEmpty(), failures.joinToString("; "))
    }

    @Test
    fun computedRatiosMatchTheDesignTable() {
        for ((modeName, tokens) in modes) {
            pairs.forEach { p ->
                val expected = expectedOf(modeName, p)
                assertEquals(expected, ratio(p.fg(tokens), p.bg(tokens)), 0.011, "$modeName ${p.name}")
            }
        }
    }

    @Test
    fun minimumRatioPerPairTypeIsReported() {
        val groups = linkedMapOf(
            "text" to listOf("text_on_fondo", "text_on_superficie", "text_on_superficieElevada"),
            "textSoft" to listOf("textSoft_on_fondo", "textSoft_on_superficie", "textSoft_on_superficieElevada"),
            "onPrimary" to listOf("onPrimary_on_primario"),
            "onPrimarySoft" to listOf("onPrimarySoft_on_primarioSuave"),
            "primaryText" to listOf("primaryText_on_fondo", "primaryText_on_superficie", "primaryText_on_superficieElevada"),
            "primaryIcon" to listOf("primaryIcon_on_primarioSuave"),
            "intention" to listOf("intention_on_fondo", "intention_on_superficie", "intention_on_intencionContenedor"),
            "onIntentionContainer" to listOf("onIntentionContainer_on_intencionContenedor"),
            "error" to listOf("error_on_fondo", "error_on_superficie", "error_on_superficieElevada"),
            "fieldBorder" to listOf("fieldBorder_on_fondo", "fieldBorder_on_superficie", "fieldBorder_on_superficieElevada"),
            "focusBorder" to listOf("focusBorder_on_superficie"),
        )
        for ((group, names) in groups) {
            val min = pairs.filter { it.name in names }.minOf { p -> modes.minOf { (_, t) -> ratio(p.fg(t), p.bg(t)) } }
            println("CONTRAST-MIN | %-20s | %.2f".format(group, min))
        }
    }

    @Test
    fun navigationIsCarriedByIconAndLabelNotByTheIndicatorPill() {
        // D26: the pill (primarioSuave on superficie) is decorative. The icon (primario on primarioSuave) and the label
        // (texto on the bar) carry the selected state and pass their own thresholds in the pair list above.
        for ((modeName, tokens) in modes) {
            val pill = ratio(tokens.primarioSuave, tokens.superficie)
            assertTrue(pill < graphic, "$modeName: the pill is not meant to pass 3:1 (is ${"%.2f".format(pill)}), so no test may rely on it")
            assertTrue(pairs.any { it.name == "primaryIcon_on_primarioSuave" && it.needs == text })
            assertTrue(pairs.any { it.name == "navLabel_on_navBar" && it.needs == text })
        }
        assertTrue(pairs.none { it.name.contains("indicator", ignoreCase = true) || it.name.contains("Indicator") })
    }

    @Test
    fun decorativeUsesAreListedAndHaveNoThreshold() {
        for ((modeName, tokens) in modes) {
            decorative.forEach { d ->
                val expected = expectedOf(modeName, d)
                val r = ratio(d.fg(tokens), d.bg(tokens))
                assertEquals(expected, r, 0.011, "$modeName ${d.name}")
                assertTrue(r < graphic, "${d.name} must stay decorative (no meaning carried by it alone)")
                assertTrue(pairs.none { it.name == d.name }, "${d.name} is decorative and must not be in the threshold list")
            }
        }
    }

    @Test
    fun textOnTheIntentionContainerIsLegibleToo() {
        // Not a pair of the matrix: texto is the content color of the pass-1 Intention surface (maps to intencionContenedor).
        for ((modeName, tokens) in modes) {
            val r = ratio(tokens.texto, tokens.intencionContenedor)
            assertTrue(r >= text, "$modeName texto on intencionContenedor = $r")
        }
    }

    @Test
    fun ratioFunctionMatchesKnownValues() {
        assertEquals(21.0, ratio(0xFF000000, 0xFFFFFFFF), 0.01)
        assertEquals(1.0, ratio(0xFF336699, 0xFF336699), 0.0001)
    }
}
