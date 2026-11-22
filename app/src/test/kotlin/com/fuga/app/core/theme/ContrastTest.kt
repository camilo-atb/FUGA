package com.fuga.app.core.theme

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import kotlin.math.abs
import kotlin.math.pow

/**
 * Authoritative WCAG contrast check (D25, 14.3, 17.10) over the closed list of color pairs
 * the theme uses in both modes. Normal text >= 4.5:1; large text and graphics >= 3:1.
 * Run with `-i` or read the test report to see the ratio table printed below.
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

    private fun check(modeName: String, tokens: PaletteTokens.ModeTokens) {
        val failures = mutableListOf<String>()
        PaletteTokens.pairs(tokens).forEach { p ->
            val r = ratio(p.foreground, p.background)
            val ok = r >= p.level.minRatio
            println("CONTRAST | %-5s | %-66s | %6.2f | min %.1f | %s".format(modeName, p.name, r, p.level.minRatio, if (ok) "PASS" else "FAIL"))
            if (!ok) failures += "$modeName: ${p.name} = %.2f (< %.1f)".format(r, p.level.minRatio)
        }
        assertTrue(failures.isEmpty(), failures.joinToString("; "))
    }

    @Test
    fun lightPairsMeetWcag() = check("light", PaletteTokens.light)

    @Test
    fun darkPairsMeetWcag() = check("dark", PaletteTokens.dark)

    @Test
    fun basePaletteIsUnchanged() {
        assertEquals(0xFF1773CF, PaletteTokens.BLUE)
        assertEquals(0xFF9333EA, PaletteTokens.PURPLE)
        assertEquals(0xFF10B981, PaletteTokens.GREEN)
        assertEquals(0xFF0F172A, PaletteTokens.DARK_BACKGROUND)
        assertEquals(0xFFF8FAFC, PaletteTokens.LIGHT_BACKGROUND)
        assertEquals(0xFF1E293B, PaletteTokens.SLATE)
        assertEquals(0xFF312E81, PaletteTokens.DEEP_ACCENT)
    }

    @Test
    fun ratioFunctionMatchesKnownValues() {
        assertEquals(21.0, ratio(0xFF000000, 0xFFFFFFFF), 0.01)
        // Documented in requirements 17.10: slate on light background 13.98.
        assertTrue(abs(ratio(PaletteTokens.SLATE, PaletteTokens.LIGHT_BACKGROUND) - 13.98) < 0.05)
    }

    @Test
    fun baseGreenFailsAsLightTextSoTheApprovedVariantIsRequired() {
        assertTrue(ratio(PaletteTokens.GREEN, PaletteTokens.LIGHT_BACKGROUND) < 3.0)
        assertTrue(ratio(PaletteTokens.GREEN_ON_LIGHT, PaletteTokens.LIGHT_BACKGROUND) >= 4.5)
    }

    @Test
    fun surfaceBlendsAreComputedFromPaletteTokensOnly() {
        // Documented in docs/visual-direction.md (first visual pass): a low-alpha blend of a base color over its page.
        assertEquals(0xFFE2EDF8, PaletteTokens.light.stateSurface)
        assertEquals(0xFFF0EAFB, PaletteTokens.light.intentionSurface)
        assertEquals(PaletteTokens.blend(PaletteTokens.BLUE, PaletteTokens.LIGHT_BACKGROUND, 0.10), PaletteTokens.light.stateSurface)
        assertEquals(PaletteTokens.blend(PaletteTokens.PURPLE, PaletteTokens.LIGHT_BACKGROUND, 0.08), PaletteTokens.light.intentionSurface)
        assertEquals(PaletteTokens.blend(PaletteTokens.BLUE_ON_DARK, PaletteTokens.SLATE, 0.14), PaletteTokens.dark.stateSurface)
        assertEquals(PaletteTokens.blend(PaletteTokens.PURPLE_ON_DARK, PaletteTokens.SLATE, 0.14), PaletteTokens.dark.intentionSurface)
        assertEquals(PaletteTokens.WHITE, PaletteTokens.light.neutralSurface)
        assertEquals(PaletteTokens.SLATE, PaletteTokens.dark.neutralSurface)
    }

    @Test
    fun everyNewSurfaceHasItsTextAndGraphicPairsInBothModes() {
        for (mode in listOf(PaletteTokens.light, PaletteTokens.dark)) {
            val names = PaletteTokens.pairs(mode).map { it.name }
            for (surface in listOf("neutralSurface", "stateSurface", "intentionSurface")) {
                assertTrue(names.any { it.startsWith("onSurface on $surface") }, "no text pair for $surface")
            }
            assertTrue(names.any { it.contains("icon") && it.contains("stateSurface") })
            assertTrue(names.any { it.contains("secondary icon vs intentionSurface") })
            assertTrue(names.any { it.contains("Demo banner") })
        }
    }
}