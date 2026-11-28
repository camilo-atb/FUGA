package com.fuga.app.settings

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.unit.dp
import com.fuga.app.R
import com.fuga.app.core.theme.FugaTheme
import com.fuga.app.core.ui.TertiaryAction

/**
 * A quiet entry to continue the setup (F1). Shown only while onboarding steps are pending; it reopens the onboarding at
 * the first unresolved step, like the row on Home. It reuses the Home strings: "Continue setup" and "N of M".
 */
@Composable
fun ContinueSetupSetting(pending: Boolean, resolved: Int, total: Int, onContinue: () -> Unit) {
    if (!pending) return
    Column(Modifier.fillMaxWidth().padding(top = 24.dp)) {
        TertiaryAction(stringResource(R.string.home_continue_action), onContinue)
        if (total > 0) {
            val description = pluralStringResource(R.plurals.home_continue_count_cd, total, resolved, total)
            Text(
                text = stringResource(R.string.home_continue_count, resolved, total),
                style = MaterialTheme.typography.bodyMedium,
                color = FugaTheme.colors.textoSuave,
                modifier = Modifier.clearAndSetSemantics { contentDescription = description },
            )
        }
    }
}
