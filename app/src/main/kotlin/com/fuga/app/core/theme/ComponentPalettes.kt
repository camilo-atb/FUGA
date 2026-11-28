package com.fuga.app.core.theme

import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color

/**
 * Which role colors each shared component uses (task 19.3). These are plain functions of [FugaColors], so a JVM test can
 * check the mapping without rendering, and the composables in `core/ui` read from here instead of repeating roles.
 */

/** Colors of the action hierarchy (steering section 6). */
@Immutable
class ActionPalette(
    val primaryContainer: Color,
    val primaryContent: Color,
    val secondaryContainer: Color,
    val secondaryContent: Color,
    val tertiaryContent: Color,
    val destructiveContent: Color,
    /** The one outlined exception ("Stop detection" while detection is active): border and label. */
    val outlinedBorder: Color,
    val outlinedContent: Color,
)

fun actionPalette(c: FugaColors) = ActionPalette(
    primaryContainer = c.primario,
    primaryContent = c.sobrePrimario,
    secondaryContainer = c.primarioSuave,
    secondaryContent = c.sobrePrimarioSuave,
    tertiaryContent = c.primario,
    destructiveContent = c.error,
    outlinedBorder = c.contornoCampo,
    outlinedContent = c.texto,
)

/** Colors of a text field: fill `superficie`, 1 dp border `contornoCampo`, 2 dp `primario` on focus. */
@Immutable
class FieldPalette(
    val container: Color,
    val border: Color,
    val focusedBorder: Color,
    val errorBorder: Color,
    val text: Color,
    val label: Color,
    val supporting: Color,
    val error: Color,
)

fun fieldPalette(c: FugaColors) = FieldPalette(
    container = c.superficie,
    border = c.contornoCampo,
    focusedBorder = c.primario,
    errorBorder = c.error,
    text = c.texto,
    label = c.textoSuave,
    supporting = c.textoSuave,
    error = c.error,
)

/** Colors of the navigation bar and rail. The indicator pill is decorative (3.4); icon and label carry the state. */
@Immutable
class NavigationPalette(
    val container: Color,
    val indicator: Color,
    val selectedIcon: Color,
    val unselectedIcon: Color,
    val selectedLabel: Color,
    val unselectedLabel: Color,
)

fun navigationPalette(c: FugaColors) = NavigationPalette(
    container = c.superficie,
    indicator = c.primarioSuave,
    selectedIcon = c.primario,
    unselectedIcon = c.textoSuave,
    selectedLabel = c.texto,
    unselectedLabel = c.texto,
)

/** Colors of a state chip: the active state is tonal `primarioSuave`, the inactive one a quiet `superficie`. */
@Immutable
class ChipPalette(
    val container: Color,
    val content: Color,
    val dot: Color,
)

fun chipPalette(c: FugaColors, active: Boolean) =
    if (active) ChipPalette(c.primarioSuave, c.sobrePrimarioSuave, c.primario) else ChipPalette(c.superficie, c.textoSuave, c.textoSuave)
