package com.fuga.app.core.theme

import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

/**
 * Surface roles (visual pass 1). A role says what a card is for, not how it looks:
 * [State] the detection state, [Intention] the person's Intention, [Setup] something to set up,
 * [Neutral] context and records. Task 19.2 maps them onto the Bosque roles so screens keep working;
 * task 19.3 replaces them with the three surface types of the steering (section 5).
 */
enum class SurfaceRole { Neutral, State, Intention, Setup }

@Immutable
class SurfaceStyle(val container: Color, val border: Color?)

/**
 * Mapping (19.2): Neutral and Setup are the base surface (`superficie`, no border; Setup loses its primary border,
 * steering section 5 "migration"). Intention is `intencionContenedor`. State is `superficie` (it becomes a chip in 19.3),
 * which keeps the pairs of the contrast matrix valid for its text and icons.
 */
internal fun surfacesFor(colors: FugaColors): Map<SurfaceRole, SurfaceStyle> = mapOf(
    SurfaceRole.Neutral to SurfaceStyle(colors.superficie, null),
    SurfaceRole.State to SurfaceStyle(colors.superficie, null),
    SurfaceRole.Intention to SurfaceStyle(colors.intencionContenedor, null),
    SurfaceRole.Setup to SurfaceStyle(colors.superficie, null),
)

/** Provided by [FugaTheme]; the default is the light set so a screen under a bare MaterialTheme still renders. */
val LocalSurfaces = staticCompositionLocalOf { surfacesFor(FugaColors.from(PaletteTokens.bosqueLight)) }
