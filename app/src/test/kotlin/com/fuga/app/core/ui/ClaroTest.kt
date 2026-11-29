package com.fuga.app.core.ui

import androidx.compose.foundation.layout.Box
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.fuga.app.core.theme.FugaColors
import com.fuga.app.core.theme.FugaTheme
import com.fuga.app.core.theme.PaletteTokens
import java.time.LocalTime
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * The Claro (task 19.4): the pure math (disc position, light level, fade duration), the decorative semantics and the
 * recompute schedule. What the canvas looks like is checked by eye on the device, not here.
 */
@RunWith(AndroidJUnit4::class)
class ClaroTest {
    @get:Rule
    val rule = createComposeRule()

    private fun at(h: Int, m: Int = 0) = lightDiscPosition(LocalTime.of(h, m))

    // ---- Disc position ----

    @Test
    fun theDiscIsLeftAndLowAtSixAndRightAndLowAtEighteen() {
        val six = at(6)
        val eighteen = at(18)
        assertEquals(0.15f, six.x, 1e-4f)
        assertEquals(0.55f, six.y, 1e-4f)
        assertEquals(0.85f, eighteen.x, 1e-4f)
        assertEquals(0.55f, eighteen.y, 1e-4f)
    }

    @Test
    fun theDiscIsHighestAtNoonAndCentered() {
        val noon = at(12)
        assertEquals(0.5f, noon.x, 1e-4f)
        assertEquals(0.25f, noon.y, 1e-4f)
    }

    @Test
    fun theDiscRisesFromSixToNoonAndFallsToEighteen() {
        val ys = listOf(6, 9, 12, 15, 18).map { at(it).y }
        assertTrue("rises: $ys", ys[0] > ys[1] && ys[1] > ys[2])
        assertTrue("falls: $ys", ys[2] < ys[3] && ys[3] < ys[4])
        val xs = listOf(6, 9, 12, 15, 18).map { at(it).x }
        assertEquals(xs.sorted(), xs)
        assertEquals(0.325f, at(9).x, 1e-4f)
        assertEquals(0.675f, at(15).x, 1e-4f)
        assertEquals(at(9).y, at(15).y, 1e-4f) // symmetric around noon
    }

    @Test
    fun outsideSixToEighteenTheDiscRestsOnTheHorizonAtTheNearestEdge() {
        assertEquals(at(6), at(5, 59))
        assertEquals(at(0), at(6))
        assertEquals(at(18), at(18, 1))
        assertEquals(at(18), at(23, 59))
        // 05:59 and 18:01 are on the horizon line (y equals the 06:00 and 18:00 value).
        assertEquals(0.55f, at(5, 59).y, 1e-4f)
        assertEquals(0.55f, at(18, 1).y, 1e-4f)
    }

    @Test
    fun theDiscStaysInsideTheCanvasForEveryMinuteOfTheDay() {
        for (minute in 0 until 24 * 60) {
            val p = at(minute / 60, minute % 60)
            assertTrue("$minute", p.x in 0f..1f && p.y in 0f..1f)
        }
    }

    // ---- Light level and fade ----

    @Test
    fun lightAlphaPerStateAndTheme() {
        assertEquals(0.45f, lightAlpha(active = true, dark = true), 0f)
        assertEquals(0.18f, lightAlpha(active = false, dark = true), 0f)
        assertEquals(0.40f, lightAlpha(active = true, dark = false), 0f)
        assertEquals(0.18f, lightAlpha(active = false, dark = false), 0f)
    }

    @Test
    fun discColorIsPrimarioInBothThemes() {
        val dark = FugaColors.from(PaletteTokens.bosqueDark)
        val light = FugaColors.from(PaletteTokens.bosqueLight)
        assertEquals(dark.primario, discColor(dark))
        assertEquals(light.primario, discColor(light))
        assertTrue(isDarkPalette(dark))
        assertTrue(!isDarkPalette(light))
    }

    // WCAG relative luminance (same formula as ContrastTest), on opaque Compose colors.
    private fun lum(c: androidx.compose.ui.graphics.Color): Double {
        fun ch(v: Float): Double = v.toDouble().let { if (it <= 0.03928) it / 12.92 else Math.pow((it + 0.055) / 1.055, 2.4) }
        return 0.2126 * ch(c.red) + 0.7152 * ch(c.green) + 0.0722 * ch(c.blue)
    }

    private fun assertDiscIsLighterThanTheSky(colors: FugaColors, dark: Boolean, minStateGap: Double, minOverSky: Double) {
        // The disc sits between y 0.25 (noon) and 0.55 (horizon) of the Claro.
        for (y in listOf(0.25f, 0.40f, 0.55f)) {
            val sky = lum(skyColorAt(colors, y))
            val stopped = lum(discCenterColor(colors, dark, active = false, yFraction = y))
            val active = lum(discCenterColor(colors, dark, active = true, yFraction = y))
            println("CLARO dark=$dark y=$y sky=$sky stopped=$stopped active=$active")
            assertTrue("stopped lighter than sky (dark=$dark y=$y): $stopped vs $sky", stopped > sky + minOverSky)
            assertTrue("active lighter than stopped (dark=$dark y=$y): $active vs $stopped", active > stopped + minStateGap)
        }
    }

    @Test
    fun theDiscCenterIsLighterThanTheSkyInBosqueDarkForBothStates() =
        assertDiscIsLighterThanTheSky(FugaColors.from(PaletteTokens.bosqueDark), dark = true, minStateGap = 0.05, minOverSky = 0.02)

    // Correction F4 (29 Nov 2026). Decorative, so NO WCAG threshold: a non-normative check that the disc is visible against
    // the sky it sits on. Ratio = (lighter + 0.05) / (darker + 0.05) between the disc center and the sky at the same height.
    private fun discVsSkyRatio(colors: FugaColors, dark: Boolean, active: Boolean, y: Float): Double {
        val sky = lum(skyColorAt(colors, y))
        val disc = lum(discCenterColor(colors, dark, active, y))
        return (maxOf(sky, disc) + 0.05) / (minOf(sky, disc) + 0.05)
    }

    private fun assertLightDiscIsVisible(colors: FugaColors) {
        assertTrue(!isDarkPalette(colors))
        for (y in listOf(0.25f, 0.40f, 0.55f)) {
            val active = discVsSkyRatio(colors, dark = false, active = true, y = y)
            val stopped = discVsSkyRatio(colors, dark = false, active = false, y = y)
            println("CLARO light y=$y active=$active stopped=$stopped")
            assertTrue("active disc visible on the light sky (y=$y): $active", active >= 1.3)
            assertTrue("stopped disc dimmer than the active one (y=$y): $stopped vs $active", stopped < active)
            assertTrue("two clearly different levels (y=$y)", active - stopped >= 0.3)
        }
    }

    @Test
    fun theActiveDiscIsVisibleOnTheLightSkyInBosque() = assertLightDiscIsVisible(FugaColors.from(PaletteTokens.bosqueLight))

    @Test
    fun theActiveDiscIsVisibleOnTheLightSkyInMar() = assertLightDiscIsVisible(FugaColors.from(PaletteTokens.marLight))

    @Test
    fun theDarkDiscIsUnchanged() {
        assertEquals(0.45f, CLARO_LIGHT_ACTIVE_DARK, 0f)
        assertEquals(0.18f, CLARO_LIGHT_STOPPED_DARK, 0f)
    }

    @Test
    fun theFadeLastsFourHundredMsAndZeroWithReducedMotion() {
        assertEquals(400, fadeDurationMs(reduceMotion = false))
        assertEquals(0, fadeDurationMs(reduceMotion = true))
    }

    @Test
    fun reducedMotionIsOnOnlyWhenTheAnimatorScaleIsExactlyZero() {
        assertTrue(isReducedMotion(0f))
        assertTrue(!isReducedMotion(1f))
        assertTrue(!isReducedMotion(0.5f))
    }

    @Test
    fun theRidgesAreFixedAndSmooth() {
        for (seed in 1..3) {
            var previous = ridgeWave(0f, seed)
            for (i in 1..200) {
                val x = i / 200f
                val v = ridgeWave(x, seed)
                assertEquals(v, ridgeWave(x, seed), 0f) // same value on every call
                assertTrue(v in -1f..1f)
                assertTrue("no jumps", kotlin.math.abs(v - previous) < 0.35f)
                previous = v
            }
        }
        // The three ridges have different shapes.
        assertTrue(ridgeWave(0.3f, 1) != ridgeWave(0.3f, 2))
    }

    // ---- Semantics ----

    @Test
    fun theClaroExposesNoSemanticsAtAll() {
        rule.setContent {
            FugaTheme(darkTheme = false) {
                Box(Modifier.testTag("wrap")) { Claro(active = true, reduceMotion = true) }
            }
        }
        rule.waitForIdle()
        val wrap = rule.onNodeWithTag("wrap", useUnmergedTree = true).fetchSemanticsNode()
        val all = ArrayDeque(wrap.children)
        var seen = 0
        while (all.isNotEmpty()) {
            val node = all.removeFirst()
            seen++
            assertTrue("a Claro node has semantics: ${node.config}", node.config.none())
            all.addAll(node.children)
        }
        assertTrue(seen >= 1)
    }

    // ---- Recompute schedule ----

    @Test
    fun theDiscIsReadWhenShownAndThenAtMostOnceEveryFifteenMinutes() {
        var reads = 0
        rule.mainClock.autoAdvance = false
        rule.setContent {
            FugaTheme(darkTheme = false) {
                Claro(active = true, reduceMotion = true, localTime = { reads++; LocalTime.NOON })
            }
        }
        rule.mainClock.advanceTimeBy(100)
        val afterShown = reads
        assertTrue("read when shown", afterShown >= 1)

        rule.mainClock.advanceTimeBy(14 * 60_000L)
        assertEquals("nothing in 14 minutes", afterShown, reads)

        rule.mainClock.advanceTimeBy(60_000L)
        assertEquals("one read at 15 minutes", afterShown + 1, reads)

        rule.mainClock.advanceTimeBy(14 * 60_000L)
        assertEquals("still one", afterShown + 1, reads)

        rule.mainClock.advanceTimeBy(60_000L)
        assertEquals("a second read at 30 minutes", afterShown + 2, reads)
    }

    @Test
    fun theRecomputeIntervalIsFifteenMinutes() {
        assertEquals(15 * 60 * 1000L, CLARO_RECOMPUTE_MS)
    }
}
