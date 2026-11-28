package com.fuga.app.core.theme

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import java.io.File

/** Completeness and hygiene of the Bosque tokens (task 19.2, D26). */
class PaletteTokensTest {

    private val roleNames = listOf(
        "fondo", "superficie", "superficieElevada", "contorno", "contornoCampo", "texto", "textoSuave",
        "primario", "sobrePrimario", "primarioSuave", "sobrePrimarioSuave",
        "intencion", "intencionContenedor", "sobreIntencionContenedor", "error",
    )

    @Test
    fun everyLandscapeAndModeHasAllFifteenRolesOpaque() {
        for (landscape in Landscape.entries) for (dark in listOf(true, false)) {
            val map = PaletteTokens.of(landscape, dark).asMap()
            assertEquals(roleNames, map.keys.toList(), "$landscape dark=$dark")
            map.forEach { (role, argb) ->
                assertEquals(0xFFL, (argb shr 24) and 0xFF, "$landscape dark=$dark $role is not opaque")
            }
        }
    }

    @Test
    fun bosqueValuesAreTheOnesOfTheDesignTables() {
        val d = PaletteTokens.bosqueDark
        assertEquals(0xFF0E1B20, d.fondo); assertEquals(0xFF15262C, d.superficie); assertEquals(0xFF1D323A, d.superficieElevada)
        assertEquals(0xFF2F4851, d.contorno); assertEquals(0xFF548393, d.contornoCampo)
        assertEquals(0xFFE6EEEA, d.texto); assertEquals(0xFFA3B5B1, d.textoSuave)
        assertEquals(0xFF8ED1AA, d.primario); assertEquals(0xFF0B1A14, d.sobrePrimario)
        assertEquals(0xFF1F4A3B, d.primarioSuave); assertEquals(0xFFCDEFDC, d.sobrePrimarioSuave)
        assertEquals(0xFFBBA9F0, d.intencion); assertEquals(0xFF2E2750, d.intencionContenedor)
        assertEquals(0xFFE4DEFA, d.sobreIntencionContenedor); assertEquals(0xFFF2A38F, d.error)
        val l = PaletteTokens.bosqueLight
        assertEquals(0xFFF2F6F3, l.fondo); assertEquals(0xFFE7EEE9, l.superficie); assertEquals(0xFFFFFFFF, l.superficieElevada)
        assertEquals(0xFFBCCBC4, l.contorno); assertEquals(0xFF6C8C7D, l.contornoCampo)
        assertEquals(0xFF11242A, l.texto); assertEquals(0xFF4B615C, l.textoSuave)
        assertEquals(0xFF2B6A53, l.primario); assertEquals(0xFFFFFFFF, l.sobrePrimario)
        assertEquals(0xFFCFE8DA, l.primarioSuave); assertEquals(0xFF12372A, l.sobrePrimarioSuave)
        assertEquals(0xFF5A48A6, l.intencion); assertEquals(0xFFE4DFF7, l.intencionContenedor)
        assertEquals(0xFF2B2160, l.sobreIntencionContenedor); assertEquals(0xFFA63D2B, l.error)
    }

    @Test
    fun marValuesAreTheOnesOfTheDesignTables() {
        val d = PaletteTokens.marDark
        assertEquals(0xFF0C1B25, d.fondo); assertEquals(0xFF142A36, d.superficie); assertEquals(0xFF1B3746, d.superficieElevada)
        assertEquals(0xFF2D4A5A, d.contorno); assertEquals(0xFF5A869A, d.contornoCampo)
        assertEquals(0xFFE4EEF2, d.texto); assertEquals(0xFFA2B8C2, d.textoSuave)
        assertEquals(0xFF84C9E0, d.primario); assertEquals(0xFF08171E, d.sobrePrimario)
        assertEquals(0xFF1B4658, d.primarioSuave); assertEquals(0xFFCDEBF5, d.sobrePrimarioSuave)
        val l = PaletteTokens.marLight
        assertEquals(0xFFF1F6F8, l.fondo); assertEquals(0xFFE5EEF2, l.superficie); assertEquals(0xFFFFFFFF, l.superficieElevada)
        assertEquals(0xFFB8CCD5, l.contorno); assertEquals(0xFF5F8799, l.contornoCampo)
        assertEquals(0xFF0F2630, l.texto); assertEquals(0xFF475F6A, l.textoSuave)
        assertEquals(0xFF2A6477, l.primario); assertEquals(0xFFFFFFFF, l.sobrePrimario)
        assertEquals(0xFFCBE6EF, l.primarioSuave); assertEquals(0xFF0F3442, l.sobrePrimarioSuave)
    }

    @Test
    fun violetAndErrorAreTheSameInEveryLandscapeOnPurpose() {
        for (dark in listOf(true, false)) {
            val b = PaletteTokens.of(Landscape.BOSQUE, dark)
            val m = PaletteTokens.of(Landscape.MAR, dark)
            assertEquals(b.intencion, m.intencion); assertEquals(b.intencionContenedor, m.intencionContenedor)
            assertEquals(b.sobreIntencionContenedor, m.sobreIntencionContenedor); assertEquals(b.error, m.error)
        }
    }

    @Test
    fun defaultLandscapeIsBosqueAndBosqueAndMarAreShipped() {
        assertEquals(Landscape.BOSQUE, PaletteTokens.defaultLandscape)
        assertEquals(listOf(Landscape.BOSQUE, Landscape.MAR), Landscape.entries)
    }

    @Test
    fun noD25ColorRemainsInMainSources() {
        val d25 = listOf("1773CF", "9333EA", "10B981", "0F172A", "F8FAFC", "1E293B", "312E81", "047857", "60A5FA", "C084FC")
        val root = File(checkNotNull(System.getProperty("app.res.dir"))).parentFile!! // src/main
        val hits = root.walkTopDown()
            .filter { it.isFile && (it.extension == "kt" || it.extension == "xml") }
            .flatMap { f -> f.readLines().mapIndexedNotNull { i, line -> if (d25.any { line.contains(it, ignoreCase = true) }) "${f.name}:${i + 1}" else null } }
            .toList()
        assertTrue(hits.isEmpty(), "D25 values still present: $hits")
    }
}
