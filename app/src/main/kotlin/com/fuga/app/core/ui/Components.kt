package com.fuga.app.core.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TextFieldColors
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.fuga.app.core.theme.FugaTheme
import com.fuga.app.core.theme.SurfaceKind
import com.fuga.app.core.theme.SurfaceRole
import com.fuga.app.core.theme.actionPalette
import com.fuga.app.core.theme.chipPalette
import com.fuga.app.core.theme.fieldPalette
import com.fuga.app.core.theme.fugaColors
import com.fuga.app.core.theme.fugaText
import com.fuga.app.core.theme.kind

/** Test tag of the one filled (primary) action of a state. Only [PrimaryAction] carries it. */
const val PRIMARY_ACTION_TAG = "primary_action"

/** Test tag of the icon badge of an [EmptyState]. The icon itself is decorative (the title says the same). */
const val EMPTY_STATE_ICON_TAG = "empty_state_icon"

/** Size of the ridges glyph of an empty state (steering section 9). */
val EmptyStateGlyphSize = 96.dp

/** Height of the primary, secondary and outlined actions (steering section 6). Tertiary and menu items are 48 dp. */
val ActionHeight = 56.dp

/** Minimum touch target of anything interactive (14.x). */
val TouchTarget = 48.dp

/** Scrollable column so every screen survives 200 % font scale (14.x). Items follow reading order. */
@Composable
fun ScrollableScreen(modifier: Modifier = Modifier, content: @Composable ColumnScope.() -> Unit) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 24.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        content = content,
    )
}

@Composable
fun ScreenHeading(text: String, modifier: Modifier = Modifier) {
    Text(
        text = text,
        style = MaterialTheme.typography.headlineMedium,
        modifier = modifier.semantics { heading() },
    )
}

// ---- Actions (steering section 6): primary, secondary, tertiary, destructive, plus the one outlined exception ----

/** The filled action: `primario` with `sobrePrimario`, 56 dp, pill. At most one per screen or state. */
@Composable
fun PrimaryAction(text: String, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val p = actionPalette(FugaTheme.colors)
    Button(
        onClick = onClick,
        modifier = modifier.fillMaxWidth().heightIn(min = ActionHeight).testTag(PRIMARY_ACTION_TAG),
        colors = ButtonDefaults.buttonColors(containerColor = p.primaryContainer, contentColor = p.primaryContent),
    ) {
        Text(text, textAlign = TextAlign.Center)
    }
}

/** The tonal action: `primarioSuave` with `sobrePrimarioSuave`, 56 dp, pill, no outline. */
@Composable
fun SecondaryAction(text: String, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val p = actionPalette(FugaTheme.colors)
    Button(
        onClick = onClick,
        modifier = modifier.fillMaxWidth().heightIn(min = ActionHeight),
        colors = ButtonDefaults.buttonColors(containerColor = p.secondaryContainer, contentColor = p.secondaryContent),
    ) {
        Text(text, textAlign = TextAlign.Center)
    }
}

/**
 * The outlined exception approved by the owner in pass 1 (D26, D31): "Stop detection" while detection is active. The
 * border is `contornoCampo` (3:1 on the surfaces) and the label is `texto`; it is not filled, so Home has no filled button.
 */
@Composable
fun OutlinedAction(text: String, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val p = actionPalette(FugaTheme.colors)
    OutlinedButton(
        onClick = onClick,
        modifier = modifier.fillMaxWidth().heightIn(min = ActionHeight),
        colors = ButtonDefaults.outlinedButtonColors(contentColor = p.outlinedContent),
        border = BorderStroke(1.dp, p.outlinedBorder),
    ) {
        Text(text, textAlign = TextAlign.Center)
    }
}

/** The low-weight action: text in `primario`, at least 48 dp. */
@Composable
fun TertiaryAction(text: String, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val p = actionPalette(FugaTheme.colors)
    TextButton(
        onClick = onClick,
        modifier = modifier.fillMaxWidth().heightIn(min = TouchTarget),
        colors = ButtonDefaults.textButtonColors(contentColor = p.tertiaryContent),
    ) {
        Text(text, textAlign = TextAlign.Center)
    }
}

/**
 * The destructive button of a confirmation dialog: text in `error`. A destructive action is never a loose button on a
 * card; it lives in an [OverflowMenu] (as an [OverflowItem] with `destructive = true`) or in a dialog like this one.
 */
@Composable
fun DestructiveDialogButton(text: String, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val p = actionPalette(FugaTheme.colors)
    TextButton(
        onClick = onClick,
        modifier = modifier.heightIn(min = TouchTarget),
        colors = ButtonDefaults.textButtonColors(contentColor = p.destructiveContent),
    ) {
        Text(text)
    }
}

/** Which button style a card action uses. Exactly one [Primary] per Home state; the rest are quieter. */
enum class ActionEmphasis { Primary, Secondary, Tertiary, Outlined }

// ---- Overflow menu ----

/** One entry of an [OverflowMenu]. [description] is the spoken name when the label alone is ambiguous (several rows). */
class OverflowItem(
    val label: String,
    val onClick: () -> Unit,
    val description: String? = null,
    val destructive: Boolean = false,
)

/**
 * The kebab menu: a 48 dp button with a content description, and the entries in a menu on `superficieElevada`.
 * A destructive entry is drawn in `error`. Callers also expose the same actions as semantics `customActions` on the row,
 * so a screen reader user is not forced into the menu.
 */
@Composable
fun OverflowMenu(contentDescription: String, items: List<OverflowItem>, modifier: Modifier = Modifier) {
    var expanded by remember { mutableStateOf(false) }
    val colors = MaterialTheme.fugaColors
    Box(modifier) {
        IconButton(
            onClick = { expanded = true },
            // Sized to the touch target itself (the 40 dp default only gets its 48 dp through an invisible padding).
            modifier = Modifier.size(TouchTarget).semantics { this.contentDescription = contentDescription },
        ) {
            Icon(Icons.Filled.MoreVert, contentDescription = null)
        }
        DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }, containerColor = colors.superficieElevada) {
            items.forEach { item ->
                DropdownMenuItem(
                    text = { Text(item.label, color = if (item.destructive) colors.error else colors.texto) },
                    onClick = {
                        expanded = false
                        item.onClick()
                    },
                    modifier = Modifier.heightIn(min = TouchTarget).semantics {
                        item.description?.let { this.contentDescription = it }
                    },
                )
            }
        }
    }
}

// ---- Surfaces (steering section 5) ----

/** The Intention surface: `intencionContenedor`, 28 dp, 20 dp padding. At most one per screen. */
@Composable
fun IntentionSurface(
    modifier: Modifier = Modifier,
    verticalArrangement: Arrangement.Vertical = Arrangement.spacedBy(8.dp),
    content: @Composable ColumnScope.() -> Unit,
) {
    val colors = MaterialTheme.fugaColors
    Surface(
        modifier = modifier,
        shape = MaterialTheme.shapes.large,
        color = colors.intencionContenedor,
        contentColor = colors.sobreIntencionContenedor,
        tonalElevation = 0.dp,
        shadowElevation = 0.dp,
    ) {
        Column(Modifier.padding(20.dp), verticalArrangement = verticalArrangement, content = content)
    }
}

/** The base surface: `superficie`, 20 dp, no border, 20 dp padding. Never more than two in a row; a list uses [ListRow]. */
@Composable
fun BaseSurface(
    modifier: Modifier = Modifier,
    verticalArrangement: Arrangement.Vertical = Arrangement.spacedBy(8.dp),
    content: @Composable ColumnScope.() -> Unit,
) {
    val colors = MaterialTheme.fugaColors
    Surface(
        modifier = modifier,
        shape = MaterialTheme.shapes.medium,
        color = colors.superficie,
        contentColor = colors.texto,
        tonalElevation = 0.dp,
        shadowElevation = 0.dp,
    ) {
        Column(Modifier.padding(20.dp), verticalArrangement = verticalArrangement, content = content)
    }
}

/** A list row: no surface, no border, only space; at least 64 dp high. */
@Composable
fun ListRow(
    modifier: Modifier = Modifier,
    verticalArrangement: Arrangement.Vertical = Arrangement.spacedBy(4.dp),
    content: @Composable ColumnScope.() -> Unit,
) {
    Column(modifier.fillMaxWidth().heightIn(min = 64.dp), verticalArrangement = verticalArrangement, content = content)
}

/** The surface of a pass-1 role, through the mapping of `Surfaces.kt` (Intention surface or base surface). */
@Composable
fun FugaCard(
    modifier: Modifier = Modifier,
    role: SurfaceRole = SurfaceRole.Neutral,
    content: @Composable ColumnScope.() -> Unit,
) {
    when (role.kind()) {
        SurfaceKind.Intention -> IntentionSurface(modifier, content = content)
        SurfaceKind.Base -> BaseSurface(modifier, content = content)
    }
}

// ---- State chip ----

/** Test tag of the decorative dot of a [StateChip]; absent when the chip is given an icon. */
const val STATE_DOT_TAG = "state_dot"

/**
 * A state as a chip: one decorative marker plus text, never color alone. The marker is the [icon] when given, otherwise a dot:
 * a filled disc when [active] and a ring when not, so the two states also differ by shape. [announceChanges] makes it a polite live region, for a state that
 * changes while the screen is shown (the detection state). When [onClick] is set the chip is a button and at least 48 dp high.
 */
@Composable
fun StateChip(
    text: String,
    active: Boolean,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    announceChanges: Boolean = false,
    onClick: (() -> Unit)? = null,
) {
    val p = chipPalette(MaterialTheme.fugaColors, active)
    val semanticsModifier = Modifier.semantics(mergeDescendants = true) {
        if (announceChanges) liveRegion = LiveRegionMode.Polite
    }
    val clickModifier = if (onClick != null) {
        Modifier.heightIn(min = TouchTarget).clickable(role = Role.Button, onClick = onClick)
    } else {
        Modifier
    }
    Surface(
        modifier = modifier.then(semanticsModifier).then(clickModifier),
        shape = MaterialTheme.shapes.extraSmall,
        color = p.container,
        contentColor = p.content,
        tonalElevation = 0.dp,
        shadowElevation = 0.dp,
    ) {
        Row(
            Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            // One decorative marker only: the icon when given (its shape differs by state), otherwise the dot.
            if (icon != null) Icon(icon, contentDescription = null, tint = p.content, modifier = Modifier.size(18.dp)) else StateDot(active, p.dot)
            Text(text, style = MaterialTheme.typography.labelLarge)
        }
    }
}

/**
 * Chip of something that belongs to an Intention (steering 6, "Chips"): an icon in `intencion` and a person-written name in
 * the Fraunces `intencionMedia` style, on `intencionContenedor` (12 dp). It is not the Intention surface, so it does not
 * count against the one-per-screen limit. [description] replaces the spoken text of the merged node when the name alone is
 * ambiguous.
 */
@Composable
fun IntentionChip(text: String, icon: ImageVector, modifier: Modifier = Modifier, description: String? = null) {
    val colors = MaterialTheme.fugaColors
    Surface(
        modifier = modifier.semantics(mergeDescendants = true) {
            if (description != null) contentDescription = description
        },
        shape = MaterialTheme.shapes.extraSmall,
        color = colors.intencionContenedor,
        contentColor = colors.sobreIntencionContenedor,
        tonalElevation = 0.dp,
        shadowElevation = 0.dp,
    ) {
        Row(
            Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(icon, contentDescription = null, tint = colors.intencion, modifier = Modifier.size(20.dp))
            Text(text, style = MaterialTheme.fugaText.intencionMedia)
        }
    }
}

/** Decorative: a filled disc (active) or a ring (not active). The chip text carries the meaning. */
@Composable
private fun StateDot(active: Boolean, color: Color) {
    val dot = Modifier.size(10.dp).testTag(STATE_DOT_TAG)
    Box(if (active) dot.background(color, CircleShape) else dot.border(2.dp, color, CircleShape))
}

// ---- Text fields ----

/** Shape of a text field: 16 dp. */
@Composable
fun fugaFieldShape(): Shape = MaterialTheme.shapes.small

/** Colors of an outlined text field: fill `superficie`, 1 dp `contornoCampo`, 2 dp `primario` on focus, `error` on a refusal. */
@Composable
fun fugaTextFieldColors(): TextFieldColors {
    val p = fieldPalette(MaterialTheme.fugaColors)
    return OutlinedTextFieldDefaults.colors(
        focusedContainerColor = p.container,
        unfocusedContainerColor = p.container,
        errorContainerColor = p.container,
        disabledContainerColor = p.container,
        focusedBorderColor = p.focusedBorder,
        unfocusedBorderColor = p.border,
        errorBorderColor = p.errorBorder,
        focusedTextColor = p.text,
        unfocusedTextColor = p.text,
        errorTextColor = p.text,
        focusedLabelColor = p.focusedBorder,
        unfocusedLabelColor = p.label,
        errorLabelColor = p.error,
        focusedSupportingTextColor = p.supporting,
        unfocusedSupportingTextColor = p.supporting,
        errorSupportingTextColor = p.error,
    )
}

/**
 * The refusal message next to a field: an icon and the text, in `error`. The text is a polite live region, as before.
 * Callers keep setting the field's own `error(...)` semantics.
 */
@Composable
fun FieldErrorMessage(message: String) {
    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
        Icon(
            Icons.Filled.Warning,
            contentDescription = null,
            tint = MaterialTheme.fugaColors.error,
            modifier = Modifier.size(16.dp),
        )
        Text(message, color = MaterialTheme.fugaColors.error, modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite })
    }
}

// ---- Cards built on the surfaces ----

/**
 * A surface with an optional icon, a heading, a body and an optional action. State is always conveyed by text and an
 * icon, never by color alone (14.7). The icon is decorative: the heading says the same thing.
 */
@Composable
fun NoticeCard(
    title: String,
    body: String,
    modifier: Modifier = Modifier,
    actionText: String? = null,
    onAction: (() -> Unit)? = null,
    role: SurfaceRole = SurfaceRole.Neutral,
    icon: ImageVector? = null,
    prominent: Boolean = false,
    emphasis: ActionEmphasis = ActionEmphasis.Secondary,
) {
    FugaCard(modifier = modifier.fillMaxWidth(), role = role) {
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            if (icon != null) {
                val tint = if (role == SurfaceRole.Intention) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.primary
                Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(24.dp))
            }
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    title,
                    style = if (prominent) MaterialTheme.typography.titleLarge else MaterialTheme.typography.titleMedium,
                    modifier = Modifier.semantics { heading() },
                )
                if (body.isNotEmpty()) Text(body, style = MaterialTheme.typography.bodyMedium)
                if (actionText != null && onAction != null) {
                    when (emphasis) {
                        ActionEmphasis.Primary -> PrimaryAction(actionText, onAction)
                        ActionEmphasis.Secondary -> SecondaryAction(actionText, onAction)
                        ActionEmphasis.Tertiary -> TertiaryAction(actionText, onAction)
                        ActionEmphasis.Outlined -> OutlinedAction(actionText, onAction)
                    }
                }
            }
        }
    }
}

/**
 * Quiet area for a list with nothing in it yet: the ridges glyph, a plain heading, one useful sentence and, only when the
 * person can act, one filled action. The icon is decorative (the heading carries the meaning).
 */
@Composable
fun EmptyState(
    title: String,
    body: String,
    modifier: Modifier = Modifier,
    actionText: String? = null,
    onAction: (() -> Unit)? = null,
) {
    BaseSurface(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            // Decorative badge: the ridges glyph, 96 dp, primario at 40 % (steering section 9). The title says the meaning.
            Icon(
                FugaIcons.Ridges,
                contentDescription = null,
                tint = MaterialTheme.fugaColors.primario.copy(alpha = 0.4f),
                modifier = Modifier.size(EmptyStateGlyphSize).testTag(EMPTY_STATE_ICON_TAG),
            )
            Text(
                title,
                style = MaterialTheme.typography.titleMedium,
                textAlign = TextAlign.Center,
                modifier = Modifier.semantics { heading() },
            )
            Text(body, style = MaterialTheme.typography.bodyMedium, textAlign = TextAlign.Center)
            if (actionText != null && onAction != null) PrimaryAction(actionText, onAction)
        }
    }
}
