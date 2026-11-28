package com.fuga.app.core.theme

import androidx.compose.ui.graphics.Color
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNotEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import kotlin.math.pow

/**
 * Which role each shared component reads (task 19.3), in every Landscape and mode, and that the pairs the components
 * rely on keep their thresholds. The role pairs of the matrix itself are checked by [ContrastTest]; here only the pairs
 * that are specific to the components are added (chip, outlined action, menu).
 */
class ComponentPalettesTest {
    private val all = Landscape.entries.flatMap { l -> listOf(false, true).map { dark -> Triple(l, dark, FugaColors.from(PaletteTokens.of(l, dark))) } }

    private fun lin(v: Float): Double = v.toDouble().let { if (it <= 0.03928) it / 12.92 else ((it + 0.055) / 1.055).pow(2.4) }
    private fun lum(c: Color) = 0.2126 * lin(c.red) + 0.7152 * lin(c.green) + 0.0722 * lin(c.blue)
    private fun ratio(a: Color, b: Color): Double {
        val (hi, lo) = lum(a).coerceAtLeast(lum(b)) to lum(a).coerceAtMost(lum(b))
        return (hi + 0.05) / (lo + 0.05)
    }

    @Test
    fun actionPaletteFollowsTheHierarchy() {
        for ((l, d, c) in all) {
            val p = actionPalette(c)
            val at = "$l dark=$d"
            assertEquals(c.primario, p.primaryContainer, at)
            assertEquals(c.sobrePrimario, p.primaryContent, at)
            assertEquals(c.primarioSuave, p.secondaryContainer, at)
            assertEquals(c.sobrePrimarioSuave, p.secondaryContent, at)
            assertEquals(c.primario, p.tertiaryContent, at)
            assertEquals(c.error, p.destructiveContent, at)
            // The outlined exception ("Stop detection"): border contornoCampo, label texto, no fill.
            assertEquals(c.contornoCampo, p.outlinedBorder, at)
            assertEquals(c.texto, p.outlinedContent, at)
            assertNotEquals(p.primaryContainer, p.secondaryContainer, at)
        }
    }

    @Test
    fun textFieldBorderIsContornoCampoAndFocusIsPrimario() {
        for ((l, d, c) in all) {
            val p = fieldPalette(c)
            val at = "$l dark=$d"
            assertEquals(c.contornoCampo, p.border, at)
            assertEquals(c.primario, p.focusedBorder, at)
            assertEquals(c.superficie, p.container, at)
            assertEquals(c.error, p.errorBorder, at)
            assertNotEquals(c.contorno, p.border, at)
        }
    }

    @Test
    fun navigationUsesFilledPrimaryIconAndAlwaysTextoLabelOnADecorativePill() {
        for ((l, d, c) in all) {
            val p = navigationPalette(c)
            val at = "$l dark=$d"
            assertEquals(c.superficie, p.container, at)
            assertEquals(c.primarioSuave, p.indicator, at)
            assertEquals(c.primario, p.selectedIcon, at)
            assertEquals(c.texto, p.selectedLabel, at)
            assertEquals(c.texto, p.unselectedLabel, at)
            assertNotEquals(c.intencion, p.selectedLabel, at)
            assertTrue(ratio(p.selectedIcon, p.indicator) >= 4.5, "icon on pill $at")
            assertTrue(ratio(p.unselectedIcon, p.container) >= 4.5, "unselected icon $at")
            assertTrue(ratio(p.selectedLabel, p.container) >= 4.5, "label $at")
        }
    }

    @Test
    fun chipTextAndDotAreLegibleInBothStates() {
        for ((l, d, c) in all) {
            val at = "$l dark=$d"
            for (active in listOf(true, false)) {
                val p = chipPalette(c, active)
                assertTrue(ratio(p.content, p.container) >= 4.5, "text active=$active $at")
                assertTrue(ratio(p.dot, p.container) >= 3.0, "dot active=$active $at")
            }
            assertNotEquals(chipPalette(c, true).container, chipPalette(c, false).container, at)
        }
    }

    @Test
    fun destructiveTextIsLegibleOnTheSurfacesItAppearsOn() {
        for ((l, d, c) in all) {
            val p = actionPalette(c)
            val at = "$l dark=$d"
            // Menu and dialog sit on superficieElevada; a destructive row can also be on superficie or fondo.
            for (bg in listOf(c.superficieElevada, c.superficie, c.fondo)) assertTrue(ratio(p.destructiveContent, bg) >= 4.5, at)
            for (bg in listOf(c.fondo, c.superficie)) assertTrue(ratio(p.outlinedBorder, bg) >= 3.0, "outlined border $at")
        }
    }

    @Test
    fun surfaceRolesMapOntoTheThreeSurfaceTypes() {
        assertEquals(SurfaceKind.Intention, SurfaceRole.Intention.kind())
        for (role in listOf(SurfaceRole.Neutral, SurfaceRole.State, SurfaceRole.Setup)) assertEquals(SurfaceKind.Base, role.kind())
    }

    @Test
    fun shapesFollowTheHierarchy() {
        assertTrue(FugaShapes.extraSmall != FugaShapes.small)
        assertTrue(FugaShapes.small != FugaShapes.medium)
        assertTrue(FugaShapes.medium != FugaShapes.large)
        assertEquals(FugaShapes.large, FugaShapes.extraLarge)
    }
}
