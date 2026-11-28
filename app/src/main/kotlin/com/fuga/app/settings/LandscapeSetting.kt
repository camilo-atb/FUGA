package com.fuga.app.settings

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.fuga.app.R
import com.fuga.app.core.theme.Landscape
import com.fuga.app.core.theme.PaletteTokens
import com.fuga.app.core.theme.fugaColors

/** Name of a Landscape. They are proper names of the product and read the same in English and Spanish (D28). */
fun landscapeNameRes(landscape: Landscape): Int = when (landscape) {
    Landscape.BOSQUE -> R.string.landscape_bosque
    Landscape.MAR -> R.string.landscape_mar
}

/** The three colors of a swatch: the Landscape's own `fondo`, `primario` and `contornoCampo` in the current mode. */
internal class SwatchColors(val fill: Color, val dot: Color, val edge: Color)

internal fun landscapeSwatch(landscape: Landscape, dark: Boolean): SwatchColors {
    val tokens = PaletteTokens.of(landscape, dark)
    return SwatchColors(Color(tokens.fondo), Color(tokens.primario), Color(tokens.contornoCampo))
}

/**
 * Landscape selector (task 19.13, D28, steering 8.8): a row of round 48 dp swatches, each with its name below. A swatch
 * is drawn from the Landscape's own tokens in the current mode (`fondo` with a `primario` dot). The selected one shows a
 * check icon and is announced as selected (radio semantics in a selectable group), so color is never the only signal.
 * It is separate from the Theme_Mode control. Only the shipped Landscapes are listed.
 */
@Composable
fun LandscapeSelector(
    selected: Landscape,
    dark: Boolean,
    onSelect: (Landscape) -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier.selectableGroup(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Landscape.entries.forEach { landscape ->
            LandscapeSwatch(
                landscape = landscape,
                tokensDark = dark,
                isSelected = landscape == selected,
                onClick = { onSelect(landscape) },
            )
        }
    }
}

@Composable
private fun LandscapeSwatch(landscape: Landscape, tokensDark: Boolean, isSelected: Boolean, onClick: () -> Unit) {
    val swatch = landscapeSwatch(landscape, tokensDark)
    val own = swatch.dot
    val ring = if (isSelected) MaterialTheme.fugaColors.primario else swatch.edge
    Column(
        modifier = Modifier
            .defaultMinSize(minWidth = 72.dp, minHeight = 48.dp)
            .selectable(selected = isSelected, onClick = onClick, role = Role.RadioButton)
            .padding(vertical = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(
            modifier = Modifier
                .size(48.dp)
                .clip(CircleShape)
                .background(swatch.fill)
                .border(BorderStroke(if (isSelected) 3.dp else 1.dp, ring), CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            if (isSelected) {
                // Decorative: the name and the selected state are in the row's merged semantics.
                Icon(Icons.Filled.Check, contentDescription = null, tint = own)
            } else {
                Box(Modifier.size(16.dp).clip(CircleShape).background(own))
            }
        }
        Text(
            text = stringResource(landscapeNameRes(landscape)),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.fugaColors.texto,
            modifier = Modifier.padding(top = 4.dp),
        )
    }
}
