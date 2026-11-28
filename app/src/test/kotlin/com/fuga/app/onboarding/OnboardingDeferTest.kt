package com.fuga.app.onboarding

import android.content.Context
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.performClick
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import app.fuga.domain.onboarding.OnboardingStep
import app.fuga.domain.onboarding.StepResult
import com.fuga.app.R
import com.fuga.app.core.theme.FugaTheme
import com.fuga.app.data.settings.SettingsStore
import com.fuga.app.settings.ContinueSetupSetting
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * F1: "Configure later" is remembered, a kill without it is not. Real DataStore, no fakes: a launch is a new controller
 * built from what the store holds (what AppContainer does at start-up).
 */
@RunWith(AndroidJUnit4::class)
class OnboardingDeferTest {
    @get:Rule
    val rule = createComposeRule()

    private val context: Context = ApplicationProvider.getApplicationContext()
    private val settings = SettingsStore(context)
    private val scope = CoroutineScope(Dispatchers.Unconfined)

    @Before
    fun clean() = runBlocking { settings.clearAll() }

    /** A new process: the controller is rebuilt from the stored values. */
    private fun launch(): OnboardingController {
        val initial = runBlocking { settings.readInitial() }
        return OnboardingController(settings, scope, initial.progress, initial.onboardingDone, initial.onboardingDeferred)
    }

    /** Writes are launched asynchronously: wait until the store shows [condition]. */
    private fun awaitStore(condition: (SettingsStore.Initial) -> Boolean) {
        val end = System.currentTimeMillis() + 5_000
        while (System.currentTimeMillis() < end) {
            if (condition(runBlocking { settings.readInitial() })) return
            Thread.sleep(20)
        }
        throw AssertionError("The store never reached the expected state")
    }

    @Test
    fun aFreshStateShowsTheOnboardingAtTheFirstStep() {
        val c = launch()
        assertTrue(c.visible.value)
        assertEquals(OnboardingStep.WELCOME, c.progress.value.firstUnresolved())
    }

    @Test
    fun killedMidWayWithoutDeferringResumesAtTheFirstUnresolvedStep() {
        val c = launch()
        c.record(OnboardingStep.WELCOME, StepResult.DONE)
        c.record(OnboardingStep.USAGE_ACCESS, StepResult.SKIPPED)
        awaitStore { it.progress.results.size == 2 }
        val next = launch()
        assertTrue(next.visible.value)
        assertEquals(OnboardingStep.NOTIFICATIONS, next.progress.value.firstUnresolved())
    }

    @Test
    fun afterConfigureLaterANewLaunchGoesToHomeAndKeepsTheStoredResults() {
        val c = launch()
        c.record(OnboardingStep.WELCOME, StepResult.DONE)
        c.defer()
        assertFalse(c.visible.value)
        awaitStore { it.onboardingDeferred && it.progress.results.size == 1 }
        val next = launch()
        assertFalse(next.visible.value)
        assertEquals(mapOf(OnboardingStep.WELCOME to StepResult.DONE), next.progress.value.results)
        assertEquals(OnboardingStep.USAGE_ACCESS, next.progress.value.firstUnresolved())
        assertFalse(next.done.value)
    }

    @Test
    fun continuingReopensAtTheFirstUnresolvedStepFromHomeOrSettings() {
        val c = launch()
        c.record(OnboardingStep.WELCOME, StepResult.DONE)
        c.defer()
        c.resume() // the same call both entries make
        assertTrue(c.visible.value)
        assertEquals(OnboardingStep.USAGE_ACCESS, c.progress.value.firstUnresolved())
        // The deferral ended: closing the app now resumes the onboarding again.
        awaitStore { !it.onboardingDeferred }
        assertTrue(launch().visible.value)
    }

    @Test
    fun finishingEveryStepLeavesNothingPendingWhateverTheFlagSays() {
        val c = launch()
        c.defer()
        c.resume()
        OnboardingStep.entries.forEach { c.record(it, StepResult.DONE) }
        c.finish()
        assertTrue(c.progress.value.isComplete())
        awaitStore { it.onboardingDone && it.progress.isComplete() }
        val next = launch()
        assertFalse(next.visible.value)
        assertNull(next.progress.value.firstUnresolved())
    }

    @Test
    fun theDeferredFlagSurvivesANewControllerInstance() {
        launch().defer()
        awaitStore { it.onboardingDeferred }
        assertTrue(launch().deferred.value)
        assertFalse(launch().visible.value)
    }

    // ---- the Settings entry

    private fun showEntry(pending: Boolean, onContinue: () -> Unit = {}) = rule.setContent {
        FugaTheme(darkTheme = false) { ContinueSetupSetting(pending = pending, resolved = 2, total = 5, onContinue = onContinue) }
    }

    @Test
    fun settingsShowsTheContinueEntryOnlyWhileStepsArePending() {
        showEntry(pending = true)
        rule.onNodeWithText(context.getString(R.string.home_continue_action)).assertExists()
    }

    @Test
    fun settingsShowsNothingWhenSetupIsComplete() {
        showEntry(pending = false)
        assertEquals(0, rule.onAllNodesWithText(context.getString(R.string.home_continue_action)).fetchSemanticsNodes().size)
    }

    @Test
    fun theSettingsEntryReopensTheOnboarding() {
        val c = launch()
        c.record(OnboardingStep.WELCOME, StepResult.DONE)
        c.defer()
        showEntry(pending = true, onContinue = c::resume)
        rule.onNodeWithText(context.getString(R.string.home_continue_action)).performClick()
        assertTrue(c.visible.value)
        assertEquals(OnboardingStep.USAGE_ACCESS, c.progress.value.firstUnresolved())
    }
}
