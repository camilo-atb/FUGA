package com.fuga.app.core.theme

import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.Color

private fun c(argb: Long) = Color(argb)

// Error colors are not part of the approved palette (D25), so Material defaults stay for them.
// The first increment that shows an error state must add them to PaletteTokens and the contrast test.
private fun PaletteTokens.ModeTokens.toColorScheme(dark: Boolean): ColorScheme {
    val base = if (dark) darkColorScheme() else lightColorScheme()
    return base.copy(
        primary = c(primary),
        onPrimary = c(onPrimary),
        primaryContainer = c(PaletteTokens.DEEP_ACCENT),
        onPrimaryContainer = c(PaletteTokens.WHITE),
        inversePrimary = c(primary),
        secondary = c(secondary),
        onSecondary = c(onSecondary),
        secondaryContainer = c(secondaryContainer),
        onSecondaryContainer = c(onSecondaryContainer),
        tertiary = c(tertiary),
        onTertiary = c(onTertiary),
        tertiaryContainer = c(tertiary),
        onTertiaryContainer = c(onTertiary),
        background = c(background),
        onBackground = c(onBackground),
        surface = c(surface),
        onSurface = c(onSurface),
        surfaceVariant = c(background),
        onSurfaceVariant = c(onSurfaceVariant),
        surfaceTint = c(primary),
        inverseSurface = c(onBackground),
        inverseOnSurface = c(background),
        outline = c(outline),
        outlineVariant = c(outline),
        scrim = Color.Black,
        surfaceBright = c(surface),
        surfaceDim = c(surface),
        surfaceContainerLowest = c(surface),
        surfaceContainerLow = c(surface),
        surfaceContainer = c(surfaceContainer),
        surfaceContainerHigh = c(surfaceContainer),
        surfaceContainerHighest = c(surfaceContainer),
    )
}

@Composable
fun FugaTheme(darkTheme: Boolean, content: @Composable () -> Unit) {
    val tokens = if (darkTheme) PaletteTokens.dark else PaletteTokens.light
    val surfaces = remember(darkTheme) { surfacesFor(tokens) }
    CompositionLocalProvider(LocalSurfaces provides surfaces, LocalFugaTextStyles provides FugaTextStylesDefault) {
        MaterialTheme(colorScheme = tokens.toColorScheme(darkTheme), typography = fugaMaterialTypography(), content = content)
    }
}
