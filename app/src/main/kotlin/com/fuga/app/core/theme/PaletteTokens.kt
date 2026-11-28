package com.fuga.app.core.theme

/**
 * Landscape (D28): the palette family, a separate option from Theme_Mode. BOSQUE (task 19.2) and MAR (task 19.10) are
 * shipped; PARAMO and ATARDECER join with tasks 19.11 and 19.12 by adding an entry here and a pair of token sets in
 * [PaletteTokens.of]. The enum lives in `:app`; `:domain` does not know it.
 */
enum class Landscape { BOSQUE, MAR }

/**
 * Named ARGB values of the 15 roles of one Landscape in one Theme_Mode (D26, design.md "Color tokens", steering section 3).
 * Plain `Long` values so the JVM contrast test can read them without Compose; [FugaTheme] converts them to [FugaColors].
 * Role names are the Spanish names of the steering. D25 (blue, purple, green on slate) is superseded and has no values here.
 */
data class RoleTokens(
    val fondo: Long,
    val superficie: Long,
    val superficieElevada: Long,
    /** Decorative dividers and the History line. No contrast threshold. */
    val contorno: Long,
    /** 1 dp border of text fields (3:1 on fondo, superficie and superficieElevada). */
    val contornoCampo: Long,
    val texto: Long,
    val textoSuave: Long,
    /** Action and active state. */
    val primario: Long,
    val sobrePrimario: Long,
    val primarioSuave: Long,
    val sobrePrimarioSuave: Long,
    /** Only content that belongs to the Person's Intention. */
    val intencion: Long,
    val intencionContenedor: Long,
    val sobreIntencionContenedor: Long,
    /** Destructive confirmations and real errors only. */
    val error: Long,
) {
    /** Every role by name, in the order of the steering table. Used by the completeness checks. */
    fun asMap(): Map<String, Long> = linkedMapOf(
        "fondo" to fondo,
        "superficie" to superficie,
        "superficieElevada" to superficieElevada,
        "contorno" to contorno,
        "contornoCampo" to contornoCampo,
        "texto" to texto,
        "textoSuave" to textoSuave,
        "primario" to primario,
        "sobrePrimario" to sobrePrimario,
        "primarioSuave" to primarioSuave,
        "sobrePrimarioSuave" to sobrePrimarioSuave,
        "intencion" to intencion,
        "intencionContenedor" to intencionContenedor,
        "sobreIntencionContenedor" to sobreIntencionContenedor,
        "error" to error,
    )
}

object PaletteTokens {

    val bosqueDark = RoleTokens(
        fondo = 0xFF0E1B20,
        superficie = 0xFF15262C,
        superficieElevada = 0xFF1D323A,
        contorno = 0xFF2F4851,
        contornoCampo = 0xFF548393,
        texto = 0xFFE6EEEA,
        textoSuave = 0xFFA3B5B1,
        primario = 0xFF8ED1AA,
        sobrePrimario = 0xFF0B1A14,
        primarioSuave = 0xFF1F4A3B,
        sobrePrimarioSuave = 0xFFCDEFDC,
        intencion = 0xFFBBA9F0,
        intencionContenedor = 0xFF2E2750,
        sobreIntencionContenedor = 0xFFE4DEFA,
        error = 0xFFF2A38F,
    )

    val bosqueLight = RoleTokens(
        fondo = 0xFFF2F6F3,
        superficie = 0xFFE7EEE9,
        superficieElevada = 0xFFFFFFFF,
        contorno = 0xFFBCCBC4,
        contornoCampo = 0xFF6C8C7D,
        texto = 0xFF11242A,
        textoSuave = 0xFF4B615C,
        primario = 0xFF2B6A53,
        sobrePrimario = 0xFFFFFFFF,
        primarioSuave = 0xFFCFE8DA,
        sobrePrimarioSuave = 0xFF12372A,
        intencion = 0xFF5A48A6,
        intencionContenedor = 0xFFE4DFF7,
        sobreIntencionContenedor = 0xFF2B2160,
        error = 0xFFA63D2B,
    )

    /** Mar (task 19.10): the values of design.md "Color tokens, Mar". Violet and error are constant on purpose. */
    val marDark = RoleTokens(
        fondo = 0xFF0C1B25,
        superficie = 0xFF142A36,
        superficieElevada = 0xFF1B3746,
        contorno = 0xFF2D4A5A,
        contornoCampo = 0xFF5A869A,
        texto = 0xFFE4EEF2,
        textoSuave = 0xFFA2B8C2,
        primario = 0xFF84C9E0,
        sobrePrimario = 0xFF08171E,
        primarioSuave = 0xFF1B4658,
        sobrePrimarioSuave = 0xFFCDEBF5,
        intencion = 0xFFBBA9F0,
        intencionContenedor = 0xFF2E2750,
        sobreIntencionContenedor = 0xFFE4DEFA,
        error = 0xFFF2A38F,
    )

    val marLight = RoleTokens(
        fondo = 0xFFF1F6F8,
        superficie = 0xFFE5EEF2,
        superficieElevada = 0xFFFFFFFF,
        contorno = 0xFFB8CCD5,
        contornoCampo = 0xFF5F8799,
        texto = 0xFF0F2630,
        textoSuave = 0xFF475F6A,
        primario = 0xFF2A6477,
        sobrePrimario = 0xFFFFFFFF,
        primarioSuave = 0xFFCBE6EF,
        sobrePrimarioSuave = 0xFF0F3442,
        intencion = 0xFF5A48A6,
        intencionContenedor = 0xFFE4DFF7,
        sobreIntencionContenedor = 0xFF2B2160,
        error = 0xFFA63D2B,
    )

    /** The token set of a [landscape] in a mode. Exhaustive `when`: a new Landscape must add its two sets here. */
    fun of(landscape: Landscape, dark: Boolean): RoleTokens = when (landscape) {
        Landscape.BOSQUE -> if (dark) bosqueDark else bosqueLight
        Landscape.MAR -> if (dark) marDark else marLight
    }

    /** The Landscape used when none is stored (D28). */
    val defaultLandscape: Landscape = Landscape.BOSQUE
}
