package com.fuga.app

import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsNode
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.junit4.ComposeContentTestRule
import androidx.compose.ui.unit.Density
import org.junit.Assert.assertTrue
import kotlin.math.abs

/**
 * JVM checks of focus order and touch targets (task 20.14; requirements 18.21, 14.1, 14.2). What TalkBack really announces and
 * how it moves is NOT VERIFIED ON DEVICE: these only prove that the semantics tree is in visual order and that the targets are big enough.
 */
object A11yAsserts {
    /** A focus unit of the merged tree: something a screen reader can land on. */
    val focusUnit = SemanticsMatcher("is a focus unit") { n ->
        n.config.contains(SemanticsProperties.Text) || n.config.contains(SemanticsProperties.ContentDescription) ||
            n.config.contains(SemanticsActions.OnClick)
    }

    /** The words of a unit: its description when it has one, otherwise its text. */
    fun words(n: SemanticsNode): String =
        n.config.getOrNull(SemanticsProperties.ContentDescription)?.joinToString(" ")
            ?: n.config.getOrNull(SemanticsProperties.Text)?.joinToString(" ") { it.text } ?: ""

    /** The focus units of [matcherScope] in tree order. */
    fun units(rule: ComposeContentTestRule, extra: SemanticsMatcher? = null): List<SemanticsNode> =
        rule.onAllNodes(if (extra != null) focusUnit and extra else focusUnit).fetchSemanticsNodes()

    /** Tree order must be visual order: never a unit above the previous one, and on the same line never to its left (LTR). */
    fun assertVisualOrder(label: String, nodes: List<SemanticsNode>) {
        assertTrue("$label: no focus units", nodes.isNotEmpty())
        nodes.zipWithNext().forEachIndexed { i, (a, b) ->
            val dy = b.positionInRoot.y - a.positionInRoot.y
            val ok = dy > 1f || (abs(dy) <= 1f && b.positionInRoot.x >= a.positionInRoot.x - 1f)
            assertTrue("$label: unit ${i + 1} \"${words(b)}\" comes after \"${words(a)}\" in the tree but not on screen", ok)
        }
    }

    /** Every clickable unit is at least [min] dp in both dimensions (its touch area counts). */
    fun assertTargets(label: String, nodes: List<SemanticsNode>, density: Density, min: Float = 48f) {
        for (n in nodes.filter { it.config.contains(SemanticsActions.OnClick) }) {
            val touch = n.touchBoundsInRoot
            val w = maxOf(n.size.width.toFloat(), touch.width) / density.density
            val h = maxOf(n.size.height.toFloat(), touch.height) / density.density
            assertTrue("$label: \"${words(n)}\" is ${w}x$h dp (< $min)", w >= min - 0.5f && h >= min - 0.5f)
        }
    }

    fun minHeightDp(n: SemanticsNode, density: Density): Float = n.size.height / density.density

    val noLiveRegion = SemanticsMatcher.keyNotDefined(SemanticsProperties.LiveRegion)
    val liveRegion = SemanticsMatcher.keyIsDefined(SemanticsProperties.LiveRegion)
}
