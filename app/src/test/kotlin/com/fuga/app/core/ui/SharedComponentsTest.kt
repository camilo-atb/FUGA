package com.fuga.app.core.ui

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.size
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertHeightIsAtLeast
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertWidthIsAtLeast
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.fuga.app.core.theme.FugaTheme
import com.fuga.app.core.theme.SurfaceRole
import com.fuga.app.core.theme.fugaColors
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

/**
 * Semantics of the shared components of task 19.3 on Robolectric: the action hierarchy and its sizes, the destructive action
 * only inside an overflow menu or a dialog, the state chip (text and live region, never color alone), the three surfaces,
 * the field error message and the navigation item colors. Colors are checked through the role palettes
 * (`ComponentPalettesTest`), because pixels are not reliable off-device.
 */
@RunWith(AndroidJUnit4::class)
@Config(qualifiers = "w360dp-h2400dp")
class SharedComponentsTest {
    @get:Rule
    val rule = createComposeRule()

    private fun show(content: @androidx.compose.runtime.Composable () -> Unit) {
        rule.setContent { FugaTheme(darkTheme = false) { Column { content() } } }
        rule.waitForIdle()
    }

    // ---- action hierarchy ----

    @Test
    fun primaryIsTaggedClickableAndAtLeast56dp() {
        var clicked = 0
        show { PrimaryAction("Go", { clicked++ }) }
        rule.onNodeWithTag(PRIMARY_ACTION_TAG).assert(hasClickAction()).assertHeightIsAtLeast(56.dp).performClick()
        assertEquals(1, clicked)
    }

    @Test
    fun secondaryAndOutlinedAreAtLeast56dpAndCarryNoPrimaryTag() {
        show {
            SecondaryAction("Tonal", {})
            OutlinedAction("Outlined", {})
        }
        rule.onAllNodesWithTag(PRIMARY_ACTION_TAG).assertCountEquals(0)
        rule.onNode(hasText("Tonal") and hasClickAction()).assertHeightIsAtLeast(56.dp)
        rule.onNode(hasText("Outlined") and hasClickAction()).assertHeightIsAtLeast(56.dp)
    }

    @Test
    fun tertiaryIsAtLeast48dpAndNotPrimary() {
        show { TertiaryAction("Quiet", {}) }
        rule.onAllNodesWithTag(PRIMARY_ACTION_TAG).assertCountEquals(0)
        rule.onNode(hasText("Quiet") and hasClickAction()).assertHeightIsAtLeast(48.dp)
    }

    @Test
    fun noticeCardMapsEveryEmphasisToItsComponent() {
        show {
            NoticeCard("A", "", actionText = "primary", onAction = {}, emphasis = ActionEmphasis.Primary)
            NoticeCard("B", "", actionText = "secondary", onAction = {}, emphasis = ActionEmphasis.Secondary)
            NoticeCard("C", "", actionText = "tertiary", onAction = {}, emphasis = ActionEmphasis.Tertiary)
            NoticeCard("D", "", actionText = "outlined", onAction = {}, emphasis = ActionEmphasis.Outlined)
        }
        rule.onAllNodesWithTag(PRIMARY_ACTION_TAG).assertCountEquals(1)
        rule.onNodeWithTag(PRIMARY_ACTION_TAG).assert(hasText("primary"))
        for (label in listOf("secondary", "outlined")) rule.onNode(hasText(label) and hasClickAction()).assertHeightIsAtLeast(56.dp)
        rule.onNode(hasText("tertiary") and hasClickAction()).assertHeightIsAtLeast(48.dp)
    }

    // ---- destructive only in overflow or dialog ----

    @Test
    fun destructiveEntryIsNotVisibleUntilTheOverflowMenuIsOpened() {
        var deleted = 0
        show {
            OverflowMenu(
                contentDescription = "More actions for Walk",
                items = listOf(OverflowItem("Delete", { deleted++ }, description = "Delete Walk", destructive = true)),
            )
        }
        rule.onNodeWithText("Delete").assertDoesNotExist()
        rule.onNodeWithContentDescription("Delete Walk").assertDoesNotExist()
        rule.onNodeWithContentDescription("More actions for Walk").performClick()
        rule.onNodeWithContentDescription("Delete Walk").assertIsDisplayed().assertHeightIsAtLeast(48.dp).performClick()
        assertEquals(1, deleted)
        // The menu closes after a choice.
        rule.onNodeWithText("Delete").assertDoesNotExist()
    }

    @Test
    fun overflowButtonHasADescriptionAndAtLeast48dpInBothDimensions() {
        show { OverflowMenu("More actions", listOf(OverflowItem("Delete", {}, destructive = true))) }
        rule.onNodeWithContentDescription("More actions")
            .assert(hasClickAction())
            .assertHeightIsAtLeast(48.dp)
            .assertWidthIsAtLeast(48.dp)
    }

    @Test
    fun destructiveDialogButtonIsAtLeast48dpInsideADialog() {
        show {
            AlertDialog(
                onDismissRequest = {},
                title = { Text("Title") },
                confirmButton = { DestructiveDialogButton("Confirm delete", {}) },
            )
        }
        rule.onNode(hasText("Confirm delete") and hasClickAction()).assertHeightIsAtLeast(48.dp)
    }

    // ---- state chip ----

    @Test
    fun chipExposesItsStateAsTextInBothStates() {
        val active = mutableStateOf(true)
        show { StateChip(if (active.value) "Detection on" else "Detection stopped", active = active.value) }
        rule.onNodeWithText("Detection on").assertIsDisplayed()
        active.value = false
        rule.waitForIdle()
        rule.onNodeWithText("Detection stopped").assertIsDisplayed()
        rule.onNodeWithText("Detection on").assertDoesNotExist()
    }

    @Test
    fun aChipWithAnIconHasNoDotAndAChipWithoutOneKeepsIt() {
        show {
            StateChip("With icon", active = true, icon = FugaIcons.LightDiscFull)
            StateChip("With icon stopped", active = false, icon = FugaIcons.LightDiscDim)
            StateChip("No icon", active = true)
        }
        rule.onAllNodesWithTag(STATE_DOT_TAG, useUnmergedTree = true).assertCountEquals(1)
        rule.onNodeWithText("With icon").assertIsDisplayed()
        rule.onNodeWithText("With icon stopped").assertIsDisplayed()
    }

    @Test
    fun aChipThatChangesIsAPoliteLiveRegionAndAPlainOneIsNot() {
        show {
            StateChip("Changing", active = true, announceChanges = true)
            StateChip("Plain", active = false)
        }
        rule.onNodeWithText("Changing").assert(SemanticsMatcher.expectValue(SemanticsProperties.LiveRegion, LiveRegionMode.Polite))
        rule.onNodeWithText("Plain").assert(SemanticsMatcher.keyNotDefined(SemanticsProperties.LiveRegion))
    }

    @Test
    fun aChipIsNotClickableUnlessGivenAnActionAndThenIsAtLeast48dp() {
        var taps = 0
        show {
            StateChip("Static", active = true)
            StateChip("Button", active = true, onClick = { taps++ })
        }
        rule.onNodeWithText("Static").assert(SemanticsMatcher.keyNotDefined(androidx.compose.ui.semantics.SemanticsActions.OnClick))
        rule.onNodeWithText("Button").assert(hasClickAction()).assertHeightIsAtLeast(48.dp).performClick()
        assertEquals(1, taps)
    }

    // ---- surfaces ----

    @Test
    fun rowIsAtLeast64dpAndSurfacesPadContentBy20dp() {
        show {
            ListRow(Modifier.testTag("row")) { Text("Row") }
            BaseSurface(Modifier.testTag("base")) { Box(Modifier.size(10.dp).testTag("base_content")) }
            IntentionSurface(Modifier.testTag("intention")) { Box(Modifier.size(10.dp).testTag("intention_content")) }
        }
        rule.onNodeWithTag("row").assertHeightIsAtLeast(64.dp)
        for (kind in listOf("base", "intention")) {
            val outer = rule.onNodeWithTag(kind).getUnclippedBoundsInRoot()
            val inner = rule.onNodeWithTag(kind + "_content").getUnclippedBoundsInRoot()
            assertEquals(20f, (inner.left - outer.left).value, 0.5f)
            assertEquals(20f, (inner.top - outer.top).value, 0.5f)
        }
    }

    @Test
    fun fugaCardMapsRolesToTheTwoSurfaceTypes() {
        // Same padding for every role: Intention surface and base surface both pad 20 dp.
        show {
            for (role in SurfaceRole.entries) {
                FugaCard(Modifier.testTag("card_$role"), role) { Box(Modifier.size(10.dp).testTag("in_$role")) }
            }
        }
        for (role in SurfaceRole.entries) {
            val outer = rule.onNodeWithTag("card_$role").getUnclippedBoundsInRoot()
            val inner = rule.onNodeWithTag("in_$role").getUnclippedBoundsInRoot()
            assertEquals("$role", 20f, (inner.left - outer.left).value, 0.5f)
        }
    }

    // ---- fields and theme ----

    @Test
    fun fieldErrorMessageIsTextWithAPoliteLiveRegion() {
        show { FieldErrorMessage("Write something first.") }
        rule.onNodeWithText("Write something first.")
            .assertIsDisplayed()
            .assert(SemanticsMatcher.expectValue(SemanticsProperties.LiveRegion, LiveRegionMode.Polite))
    }

    @Test
    fun themeExposesTheShapeHierarchy() {
        var small = 0f
        var extraSmall = 0f
        var medium = 0f
        var large = 0f
        show {
            val s = MaterialTheme.shapes
            small = (s.small as androidx.compose.foundation.shape.CornerBasedShape).topStart.toPx(androidx.compose.ui.geometry.Size(1000f, 1000f), androidx.compose.ui.platform.LocalDensity.current)
            extraSmall = (s.extraSmall as androidx.compose.foundation.shape.CornerBasedShape).topStart.toPx(androidx.compose.ui.geometry.Size(1000f, 1000f), androidx.compose.ui.platform.LocalDensity.current)
            medium = (s.medium as androidx.compose.foundation.shape.CornerBasedShape).topStart.toPx(androidx.compose.ui.geometry.Size(1000f, 1000f), androidx.compose.ui.platform.LocalDensity.current)
            large = (s.large as androidx.compose.foundation.shape.CornerBasedShape).topStart.toPx(androidx.compose.ui.geometry.Size(1000f, 1000f), androidx.compose.ui.platform.LocalDensity.current)
        }
        // 12, 16, 20 and 28 dp (Robolectric default density 1.0 for these qualifiers is not assumed: compare ratios).
        assertTrue(extraSmall < small && small < medium && medium < large)
        assertEquals(12f / 28f, extraSmall / large, 0.001f)
        assertEquals(16f / 28f, small / large, 0.001f)
        assertEquals(20f / 28f, medium / large, 0.001f)
    }

    @Test
    fun navigationItemColorsUsePrimarioForTheSelectedIconAndTextoForBothLabels() {
        var selectedIcon = androidx.compose.ui.graphics.Color.Unspecified
        var selectedText = androidx.compose.ui.graphics.Color.Unspecified
        var unselectedText = androidx.compose.ui.graphics.Color.Unspecified
        var indicator = androidx.compose.ui.graphics.Color.Unspecified
        var primario = androidx.compose.ui.graphics.Color.Unspecified
        var texto = androidx.compose.ui.graphics.Color.Unspecified
        var primarioSuave = androidx.compose.ui.graphics.Color.Unspecified
        show {
            val c = com.fuga.app.core.fugaNavigationItemColors()
            selectedIcon = c.selectedIconColor
            selectedText = c.selectedTextColor
            unselectedText = c.unselectedTextColor
            indicator = c.selectedIndicatorColor
            primario = MaterialTheme.fugaColors.primario
            texto = MaterialTheme.fugaColors.texto
            primarioSuave = MaterialTheme.fugaColors.primarioSuave
        }
        assertEquals(primario, selectedIcon)
        assertEquals(texto, selectedText)
        assertEquals(texto, unselectedText)
        assertEquals(primarioSuave, indicator)
    }
}
