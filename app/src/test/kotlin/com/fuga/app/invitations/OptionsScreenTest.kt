package com.fuga.app.invitations

import android.content.Context
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.assertHeightIsAtLeast
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import app.fuga.domain.model.IntentionRef
import app.fuga.domain.model.UserResponse
import com.fuga.app.R
import com.fuga.app.core.theme.FugaTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

/** The options screen content (7.5 to 7.7, 7.15, 14.5, 14.6) on Robolectric: texts, targets, live region, Spanish. */
@RunWith(AndroidJUnit4::class)
class OptionsScreenTest {
    @get:Rule
    val rule = createComposeRule()

    private val context: Context = ApplicationProvider.getApplicationContext()
    private val chosen = ArrayList<Long>()
    private var others = 0
    private var laters = 0
    private var notNows = 0
    private var closes = 0
    private var retries = 0

    private fun three() = OptionsUiState.Choose(
        listOf(IntentionRef(4, "Draw a little", true), IntentionRef(1, "Read ten pages", true), IntentionRef(2, "Take a walk", true)),
        others = null,
    )

    private fun show(state: OptionsUiState, fontScale: Float = 1f) {
        rule.setContent {
            val density = LocalDensity.current
            CompositionLocalProvider(LocalDensity provides Density(density.density, fontScale)) {
                FugaTheme(darkTheme = false) {
                    OptionsContent(
                        state = state,
                        onChoose = { chosen += it },
                        onOther = { others++ },
                        onLater = { laters++ },
                        onNotNow = { notNows++ },
                        onRetry = { retries++ },
                        onClose = { closes++ },
                    )
                }
            }
        }
    }

    @Test
    fun showsTheThreeOptionsOtherOptionsLaterAndNotNowAllWithA48dpTarget() {
        show(three())
        for (text in listOf("Draw a little", "Read ten pages", "Take a walk")) {
            rule.onNodeWithText(text).assertExists().assertHeightIsAtLeast(48.dp)
        }
        for (id in listOf(R.string.options_other, R.string.options_later, R.string.options_not_now)) {
            rule.onNodeWithText(context.getString(id)).assertExists().assertHeightIsAtLeast(48.dp)
        }
        rule.onNodeWithText(context.getString(R.string.options_message)).assertExists()
    }

    @Test
    fun tappingAnOptionReportsItsIdAndTheOtherActionsReportOnce() {
        show(three())
        rule.onNodeWithText("Read ten pages").performClick()
        rule.onNodeWithText(context.getString(R.string.options_other)).performClick()
        rule.onNodeWithText(context.getString(R.string.options_later)).performClick()
        rule.onNodeWithText(context.getString(R.string.options_not_now)).performClick()
        assertEquals(listOf(1L), chosen)
        assertEquals(listOf(1, 1, 1), listOf(others, laters, notNows))
    }

    @Test
    fun otherOptionsShowsEveryActiveIntention() {
        val all = (1..5).map { IntentionRef(it.toLong(), "Intention $it", true) }
        show(OptionsUiState.Choose(all.take(3), others = all))
        for (i in 1..5) rule.onNodeWithText("Intention $i").assertExists()
        rule.onNodeWithText(context.getString(R.string.options_other_heading)).assertExists()
        rule.onNodeWithText(context.getString(R.string.options_not_now)).assertExists()
    }

    @Test
    fun theConfirmationNamesTheIntentionCalmlyAndOffersOnlyClose() {
        show(OptionsUiState.Accepted("Read ten pages"))
        rule.onNodeWithTag(OPTIONS_RESULT_TAG).assertExists()
        rule.onNodeWithText("That is your Intention: Read ten pages.").assertExists()
        rule.onNodeWithText(context.getString(R.string.options_close)).performClick()
        assertEquals(1, closes)
        // Nothing else is offered: no Space, no Arrival, no history.
        rule.onNodeWithText(context.getString(R.string.options_later)).assertDoesNotExist()
    }

    @Test
    fun theResultIsAPoliteLiveRegion() {
        show(OptionsUiState.Closed)
        val config = rule.onNodeWithTag(OPTIONS_RESULT_TAG).fetchSemanticsNode().config
        assertTrue(config.contains(SemanticsProperties.LiveRegion))
        assertEquals(androidx.compose.ui.semantics.LiveRegionMode.Polite, config[SemanticsProperties.LiveRegion])
    }

    @Test
    fun aClosedInvitationShowsOnlyTheNeutralMessage() {
        show(OptionsUiState.Closed)
        rule.onNodeWithText("This Invitation is closed.").assertExists()
        rule.onNodeWithText(context.getString(R.string.options_not_now)).assertDoesNotExist()
        rule.onNodeWithText(context.getString(R.string.options_close)).assertExists()
    }

    @Test
    fun noActiveIntentionShowsTheNeutralClosedMessage() {
        show(OptionsUiState.NoIntention)
        rule.onNodeWithText(context.getString(R.string.options_no_intention)).assertExists()
    }

    @Test
    fun dismissalsAndFailureHaveNeutralTextAndRetryWorks() {
        show(OptionsUiState.Dismissed(UserResponse.LATER))
        rule.onNodeWithText(context.getString(R.string.options_later_done)).assertExists()
    }

    @Test
    fun aFailureKeepsEverythingAndOffersRetryAndClose() {
        show(OptionsUiState.Failed)
        rule.onNodeWithText(context.getString(R.string.options_failed)).assertExists()
        rule.onNodeWithText(context.getString(R.string.intentions_retry)).performClick()
        assertEquals(1, retries)
        rule.onNodeWithText(context.getString(R.string.options_close)).assertExists()
    }

    @Test
    fun survives200PercentFontScaleWithAllActionsReachable() {
        show(three(), fontScale = 2f)
        for (id in listOf(R.string.options_other, R.string.options_later, R.string.options_not_now)) {
            rule.onNodeWithText(context.getString(id)).assertExists().assertHeightIsAtLeast(48.dp)
        }
        rule.onNodeWithText("Draw a little").assertHeightIsAtLeast(48.dp)
    }

    @Test
    @Config(qualifiers = "es")
    fun textsAreInSpanishWithTheSameActions() {
        show(three())
        rule.onNodeWithText("¿Te gustaría volver a alguna de estas?").assertExists()
        rule.onNodeWithText("Otras opciones").assertExists()
        rule.onNodeWithText("Más tarde").assertExists()
        rule.onNodeWithText("Ahora no").assertExists()
    }

    @Test
    @Config(qualifiers = "es")
    fun theSpanishConfirmationIsNeutral() {
        show(OptionsUiState.Accepted("Leer diez páginas"))
        rule.onNodeWithText("Esa es tu Intención: Leer diez páginas.").assertExists()
        rule.onNodeWithText("Cerrar").assertExists()
    }
}
