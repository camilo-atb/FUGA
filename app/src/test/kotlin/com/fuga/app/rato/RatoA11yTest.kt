package com.fuga.app.rato

import android.content.Context
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import app.fuga.domain.rato.Rato
import app.fuga.domain.rato.RatoDisplay
import app.fuga.domain.rato.RatoEndedBy
import app.fuga.domain.rato.RatoStartedBy
import com.fuga.app.A11yAsserts
import com.fuga.app.R
import com.fuga.app.core.theme.FugaTheme
import com.fuga.app.core.theme.Landscape
import com.fuga.app.core.ui.PRIMARY_ACTION_TAG
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

/**
 * Accessibility of the Rato screens as JVM semantics checks (task 20.14; requirements 18.21, 14.1 to 14.6, 17.18; D32-N16, N17).
 * Focus order is the visual order, targets are 48 dp (the action 56 dp), the time and the screen are never a live region, the
 * start and end messages are one polite live region each, and the route closes by itself when the Rato is gone. Real TalkBack,
 * the 200 % font on the phone and the reduced-motion setting of the system are NOT VERIFIED ON DEVICE.
 */
@RunWith(AndroidJUnit4::class)
@Config(qualifiers = "w360dp-h2400dp")
class RatoA11yTest {
    @get:Rule
    val rule = createComposeRule()

    private val context: Context = ApplicationProvider.getApplicationContext()
    private fun s(id: Int, vararg args: Any) = context.getString(id, *args)

    private fun ui(space: String? = "Desk") = RatoActiveUi("Read", space, "6:24 PM", RatoDisplay.Minutes(42))

    private fun showRoute(ui: RatoActiveUi = ui(), dark: Boolean = false, landscape: Landscape = Landscape.BOSQUE) {
        rule.setContent { FugaTheme(darkTheme = dark, landscape = landscape) { RatoContent(ui, onEnd = {}) } }
        rule.waitForIdle()
    }

    // ---- focus order and targets

    @Test
    fun theRouteReadsInVisualOrderIntentionSinceStateTimeThenTheEndAction() {
        showRoute()
        val units = A11yAsserts.units(rule)
        A11yAsserts.assertVisualOrder("route", units)
        assertEquals(
            listOf(
                "Read", s(R.string.rato_since_space, "Desk", "6:24 PM"), s(R.string.rato_in_progress),
                context.resources.getQuantityString(R.plurals.rato_active_cd, 42, 42), s(R.string.rato_end),
            ),
            units.map { A11yAsserts.words(it) },
        )
    }

    @Test
    fun aManualRatoReadsWithoutAHoleWhereTheSpaceWas() {
        showRoute(ui(space = null))
        val words = A11yAsserts.units(rule).map { A11yAsserts.words(it) }
        assertEquals(s(R.string.rato_since_manual, "6:24 PM"), words[1])
        assertTrue(words.none { it.contains("null") || it.contains("  ") || it.startsWith("En ") || it.startsWith("At ") })
        assertEquals(5, words.size)
    }

    @Test
    fun theRouteTargetsAre48dpAndTheEndActionIs56dpInEveryAppearance() {
        val theme = mutableStateOf(false to Landscape.BOSQUE)
        rule.setContent { FugaTheme(darkTheme = theme.value.first, landscape = theme.value.second) { RatoContent(ui(), onEnd = {}) } }
        for (dark in listOf(false, true)) for (landscape in Landscape.entries) {
            theme.value = dark to landscape
            rule.waitForIdle()
            val units = A11yAsserts.units(rule)
            A11yAsserts.assertTargets("route $landscape dark=$dark", units, rule.density)
            val primary = rule.onNodeWithTag(PRIMARY_ACTION_TAG).fetchSemanticsNode()
            assertTrue(A11yAsserts.minHeightDp(primary, rule.density) >= 55.5f)
            A11yAsserts.assertVisualOrder("route $landscape dark=$dark", units)
        }
    }

    @Test
    fun at200PercentFontTheRouteStillReadsInOrderAndItsActionKeepsItsSize() {
        RuntimeEnvironment.setFontScale(2.0f)
        showRoute(RatoActiveUi("Read a few pages of a book at the green table", "Reading desk by the window", "11:05 PM", RatoDisplay.HoursMinutes(11, 59)))
        val units = A11yAsserts.units(rule)
        A11yAsserts.assertVisualOrder("route 200%", units)
        A11yAsserts.assertTargets("route 200%", units, rule.density)
        // A long Intention is never cut: it is shown whole, with no line limit.
        assertEquals("Read a few pages of a book at the green table", A11yAsserts.words(units.first()))
    }

    @Test
    fun at130PercentFontTheRouteReadsInOrderWithItsTargets() {
        RuntimeEnvironment.setFontScale(1.3f)
        showRoute()
        val units = A11yAsserts.units(rule)
        A11yAsserts.assertVisualOrder("route 130%", units)
        A11yAsserts.assertTargets("route 130%", units, rule.density)
        assertEquals(5, units.size)
    }

    // ---- live regions

    @Test
    fun noPartOfTheRouteIsALiveRegionSoTheTimeIsNeverAnnouncedEveryMinute() {
        showRoute()
        rule.onAllNodes(A11yAsserts.liveRegion).assertCountEquals(0)
    }

    @Test
    fun eachRatoMessageIsExactlyOnePoliteLiveRegionAndHasNoAction() {
        val ended = Rato(
            id = 1, startedAtMs = 0, endedAtMs = 42 * 60_000L, durationSeconds = 42 * 60L, startedBy = RatoStartedBy.NFC,
            endedBy = RatoEndedBy.MANUAL, unclosed = false, intentionId = 1, spaceId = null, arrivalId = null,
            intentionTextSnapshot = "Read", spaceNameSnapshot = "Desk", demo = false,
        )
        val notices = listOf(RatoNotice.Started, RatoNotice.StartFailed, RatoNotice.Ended(ended), RatoNotice.Ended(ended.copy(unclosed = true, endedBy = RatoEndedBy.AUTO_CAP)))
        val current = mutableStateOf<RatoNotice>(notices.first())
        rule.setContent { FugaTheme(darkTheme = false) { RatoNoticeCard(current.value) } }
        for (notice in notices) {
            current.value = notice
            rule.waitForIdle()
            rule.onAllNodes(A11yAsserts.liveRegion).assertCountEquals(1)
            rule.onAllNodes(hasClickAction()).assertCountEquals(0)
        }
    }

    @Test
    @Config(qualifiers = "es-w360dp-h2400dp")
    fun theSpanishMessagesAreNeutralSentencesWithTheSameStructure() {
        val resources = context.resources
        assertEquals("Rato empezado", resources.ratoNoticeText(RatoNotice.Started))
        assertEquals("No se pudo empezar el rato. No se cambió nada.", resources.ratoNoticeText(RatoNotice.StartFailed))
        assertEquals("En curso, 42 minutos", resources.ratoActiveDescription(RatoDisplay.Minutes(42)))
        assertEquals("En curso, menos de un minuto", resources.ratoActiveDescription(RatoDisplay.LessThanOneMinute))
    }

    // ---- no animation, no time ticking by itself

    @Test
    fun theRouteHasNoAnimationAndItsTimeDoesNotChangeOnItsOwn() {
        rule.mainClock.autoAdvance = false
        showRoute()
        val before = A11yAsserts.units(rule).map { A11yAsserts.words(it) }
        rule.mainClock.advanceTimeBy(120_000)
        rule.waitForIdle()
        assertEquals(before, A11yAsserts.units(rule).map { A11yAsserts.words(it) })
    }

    // ---- the route closes when the Rato no longer exists

    @Test
    fun theRouteClosesOnlyAfterTheStateWasReadAndThereIsNoRato() {
        val rato = Rato(
            id = 1, startedAtMs = 0, endedAtMs = null, durationSeconds = null, startedBy = RatoStartedBy.MANUAL, endedBy = null,
            unclosed = false, intentionId = 1, spaceId = null, arrivalId = null, intentionTextSnapshot = "Read",
            spaceNameSnapshot = null, demo = false,
        )
        assertFalse(shouldCloseRatoRoute(rato, loaded = true))
        assertFalse(shouldCloseRatoRoute(null, loaded = false))
        assertTrue(shouldCloseRatoRoute(null, loaded = true))

        var closed = 0
        val loaded = mutableStateOf(false)
        val current = mutableStateOf<Rato?>(null)
        rule.setContent { RatoRouteGuard(current.value, loaded.value) { closed++ } }
        rule.waitForIdle()
        assertEquals(0, closed) // restored route, state not read yet: Room decides first
        current.value = rato
        loaded.value = true
        rule.waitForIdle()
        assertEquals(0, closed)
        current.value = null // ended by the button, by the same tag or by the 12-hour cap
        rule.waitForIdle()
        assertEquals(1, closed)
    }
}
