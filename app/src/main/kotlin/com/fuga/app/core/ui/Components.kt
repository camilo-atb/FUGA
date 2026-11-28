package com.fuga.app.core.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.fuga.app.core.theme.LocalSurfaces
import com.fuga.app.core.theme.SurfaceRole
import com.fuga.app.core.theme.fugaColors

/** Test tag of the one filled (primary) action of a state. Only [PrimaryAction] carries it. */
const val PRIMARY_ACTION_TAG = "primary_action"

/** Test tag of the icon badge of an [EmptyState]. The icon itself is decorative (the title says the same). */
const val EMPTY_STATE_ICON_TAG = "empty_state_icon"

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

/** The filled action: at most one per state. 48 dp minimum touch target (14.x), full width so large text wraps instead of clipping. */
@Composable
fun PrimaryAction(text: String, onClick: () -> Unit, modifier: Modifier = Modifier) {
    Button(onClick = onClick, modifier = modifier.fillMaxWidth().heightIn(min = 48.dp).testTag(PRIMARY_ACTION_TAG)) {
        Text(text, textAlign = TextAlign.Center)
    }
}

/** Outlined action: the label is the on-surface color (readable on every surface role), the outline carries the accent. */
@Composable
fun SecondaryAction(text: String, onClick: () -> Unit, modifier: Modifier = Modifier) {
    OutlinedButton(
        onClick = onClick,
        modifier = modifier.fillMaxWidth().heightIn(min = 48.dp),
        colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.onSurface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary),
    ) {
        Text(text, textAlign = TextAlign.Center)
    }
}

@Composable
fun QuietAction(text: String, onClick: () -> Unit, modifier: Modifier = Modifier) {
    TextButton(onClick = onClick, modifier = modifier.fillMaxWidth().heightIn(min = 48.dp)) {
        Text(text, textAlign = TextAlign.Center)
    }
}

/** Which button style a card action uses. Exactly one [Primary] per Home state; the rest are quieter. */
enum class ActionEmphasis { Primary, Secondary, Quiet }

/** A card on a tonal surface role (visual pass 1). Replaces the flat default card so surfaces can be told apart. */
@Composable
fun FugaCard(
    modifier: Modifier = Modifier,
    role: SurfaceRole = SurfaceRole.Neutral,
    content: @Composable ColumnScope.() -> Unit,
) {
    val style = LocalSurfaces.current.getValue(role)
    Card(
        modifier = modifier,
        colors = CardDefaults.cardColors(
            containerColor = style.container,
            contentColor = MaterialTheme.colorScheme.onSurface,
        ),
        border = style.border?.let { BorderStroke(1.dp, it) },
        content = content,
    )
}

/**
 * A card with an optional icon, a heading, a body and an optional action. State is always conveyed by text and an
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
        Row(Modifier.padding(16.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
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
                        ActionEmphasis.Quiet -> QuietAction(actionText, onAction)
                    }
                }
            }
        }
    }
}

/**
 * Quiet area for a list with nothing in it yet: an icon badge, a plain heading, one useful sentence and, only when the
 * person can act, one filled action. The icon is decorative (the heading carries the meaning).
 */
@Composable
fun EmptyState(
    icon: ImageVector,
    title: String,
    body: String,
    modifier: Modifier = Modifier,
    actionText: String? = null,
    onAction: (() -> Unit)? = null,
) {
    FugaCard(modifier = modifier.fillMaxWidth(), role = SurfaceRole.Neutral) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(64.dp)
                    .background(MaterialTheme.fugaColors.primarioSuave, CircleShape)
                    .testTag(EMPTY_STATE_ICON_TAG),
                contentAlignment = Alignment.Center,
            ) {
                Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(32.dp))
            }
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
