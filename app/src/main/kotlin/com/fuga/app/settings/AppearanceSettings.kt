package com.fuga.app.settings

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import app.fuga.domain.model.LanguageSetting
import app.fuga.domain.model.ThemeMode
import com.fuga.app.R
import com.fuga.app.core.theme.Landscape
import com.fuga.app.core.theme.PaletteTokens

/**
 * Theme_Mode and Language_Setting selectors (17.2, 17.7). This is only what is needed to see both
 * working in increment B. Theme_Mode lives in memory; the language is stored by the per-app locale API.
 * Persistence in DataStore and the full Settings screen come with increment H.
 */
@Composable
fun AppearanceSettings(
    themeMode: ThemeMode,
    onThemeMode: (ThemeMode) -> Unit,
    languageSetting: LanguageSetting,
    onLanguageSetting: (LanguageSetting) -> Unit,
    landscape: Landscape = PaletteTokens.defaultLandscape,
    dark: Boolean = false,
    onLandscape: ((Landscape) -> Unit)? = null,
) {
    var language by remember(languageSetting) { mutableStateOf(languageSetting) }

    Column(Modifier.fillMaxWidth().padding(top = 24.dp)) {
        SectionHeading(R.string.settings_theme_heading)
        OptionGroup(
            options = listOf(
                ThemeMode.SYSTEM to R.string.theme_system,
                ThemeMode.LIGHT to R.string.theme_light,
                ThemeMode.DARK to R.string.theme_dark,
            ),
            selected = themeMode,
            onSelect = onThemeMode,
        )
        Spacer(Modifier.height(24.dp))
        if (onLandscape != null) {
            // Separate from the Theme_Mode control above (D28): any Landscape works in any mode.
            SectionHeading(R.string.settings_landscape_heading)
            Spacer(Modifier.height(8.dp))
            LandscapeSelector(selected = landscape, dark = dark, onSelect = onLandscape)
            Spacer(Modifier.height(24.dp))
        }
        SectionHeading(R.string.settings_language_heading)
        OptionGroup(
            options = listOf(
                LanguageSetting.SYSTEM to R.string.language_system,
                LanguageSetting.EN to R.string.language_english,
                LanguageSetting.ES to R.string.language_spanish,
            ),
            selected = language,
            onSelect = {
                language = it
                onLanguageSetting(it)
            },
        )
    }
}

@Composable
private fun SectionHeading(titleRes: Int) {
    Text(
        text = stringResource(titleRes),
        style = MaterialTheme.typography.titleLarge,
        modifier = Modifier.semantics { heading() },
    )
}

@Composable
private fun <T> OptionGroup(options: List<Pair<T, Int>>, selected: T, onSelect: (T) -> Unit) {
    Column(Modifier.selectableGroup()) {
        options.forEach { (value, labelRes) ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .selectable(selected = value == selected, onClick = { onSelect(value) }, role = Role.RadioButton),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                // The row handles the click; the radio is a visual indicator inside the same node.
                RadioButton(selected = value == selected, onClick = null)
                Spacer(Modifier.width(12.dp))
                Text(text = stringResource(labelRes), style = MaterialTheme.typography.bodyLarge)
            }
        }
    }
}
