package com.fuga.app.spaces

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertHeightIsAtLeast
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.getBoundsInRoot
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.height
import androidx.compose.ui.unit.width
import androidx.test.ext.junit.runners.AndroidJUnit4
import app.fuga.domain.nfc.NfcTokenCodec
import com.fuga.app.A11yAsserts
import com.fuga.app.core.theme.FugaTheme
import com.fuga.app.core.theme.Landscape
import com.fuga.app.core.ui.PRIMARY_ACTION_TAG
import com.fuga.app.intentions.FakeIntentionRepository
import com.fuga.app.platform.nfc.ExistingTag
import com.fuga.app.platform.nfc.NfcAvailability
import com.fuga.app.rato.FakeRatoStore
import com.fuga.app.rato.RatoController
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

/**
 * The Arrival card with the stay offer (task 20.11 content delivered in R2 by the owner's request; requirements 18.1, 18.2, 17.18,
 * 14.1 to 14.4; D32-N2): two actions of the same size and weight, neither primary, neither required; the card keeps the
 * confirmation text, is a polite live region and never shows the Intention; the choice starts or only logs.
 */
@RunWith(AndroidJUnit4::class)
@Config(qualifiers = "w360dp-h640dp")
class SpacesArrivalOfferScreenTest {
    @get:Rule
    val rule = createComposeRule()

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private val intentions = FakeIntentionRepository(listOf("Read the green book"))
    private val spaces = FakeSpaceRepository(intentions)
    private val nfc = FakeNfcSpaceManager(NfcAvailability.Available)
    private val tagIo = FakeTagIo()
    private val codec = NfcTokenCodec()
    private val value = ByteArray(16) { (it + 3).toByte() }
    private val store = FakeRatoStore()
    private val clock = FakeClock(elapsed = 10_000, wall = 1_800_000_000_000L)

    @After
    fun tearDown() = scope.cancel()

    private fun show(fontScale: Float = 1.0f, dark: Boolean = false, landscape: Landscape = Landscape.BOSQUE, withIntention: Boolean = true) {
        if (!withIntention) runBlocking { intentions.archive(1L) }
        runBlocking { spaces.register("Desk", codec.hash(value), if (withIntention) 1 else null) }
        val rato = RatoController(store, intentions, spaces, clock, { false }, scope)
        val controller = newSpacesController(spaces, intentions, nfc, scope, tagIo, clock = clock, arrivalNoticeMs = 3_000, rato = rato)
        rule.setContent {
            val base = LocalDensity.current
            CompositionLocalProvider(LocalDensity provides Density(base.density, fontScale)) {
                FugaTheme(darkTheme = dark, landscape = landscape) { SpacesScreen(controller) }
            }
        }
        rule.waitForIdle()
    }

    private fun deliver() {
        tagIo.existing = ExistingTag.Fuga(value.copyOf())
        rule.runOnUiThread { nfc.deliver() }
        rule.waitForIdle()
    }

    @Test
    fun theCardKeepsItsTextAndOffersTwoActionsOfTheSameSizeAndNeitherIsPrimary() {
        show()
        val primaryBefore = rule.onAllNodesWithTag(PRIMARY_ACTION_TAG).fetchSemanticsNodes().size
        deliver()
        rule.onNodeWithText("Arrival noted: Desk. Only that you were near is recorded.").assertIsDisplayed()
        val start = rule.onNodeWithTag(ARRIVAL_OFFER_START_TAG).assertIsDisplayed().assertHeightIsAtLeast(56.dp)
        val skip = rule.onNodeWithTag(ARRIVAL_OFFER_SKIP_TAG).assertIsDisplayed().assertHeightIsAtLeast(56.dp)
        start.assert(hasText("Start a stay"))
        skip.assert(hasText("Just log the arrival"))
        val a = start.getBoundsInRoot()
        val b = skip.getBoundsInRoot()
        assertEquals(a.height.value, b.height.value, 0.01f)
        assertEquals(a.width.value, b.width.value, 0.01f)
        // The card adds no primary action: the screen has the same ones as before the touch.
        rule.onAllNodesWithTag(PRIMARY_ACTION_TAG).assertCountEquals(primaryBefore)
    }

    @Test
    fun theCardNeverShowsTheIntentionAndItsTextIsAPoliteLiveRegion() {
        show()
        deliver()
        // The Spaces list may show the linked Intention; the CARD never does (R9.17).
        rule.onAllNodes(hasText("Read the green book", substring = true) and hasAnyAncestor(hasTestTag(ARRIVAL_NOTICE_TAG))).assertCountEquals(0)
        val node = rule.onNode(hasText("Arrival noted", substring = true)).fetchSemanticsNode()
        assertEquals(LiveRegionMode.Polite, node.config[SemanticsProperties.LiveRegion])
    }

    @Test
    fun startingStartsTheRatoAndClosesTheCard() {
        show()
        deliver()
        rule.onNodeWithTag(ARRIVAL_OFFER_START_TAG).performClick()
        rule.waitForIdle()
        assertTrue(store.all.single().isActive)
        rule.onAllNodesWithTag(ARRIVAL_NOTICE_TAG).assertCountEquals(0)
    }

    @Test
    fun loggingOnlyClosesTheCardAndStartsNothing() {
        show()
        deliver()
        rule.onNodeWithTag(ARRIVAL_OFFER_SKIP_TAG).performClick()
        rule.waitForIdle()
        assertTrue(store.all.isEmpty())
        rule.onAllNodesWithTag(ARRIVAL_NOTICE_TAG).assertCountEquals(0)
    }

    @Test
    fun withoutAnActiveIntentionTheCardHasNoActions() {
        show(withIntention = false)
        deliver()
        rule.onNodeWithTag(ARRIVAL_NOTICE_TAG).assertIsDisplayed()
        rule.onAllNodesWithTag(ARRIVAL_OFFER_START_TAG).assertCountEquals(0)
        rule.onAllNodesWithTag(ARRIVAL_OFFER_SKIP_TAG).assertCountEquals(0)
    }

    @Test
    fun theCardWithAnOfferDoesNotCloseByItself() {
        show()
        deliver()
        rule.mainClock.advanceTimeBy(30_000)
        rule.waitForIdle()
        rule.onNodeWithTag(ARRIVAL_OFFER_START_TAG).assertIsDisplayed()
    }

    @Test
    fun theTwoActionsStayReachableAt200PercentFont() {
        show(fontScale = 2.0f)
        deliver()
        rule.onNodeWithTag(ARRIVAL_OFFER_START_TAG).assertIsDisplayed()
        rule.onNodeWithTag(ARRIVAL_OFFER_SKIP_TAG).assertIsDisplayed()
    }

    @Test
    fun theOfferWorksInDarkAndMar() {
        show(dark = true, landscape = Landscape.MAR)
        deliver()
        rule.onNodeWithTag(ARRIVAL_OFFER_START_TAG).assertIsDisplayed().assert(hasClickAction())
        rule.onNodeWithTag(ARRIVAL_OFFER_SKIP_TAG).assertIsDisplayed().assert(hasClickAction())
    }

    // ---- accessibility pass (task 20.14)

    private val inCard = hasTestTag(ARRIVAL_NOTICE_TAG) or hasAnyAncestor(hasTestTag(ARRIVAL_NOTICE_TAG))

    @Test
    fun theCardWithAnOfferReadsTextThenStartThenSkipInVisualOrderWithBigTargetsAndOneLiveRegion() {
        show()
        deliver()
        val units = A11yAsserts.units(rule, inCard)
        A11yAsserts.assertVisualOrder("card with offer", units)
        A11yAsserts.assertTargets("card with offer", units, rule.density)
        val words = units.map { A11yAsserts.words(it) }
        val text = words.indexOfFirst { it.contains("Arrival noted: Desk") }
        val start = words.indexOf("Start a stay")
        val skip = words.indexOf("Just log the arrival")
        assertTrue("$words", text in 0 until start && start < skip)
        rule.onAllNodes(A11yAsserts.liveRegion and inCard).assertCountEquals(1)
        units.filter { it.config.contains(androidx.compose.ui.semantics.SemanticsActions.OnClick) }
            .forEach { assertTrue(A11yAsserts.minHeightDp(it, rule.density) >= 55.5f) }
    }

    @Test
    fun theCardWithoutAnOfferIsOneAnnouncedSentenceWithNoAction() {
        show(withIntention = false)
        deliver()
        val units = A11yAsserts.units(rule, inCard)
        assertTrue(units.none { it.config.contains(androidx.compose.ui.semantics.SemanticsActions.OnClick) })
        assertTrue(units.any { A11yAsserts.words(it).contains("Arrival noted: Desk") })
        rule.onAllNodes(A11yAsserts.liveRegion and inCard).assertCountEquals(1)
    }

    @Test
    fun theCardWithAnOfferReadsInOrderAtFontScale2() {
        show(fontScale = 2.0f)
        deliver()
        A11yAsserts.assertVisualOrder("card with offer 200%", A11yAsserts.units(rule, inCard))
    }

    @Test
    @Config(qualifiers = "es-w360dp-h640dp")
    fun inSpanishTheActionsSayEmpezarUnRatoAndSoloRegistrarLaLlegada() {
        show()
        deliver()
        rule.onNodeWithTag(ARRIVAL_OFFER_START_TAG).assert(hasText("Empezar un rato"))
        rule.onNodeWithTag(ARRIVAL_OFFER_SKIP_TAG).assert(hasText("Solo registrar la llegada"))
    }
}
