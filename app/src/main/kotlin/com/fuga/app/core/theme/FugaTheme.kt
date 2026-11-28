package com.fuga.app.core.theme

import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

/** The 15 roles of the current Landscape and mode as Compose colors (D26). Provided by [FugaTheme]. */
@Immutable
class FugaColors(
    val fondo: Color,
    val superficie: Color,
    val superficieElevada: Color,
    val contorno: Color,
    val contornoCampo: Color,
    val texto: Color,
    val textoSuave: Color,
    val primario: Color,
    val sobrePrimario: Color,
    val primarioSuave: Color,
    val sobrePrimarioSuave: Color,
    val intencion: Color,
    val intencionContenedor: Color,
    val sobreIntencionContenedor: Color,
    val error: Color,
) {
    companion object {
        fun from(t: RoleTokens) = FugaColors(
            fondo = Color(t.fondo),
            superficie = Color(t.superficie),
            superficieElevada = Color(t.superficieElevada),
            contorno = Color(t.contorno),
            contornoCampo = Color(t.contornoCampo),
            texto = Color(t.texto),
            textoSuave = Color(t.textoSuave),
            primario = Color(t.primario),
            sobrePrimario = Color(t.sobrePrimario),
            primarioSuave = Color(t.primarioSuave),
            sobrePrimarioSuave = Color(t.sobrePrimarioSuave),
            intencion = Color(t.intencion),
            intencionContenedor = Color(t.intencionContenedor),
            sobreIntencionContenedor = Color(t.sobreIntencionContenedor),
            error = Color(t.error),
        )
    }
}

/** Default is Bosque light so a composable under a bare MaterialTheme still renders. */
val LocalFugaColors = staticCompositionLocalOf { FugaColors.from(PaletteTokens.bosqueLight) }

/** `FugaTheme.colors` reads the roles of the current theme. */
object FugaTheme {
    val colors: FugaColors
        @Composable @ReadOnlyComposable get() = LocalFugaColors.current
}

/** `MaterialTheme.fugaColors`, in the style of `MaterialTheme.fugaText`. */
val MaterialTheme.fugaColors: FugaColors
    @Composable @ReadOnlyComposable get() = LocalFugaColors.current

/**
 * Maps the roles to the Material 3 scheme so standard components inherit them. design.md does not define the
 * Material mapping, so this one is a decision of task 19.2 (documented in docs/current-status.md):
 *
 * - background = fondo; surface = fondo (screens under a Surface keep the page color); onSurface = texto;
 *   onSurfaceVariant = textoSuave.
 * - surfaceContainerLowest/Dim = fondo; surfaceContainerLow/surfaceContainer/surfaceVariant = superficie (the
 *   navigation bar and base surfaces); surfaceContainerHigh/Highest/surfaceBright = superficieElevada (dialogs,
 *   sheets, menus, snackbar-level surfaces).
 * - primary/secondary = primario with sobrePrimario; primaryContainer/secondaryContainer = primarioSuave with
 *   sobrePrimarioSuave (the navigation indicator is secondaryContainer).
 * - tertiary = intencion; tertiaryContainer = intencionContenedor with sobreIntencionContenedor; onTertiary is
 *   fondo (dark) or superficieElevada (white, light), the text color on a filled intencion.
 * - outline = contornoCampo (field borders); outlineVariant = contorno (dividers).
 * - error = error; onError = fondo (dark) or superficieElevada (light); errorContainer = superficie with onErrorContainer = error.
 * - inverseSurface = texto; inverseOnSurface = fondo; inversePrimary = primario; surfaceTint = primario; scrim = black.
 */
internal fun FugaColors.toColorScheme(dark: Boolean): ColorScheme {
    val base = if (dark) darkColorScheme() else lightColorScheme()
    val onFilled = if (dark) fondo else superficieElevada
    return base.copy(
        primary = primario,
        onPrimary = sobrePrimario,
        primaryContainer = primarioSuave,
        onPrimaryContainer = sobrePrimarioSuave,
        inversePrimary = primario,
        secondary = primario,
        onSecondary = sobrePrimario,
        secondaryContainer = primarioSuave,
        onSecondaryContainer = sobrePrimarioSuave,
        tertiary = intencion,
        onTertiary = onFilled,
        tertiaryContainer = intencionContenedor,
        onTertiaryContainer = sobreIntencionContenedor,
        background = fondo,
        onBackground = texto,
        surface = fondo,
        onSurface = texto,
        surfaceVariant = superficie,
        onSurfaceVariant = textoSuave,
        surfaceTint = primario,
        inverseSurface = texto,
        inverseOnSurface = fondo,
        error = error,
        onError = onFilled,
        errorContainer = superficie,
        onErrorContainer = error,
        outline = contornoCampo,
        outlineVariant = contorno,
        scrim = Color.Black,
        surfaceBright = superficieElevada,
        surfaceDim = fondo,
        surfaceContainerLowest = fondo,
        surfaceContainerLow = superficie,
        surfaceContainer = superficie,
        surfaceContainerHigh = superficieElevada,
        surfaceContainerHighest = superficieElevada,
    )
}

@Composable
fun FugaTheme(darkTheme: Boolean, landscape: Landscape = PaletteTokens.defaultLandscape, content: @Composable () -> Unit) {
    val colors = remember(darkTheme, landscape) { FugaColors.from(PaletteTokens.of(landscape, darkTheme)) }
    val surfaces = remember(colors) { surfacesFor(colors) }
    CompositionLocalProvider(
        LocalFugaColors provides colors,
        LocalSurfaces provides surfaces,
        LocalFugaTextStyles provides FugaTextStylesDefault,
    ) {
        MaterialTheme(colorScheme = colors.toColorScheme(darkTheme), typography = fugaMaterialTypography(), content = content)
    }
}
