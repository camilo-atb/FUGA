package com.fuga.app.data.settings

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import app.fuga.domain.limits.LimitEdits
import app.fuga.domain.model.LimitsSettings
import app.fuga.domain.model.ThemeMode
import app.fuga.domain.onboarding.OnboardingProgress
import app.fuga.domain.onboarding.OnboardingStep
import app.fuga.domain.onboarding.StepResult
import com.fuga.app.core.theme.Landscape
import com.fuga.app.core.theme.PaletteTokens
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

/** What the Limits settings need from storage (a seam so a failing write can be tested). */
interface LimitsStorage {
    val limits: Flow<LimitsSettings>
    suspend fun setLimits(dailyCap: Int, quietStartMin: Int, quietEndMin: Int)
    suspend fun restoreLimitDefaults()
}

internal val Context.fugaDataStore: DataStore<Preferences> by preferencesDataStore(name = "fuga_settings")

/**
 * Preferences DataStore (task 2.4, partial): onboarding progress and Theme_Mode. Keys follow the design table:
 * `onboarding_step` (here one entry per step, `onboarding_step_<STEP>`), `onboarding_done`, `theme_mode`.
 * Invalid or missing values fall back to defaults without error (17.13 style). Excluded from backup by
 * the extraction rules (domain "file"). Nothing here is a usage event or a name.
 */
class SettingsStore(context: Context) : LimitsStorage {
    private val store = context.applicationContext.fugaDataStore

    private fun stepKey(step: OnboardingStep) = stringPreferencesKey("onboarding_step_${step.name}")
    private val doneKey = booleanPreferencesKey("onboarding_done")
    private val themeKey = stringPreferencesKey("theme_mode")
    private val deferredKey = booleanPreferencesKey("onboarding_deferred")
    private val landscapeKey = stringPreferencesKey("landscape")

    // Design "DataStore keys": `demo_enabled`, Boolean, default false, persists across restarts (11.2).
    private val demoKey = booleanPreferencesKey("demo_enabled")

    /** Demo_Mode (R11). Missing or unreadable means off. The Demo Threshold is a domain constant, never stored here. */
    val demoMode: Flow<Boolean> = store.data.map { it[demoKey] ?: false }

    /** Throws if the write fails: the caller keeps the previous state (11.6). */
    suspend fun setDemoMode(enabled: Boolean) {
        store.edit { it[demoKey] = enabled }
    }

    val onboardingProgress: Flow<OnboardingProgress> = store.data.map { progressOf(it) }

    val onboardingDone: Flow<Boolean> = store.data.map { it[doneKey] ?: false }

    val themeMode: Flow<ThemeMode> = store.data.map { prefs ->
        ThemeMode.entries.firstOrNull { it.name == prefs[themeKey] } ?: ThemeMode.SYSTEM
    }

    /** Landscape (D28), independent of `theme_mode`. Missing or invalid means BOSQUE, with no error (17.15). */
    val landscape: Flow<Landscape> = store.data.map { landscapeOf(it) }

    suspend fun recordStep(step: OnboardingStep, result: StepResult) {
        store.edit { it[stepKey(step)] = result.name }
    }

    suspend fun setOnboardingDone(done: Boolean) {
        store.edit { it[doneKey] = done }
    }

    /** "Configure later" was chosen (F1). Missing means false. Pending steps keep their own stored results. */
    suspend fun setOnboardingDeferred(deferred: Boolean) {
        store.edit { it[deferredKey] = deferred }
    }

    suspend fun setThemeMode(mode: ThemeMode) {
        store.edit { it[themeKey] = mode.name }
    }

    suspend fun setLandscape(landscape: Landscape) {
        store.edit { it[landscapeKey] = landscape.name }
    }

    // Limits of the NORMAL profile (task 8.7). The Demo profile never reads or writes these keys.
    private val limitsCapKey = intPreferencesKey("limits_daily_cap")
    private val limitsStartKey = intPreferencesKey("limits_quiet_start_min")
    private val limitsEndKey = intPreferencesKey("limits_quiet_end_min")

    /** The stored normal limits. A missing, wrongly typed or invalid set gives the D18 defaults as a whole, never a clamped value. */
    override val limits: Flow<LimitsSettings> = store.data.map { limitsOf(it) }

    /** Saves an already validated cap and quiet window in one atomic edit. Throws if the write fails: the caller keeps the old values. */
    override suspend fun setLimits(dailyCap: Int, quietStartMin: Int, quietEndMin: Int) {
        store.edit {
            it[limitsCapKey] = dailyCap
            it[limitsStartKey] = quietStartMin
            it[limitsEndKey] = quietEndMin
        }
    }

    /** "Restore defaults": writes the D18 defaults to the three keys and touches nothing else. */
    override suspend fun restoreLimitDefaults() {
        val d = LimitsSettings()
        setLimits(d.dailyCap, LimitEdits.minuteOf(d.quietStart), LimitEdits.minuteOf(d.quietEnd))
    }

    private fun limitsOf(prefs: Preferences): LimitsSettings {
        // A value of another type (for example a string) reads as missing.
        fun int(key: Preferences.Key<Int>): Int? = try { prefs[key] } catch (_: ClassCastException) { null }
        return LimitEdits.fromStored(int(limitsCapKey), int(limitsStartKey), int(limitsEndKey))
    }

    /** Test/support only: forget all stored settings. */
    suspend fun clearAll() {
        store.edit { it.clear() }
    }

    /** One synchronous read at start-up so the first frame already uses the stored values (small file). */
    suspend fun readInitial(): Initial {
        val prefs = store.data.first()
        return Initial(
            themeMode = ThemeMode.entries.firstOrNull { it.name == prefs[themeKey] } ?: ThemeMode.SYSTEM,
            onboardingDone = prefs[doneKey] ?: false,
            progress = progressOf(prefs),
            demoMode = prefs[demoKey] ?: false,
            onboardingDeferred = prefs[deferredKey] ?: false,
            landscape = landscapeOf(prefs),
            limits = limitsOf(prefs),
        )
    }

    private fun landscapeOf(prefs: Preferences): Landscape =
        Landscape.entries.firstOrNull { it.name == prefs[landscapeKey] } ?: PaletteTokens.defaultLandscape

    private fun progressOf(prefs: Preferences) = OnboardingProgress(
        OnboardingStep.entries.mapNotNull { step ->
            prefs[stepKey(step)]?.let { raw -> StepResult.entries.firstOrNull { it.name == raw } }?.let { step to it }
        }.toMap(),
    )

    data class Initial(
        val themeMode: ThemeMode,
        val onboardingDone: Boolean,
        val progress: OnboardingProgress,
        val demoMode: Boolean = false,
        val onboardingDeferred: Boolean = false,
        val landscape: Landscape = PaletteTokens.defaultLandscape,
        val limits: LimitsSettings = LimitsSettings(),
    )
}
