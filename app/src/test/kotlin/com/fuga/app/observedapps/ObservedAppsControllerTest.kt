package com.fuga.app.observedapps

import com.fuga.app.intentions.FakeIntentionRepository
import com.fuga.app.platform.catalog.CatalogApp
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

/** JVM tests of the Observed apps screen state (tasks 6.2, 6.3, 6.6 app part). */
@OptIn(ExperimentalCoroutinesApi::class)
class ObservedAppsControllerTest {
    private class Setup(
        val intentions: FakeIntentionRepository = FakeIntentionRepository(listOf("Read", "Walk")),
        val apps: FakeObservedAppRepository = FakeObservedAppRepository(intentions),
        val catalog: FakeAppCatalog = FakeAppCatalog(),
    )

    private fun TestScope.controller(s: Setup): ObservedAppsController =
        ObservedAppsController(s.catalog, s.apps, s.intentions, backgroundScope as CoroutineScope).also { it.load() }

    private val ObservedAppsController.ready get() = state.value.load as ObservedAppsLoad.Ready
    private fun ObservedAppsController.row(pkg: String) = ready.apps.first { it.packageName == pkg }

    @Test
    fun listsTheCatalogSortedIgnoringCaseNothingSelected() = runTest(UnconfinedTestDispatcher()) {
        val c = controller(Setup())
        assertEquals(listOf("Alpha app", "beta app", "zeta app"), c.ready.apps.map { it.label })
        assertTrue(c.ready.apps.none { it.selected })
        assertTrue(c.state.value.simulated)
    }

    @Test
    fun selectSavesWithTheDefaultThresholdAndDeselectRemoves() = runTest(UnconfinedTestDispatcher()) {
        val s = Setup()
        val c = controller(s)
        c.setSelected(c.row("fake.alpha"), true)
        assertTrue(c.row("fake.alpha").selected)
        assertEquals(15, c.row("fake.alpha").thresholdMinutes)
        assertEquals(listOf("fake.alpha"), s.apps.items.map { it.packageName })
        c.setSelected(c.row("fake.alpha"), false)
        assertTrue(c.ready.apps.none { it.selected })
        assertTrue(s.apps.items.isEmpty())
    }

    @Test
    fun aFailedSelectionKeepsThePreviousStateAndShowsTheMessage() = runTest(UnconfinedTestDispatcher()) {
        val s = Setup()
        val c = controller(s)
        c.setSelected(c.row("fake.alpha"), true)
        s.apps.failWrites = true
        c.setSelected(c.row("fake.alpha"), false) // not saved: still selected
        c.setSelected(c.row("fake.beta"), true) // not saved: still not selected
        assertTrue(c.row("fake.alpha").selected)
        assertTrue(!c.row("fake.beta").selected)
        assertEquals(ObservedAppsNotice.SELECTION_NOT_SAVED, c.state.value.notice)
    }

    @Test
    fun thresholdOutsideTheRangeIsRefusedWithTheRangeAndKeepsThePreviousValue() = runTest(UnconfinedTestDispatcher()) {
        val c = controller(Setup())
        c.setSelected(c.row("fake.alpha"), true)
        c.onThresholdDraft("fake.alpha", "4")
        c.saveThreshold(c.row("fake.alpha"))
        assertEquals(ThresholdError("fake.alpha", 5, 120), c.state.value.thresholdError)
        assertEquals(15, c.row("fake.alpha").thresholdMinutes)
        assertEquals("4", c.thresholdText(c.row("fake.alpha"))) // what was typed stays
        c.onThresholdDraft("fake.alpha", "20")
        assertNull(c.state.value.thresholdError)
        c.saveThreshold(c.row("fake.alpha"))
        assertEquals(20, c.row("fake.alpha").thresholdMinutes)
        assertEquals(ObservedAppsNotice.THRESHOLD_SAVED, c.state.value.notice)
    }

    @Test
    fun aNonNumberIsRefusedLikeAnOutOfRangeValue() = runTest(UnconfinedTestDispatcher()) {
        val c = controller(Setup())
        c.setSelected(c.row("fake.alpha"), true)
        for (text in listOf("", "abc", "1.5", "99999999999")) {
            c.onThresholdDraft("fake.alpha", text)
            c.saveThreshold(c.row("fake.alpha"))
            assertEquals(ThresholdError("fake.alpha", 5, 120), c.state.value.thresholdError, "for '$text'")
        }
        assertEquals(15, c.row("fake.alpha").thresholdMinutes)
    }

    @Test
    fun preferredIntentionCanBeSetAndRemovedAndOnlyActiveOnesAreOffered() = runTest(UnconfinedTestDispatcher()) {
        val s = Setup()
        val c = controller(s)
        s.intentions.archive(2)
        assertEquals(listOf("Read"), c.ready.activeIntentions.map { it.text })
        c.setSelected(c.row("fake.alpha"), true)
        c.setPreferred(c.row("fake.alpha"), 1)
        assertEquals(1L, c.row("fake.alpha").preferredIntentionId)
        c.setPreferred(c.row("fake.alpha"), 2) // archived: refused
        assertEquals(ObservedAppsNotice.INTENTION_NOT_ACTIVE, c.state.value.notice)
        assertEquals(1L, c.row("fake.alpha").preferredIntentionId)
        c.setPreferred(c.row("fake.alpha"), null)
        assertNull(c.row("fake.alpha").preferredIntentionId)
    }

    @Test
    fun aCatalogOrReadErrorShowsTheErrorStateAndRetryRecovers() = runTest(UnconfinedTestDispatcher()) {
        val s = Setup().apply { catalog.failList = true }
        val c = controller(s)
        assertEquals(ObservedAppsLoad.Failed, c.state.value.load)
        s.catalog.failList = false
        c.load()
        assertTrue(c.state.value.load is ObservedAppsLoad.Ready)
        s.apps.failReads = true
        c.load()
        assertEquals(ObservedAppsLoad.Failed, c.state.value.load)
    }

    @Test
    fun anEmptyCatalogIsAReadyEmptyList() = runTest(UnconfinedTestDispatcher()) {
        val c = controller(Setup(catalog = FakeAppCatalog(emptyList(), simulated = false)))
        assertTrue(c.ready.apps.isEmpty())
        assertTrue(!c.state.value.simulated)
    }

    @Test
    fun catalogAppToStringHidesPackageAndLabel() {
        assertTrue("secret" !in CatalogApp("secret.pkg", "secret").toString())
    }
}
