package com.fuga.app.core.theme

import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import kotlin.math.pow

/**
 * The colour pairs the Rato screens really draw (task 20.14; requirements 18.21, 14.3, 17.18), in every shipped landscape and
 * mode (Bosque and Mar, light and dark = 4 cases). Each pair is one of the closed pairs of [ContrastTest] (design.md matrix);
 * this test says where the Rato uses it, so a screen that starts using another pair has to add it here. WCAG 2.x: 4.5:1 for
 * text, 3:1 for graphics.
 */
class RatoContrastTest {
    private fun channel(v: Int): Double {
        val s = v / 255.0
        return if (s <= 0.03928) s / 12.92 else ((s + 0.055) / 1.055).pow(2.4)
    }

    private fun luminance(argb: Long) =
        0.2126 * channel(((argb shr 16) and 0xFF).toInt()) + 0.7152 * channel(((argb shr 8) and 0xFF).toInt()) +
            0.0722 * channel((argb and 0xFF).toInt())

    private fun ratio(a: Long, b: Long): Double {
        val la = luminance(a)
        val lb = luminance(b)
        return (maxOf(la, lb) + 0.05) / (minOf(la, lb) + 0.05)
    }

    private class Use(val where: String, val fg: (RoleTokens) -> Long, val bg: (RoleTokens) -> Long, val needs: Double)

    private val text = 4.5
    private val graphic = 3.0

    private val uses = listOf(
        // Active-Rato route (RatoScreen): on `fondo`.
        Use("route: Intention (texto on fondo)", { it.texto }, { it.fondo }, text),
        Use("route: time (texto on fondo)", { it.texto }, { it.fondo }, text),
        Use("route: since line and 'In progress' (textoSuave on fondo)", { it.textoSuave }, { it.fondo }, text),
        Use("route: End the stay (sobrePrimario on primario)", { it.sobrePrimario }, { it.primario }, text),
        // Home with a Rato (HomeScreen): summary line, outlined stop, quiet start-detection.
        Use("home: summary line (textoSuave on fondo)", { it.textoSuave }, { it.fondo }, text),
        Use("home: outlined Stop detection text (primario on fondo)", { it.primario }, { it.fondo }, text),
        Use("home: outlined Stop detection border (primario on fondo)", { it.primario }, { it.fondo }, graphic),
        Use("home: tonal Start a stay (sobrePrimarioSuave on primarioSuave)", { it.sobrePrimarioSuave }, { it.primarioSuave }, text),
        Use("home: sheet rows, Intention (texto on superficieElevada)", { it.texto }, { it.superficieElevada }, text),
        Use("home: sheet title (texto on superficieElevada)", { it.texto }, { it.superficieElevada }, text),
        // Arrival card with the offer and the Rato message card (superficieElevada).
        Use("card: confirmation text (texto on superficieElevada)", { it.texto }, { it.superficieElevada }, text),
        Use("card: note (textoSuave on superficieElevada)", { it.textoSuave }, { it.superficieElevada }, text),
        Use("card: tonal actions (sobrePrimarioSuave on primarioSuave)", { it.sobrePrimarioSuave }, { it.primarioSuave }, text),
        Use("notice: Rato message (texto on superficieElevada)", { it.texto }, { it.superficieElevada }, text),
        // History rows of a Rato: on `fondo`.
        Use("history: Space name, kind (texto on fondo)", { it.texto }, { it.fondo }, text),
        Use("history: time line and hour (textoSuave on fondo)", { it.textoSuave }, { it.fondo }, text),
        Use("history: Intention of a manual Rato (intencion on fondo)", { it.intencion }, { it.fondo }, text),
        Use("history: Rato glyph (primario on fondo)", { it.primario }, { it.fondo }, graphic),
        Use("history: Demo label (sobrePrimarioSuave on primarioSuave)", { it.sobrePrimarioSuave }, { it.primarioSuave }, text),
    )

    private val cases = Landscape.entries.flatMap { l -> listOf(true, false).map { dark -> "${l.name} ${if (dark) "dark" else "light"}" to PaletteTokens.of(l, dark) } }

    @Test
    fun everyColourPairOfTheRatoScreensPassesInEveryShippedCase() {
        val failures = mutableListOf<String>()
        for ((name, tokens) in cases) for (u in uses) {
            val r = ratio(u.fg(tokens), u.bg(tokens))
            if (r < u.needs) failures += "$name: ${u.where} = %.2f (< ${u.needs})".format(r)
        }
        assertTrue(failures.isEmpty(), failures.joinToString("; "))
    }

    @Test
    fun theCasesAreBosqueAndMarInLightAndDark() {
        assertTrue(cases.map { it.first }.containsAll(listOf("BOSQUE dark", "BOSQUE light", "MAR dark", "MAR light")))
    }
}
