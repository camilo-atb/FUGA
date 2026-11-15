package com.fuga.app.core.theme

/**
 * Brand_Palette tokens (D25, requirement 17.8). Plain ARGB longs so the JVM contrast test can read
 * them without Compose. [FugaTheme] maps them to Material 3 color schemes.
 *
 * Base palette values are never changed. The approved derived variants (#047857, #60A5FA, #C084FC)
 * are used only where the contrast test says the base value fails.
 */
object PaletteTokens {

    // Base palette (D25, approved by the owner).
    const val BLUE = 0xFF1773CF
    const val PURPLE = 0xFF9333EA
    const val GREEN = 0xFF10B981
    const val DARK_BACKGROUND = 0xFF0F172A
    const val LIGHT_BACKGROUND = 0xFFF8FAFC
    const val SLATE = 0xFF1E293B
    const val DEEP_ACCENT = 0xFF312E81
    const val WHITE = 0xFFFFFFFF

    // Approved derived variants (D25).
    const val GREEN_ON_LIGHT = 0xFF047857
    const val BLUE_ON_DARK = 0xFF60A5FA
    const val PURPLE_ON_DARK = 0xFFC084FC

    /** Color roles of one Theme_Mode. Roles are the ones the theme actually assigns. */
    data class ModeTokens(
        val background: Long,
        val onBackground: Long,
        val surface: Long,
        val onSurface: Long,
        val surfaceContainer: Long,
        val onSurfaceVariant: Long,
        val primary: Long,
        val onPrimary: Long,
        val secondary: Long,
        val onSecondary: Long,
        val secondaryContainer: Long,
        val onSecondaryContainer: Long,
        val tertiary: Long,
        val onTertiary: Long,
        val outline: Long,
        /** Status or accent fill (success). Never normal text on light (17.8 a). */
        val success: Long,
        val onSuccess: Long,
        /** Success as text or icon: the derived variant on light, the base green on dark. */
        val successText: Long,
    )

    val light = ModeTokens(
        background = LIGHT_BACKGROUND,
        onBackground = SLATE,
        surface = LIGHT_BACKGROUND,
        onSurface = SLATE,
        surfaceContainer = LIGHT_BACKGROUND,
        onSurfaceVariant = SLATE,
        primary = BLUE,
        onPrimary = WHITE,
        secondary = PURPLE,
        onSecondary = WHITE,
        secondaryContainer = DEEP_ACCENT,
        onSecondaryContainer = WHITE,
        tertiary = DEEP_ACCENT,
        onTertiary = WHITE,
        outline = SLATE,
        success = GREEN,
        onSuccess = SLATE,
        successText = GREEN_ON_LIGHT,
    )

    val dark = ModeTokens(
        background = DARK_BACKGROUND,
        onBackground = LIGHT_BACKGROUND,
        surface = DARK_BACKGROUND,
        onSurface = LIGHT_BACKGROUND,
        // Slate is used on dark only as surface elevation, never as text (17.8).
        surfaceContainer = SLATE,
        onSurfaceVariant = LIGHT_BACKGROUND,
        primary = BLUE_ON_DARK,
        onPrimary = DARK_BACKGROUND,
        secondary = PURPLE_ON_DARK,
        onSecondary = DARK_BACKGROUND,
        // Selected-item indicator must stand out from the slate bar by 3:1, so the blue variant is used.
        secondaryContainer = BLUE_ON_DARK,
        onSecondaryContainer = DARK_BACKGROUND,
        tertiary = DEEP_ACCENT,
        onTertiary = WHITE,
        outline = LIGHT_BACKGROUND,
        success = GREEN,
        onSuccess = DARK_BACKGROUND,
        successText = GREEN,
    )

    enum class Level(val minRatio: Double) {
        /** Normal text: 4.5:1. */
        NORMAL_TEXT(4.5),

        /** Large text and graphical components: 3:1. */
        LARGE_OR_GRAPHIC(3.0),
    }

    data class Pair(val name: String, val foreground: Long, val background: Long, val level: Level)

    /** The closed list of foreground/background pairs that the MVP theme and screens use, per mode. */
    fun pairs(mode: ModeTokens): List<Pair> = listOf(
        Pair("onBackground on background", mode.onBackground, mode.background, Level.NORMAL_TEXT),
        Pair("onSurface on surface", mode.onSurface, mode.surface, Level.NORMAL_TEXT),
        Pair("onSurface on surfaceContainer", mode.onSurface, mode.surfaceContainer, Level.NORMAL_TEXT),
        Pair("onSurfaceVariant on surfaceContainer", mode.onSurfaceVariant, mode.surfaceContainer, Level.NORMAL_TEXT),
        Pair("primary as text/icon on background", mode.primary, mode.background, Level.NORMAL_TEXT),
        Pair("primary as text/icon on surfaceContainer", mode.primary, mode.surfaceContainer, Level.NORMAL_TEXT),
        Pair("onPrimary on primary (button label)", mode.onPrimary, mode.primary, Level.NORMAL_TEXT),
        Pair("secondary as text/icon on background", mode.secondary, mode.background, Level.NORMAL_TEXT),
        Pair("onSecondary on secondary", mode.onSecondary, mode.secondary, Level.NORMAL_TEXT),
        Pair("onSecondaryContainer on secondaryContainer (selected nav icon)", mode.onSecondaryContainer, mode.secondaryContainer, Level.NORMAL_TEXT),
        Pair("secondaryContainer vs surfaceContainer (selected nav indicator)", mode.secondaryContainer, mode.surfaceContainer, Level.LARGE_OR_GRAPHIC),
        // V-6: the selected bottom-bar or rail label is drawn in `secondary` on the bar (surfaceContainer), not on the indicator pill.
        Pair("secondary as selected nav label on surfaceContainer (bar)", mode.secondary, mode.surfaceContainer, Level.NORMAL_TEXT),
        Pair("onTertiary on tertiary (deep accent fill)", mode.onTertiary, mode.tertiary, Level.NORMAL_TEXT),
        Pair("outline vs background (radio border, dividers)", mode.outline, mode.background, Level.LARGE_OR_GRAPHIC),
        Pair("onSuccess on success (status fill)", mode.onSuccess, mode.success, Level.NORMAL_TEXT),
        Pair("successText on background (status text/icon)", mode.successText, mode.background, Level.NORMAL_TEXT),
    )
}

