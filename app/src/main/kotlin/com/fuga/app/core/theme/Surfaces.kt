package com.fuga.app.core.theme

import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

/**
 * Surface roles (visual pass 1). A role says what a card is for, not how it looks:
 * [State] the detection state, [Intention] the person's Intention, [Setup] something to set up (accent border),
 * [Neutral] context and records. All colors come from [PaletteTokens].
 */
enum class SurfaceRole { Neutral, State, Intention, Setup }

@Immutable
class SurfaceStyle(val container: Color, val border: Color?)

internal fun surfacesFor(tokens: PaletteTokens.ModeTokens): Map<SurfaceRole, SurfaceStyle> = mapOf(
    SurfaceRole.Neutral to SurfaceStyle(Color(tokens.neutralSurface), Color(tokens.neutralBorder)),
    SurfaceRole.State to SurfaceStyle(Color(tokens.stateSurface), null),
    SurfaceRole.Intention to SurfaceStyle(Color(tokens.intentionSurface), null),
    SurfaceRole.Setup to SurfaceStyle(Color(tokens.neutralSurface), Color(tokens.primary)),
)

/** Provided by [FugaTheme]; the default is the light set so a screen under a bare MaterialTheme still renders. */
val LocalSurfaces = staticCompositionLocalOf { surfacesFor(PaletteTokens.light) }
