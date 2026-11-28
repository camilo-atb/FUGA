package com.fuga.app.data.settings

import android.content.Context
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import app.fuga.domain.model.ThemeMode
import com.fuga.app.core.theme.FugaColors
import com.fuga.app.core.theme.FugaTheme
import com.fuga.app.core.theme.Landscape
import com.fuga.app.core.theme.LandscapeHolder
import com.fuga.app.core.theme.PaletteTokens
import com.fuga.app.core.theme.fugaColors
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/** Task 19.9 (D28): the `landscape` key, its fallback, its independence and the live holder. Real DataStore, no fakes. */
@RunWith(AndroidJUnit4::class)
class LandscapeSettingsTest {
    @get:Rule
    val rule = createComposeRule()

    private val context: Context = ApplicationProvider.getApplicationContext()
    private val settings = SettingsStore(context)

    @Before
    fun clean() = runBlocking { settings.clearAll() }

    @Test
    fun missingValueIsBosque() = runBlocking {
        assertEquals(Landscape.BOSQUE, settings.landscape.first())
        assertEquals(Landscape.BOSQUE, settings.readInitial().landscape)
    }

    @Test
    fun everyShippedLandscapeRoundTrips() = runBlocking {
        for (landscape in Landscape.entries) {
            settings.setLandscape(landscape)
            assertEquals(landscape, settings.landscape.first())
            assertEquals(landscape, settings.readInitial().landscape)
        }
    }

    @Test
    fun anInvalidStoredValueGivesBosque() = runBlocking {
        for (bad in listOf("NOPE", "bosque", "", "PARAMO_X")) {
            context.fugaDataStore.edit { it[stringPreferencesKey("landscape")] = bad }
            assertEquals(bad, Landscape.BOSQUE, settings.landscape.first())
            assertEquals(bad, Landscape.BOSQUE, settings.readInitial().landscape)
        }
    }

    @Test
    fun landscapeAndThemeModeAreIndependent() = runBlocking {
        settings.setThemeMode(ThemeMode.DARK)
        assertEquals(Landscape.BOSQUE, settings.readInitial().landscape)
        val last = Landscape.entries.last()
        settings.setLandscape(last)
        assertEquals(ThemeMode.DARK, settings.readInitial().themeMode)
        settings.setThemeMode(ThemeMode.LIGHT)
        assertEquals(last, settings.readInitial().landscape)
        assertEquals(ThemeMode.LIGHT, settings.themeMode.first())
    }

    @Test
    fun changingTheLandscapeChangesNothingElseInTheStore() = runBlocking {
        settings.setDemoMode(true)
        settings.setThemeMode(ThemeMode.DARK)
        settings.setOnboardingDone(true)
        val before = settings.readInitial()
        settings.setLandscape(Landscape.entries.last())
        val after = settings.readInitial()
        assertEquals(before.copy(landscape = after.landscape), after)
        assertEquals(true, after.demoMode)
    }

    @Test
    fun theHolderPublishesAndPersistsEachChange() {
        val seen = mutableListOf<Landscape>()
        val holder = LandscapeHolder(Landscape.BOSQUE) { seen += it }
        assertEquals(Landscape.BOSQUE, holder.landscape.value)
        holder.set(Landscape.entries.last())
        assertEquals(Landscape.entries.last(), holder.landscape.value)
        assertEquals(listOf(Landscape.entries.last()), seen)
    }

    @Test
    fun theThemeFollowsTheHolderWithoutRelaunch() {
        val holder = LandscapeHolder()
        var colors: FugaColors? = null
        rule.setContent {
            val landscape by holder.landscape.collectAsState()
            FugaTheme(darkTheme = true, landscape = landscape) { colors = MaterialTheme.fugaColors }
        }
        rule.waitForIdle()
        assertEquals(Color(PaletteTokens.of(Landscape.BOSQUE, true).fondo), colors!!.fondo)
        holder.set(Landscape.entries.last())
        rule.waitForIdle()
        assertEquals(Color(PaletteTokens.of(Landscape.entries.last(), true).fondo), colors!!.fondo)
    }
}
