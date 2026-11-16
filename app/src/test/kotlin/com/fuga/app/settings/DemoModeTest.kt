package com.fuga.app.settings

import app.fuga.domain.model.Language
import app.fuga.domain.model.LanguageSetting
import com.fuga.app.platform.locale.LanguageResolver
import kotlinx.coroutines.runBlocking
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class DemoModeTest {

    @Test
    fun defaultsToOffAndTurnsOnAndOffPersisting() = runBlocking {
        val saved = ArrayList<Boolean>()
        val holder = DemoModeHolder(false) { saved += it }
        assertFalse(holder.enabled.value)
        assertTrue(holder.set(true))
        assertTrue(holder.enabled.value)
        assertTrue(holder.set(false))
        assertFalse(holder.enabled.value)
        assertEquals(listOf(true, false), saved)
    }

    @Test
    fun theStoredValueIsTheInitialState() {
        assertTrue(DemoModeHolder(true).enabled.value)
    }

    @Test
    fun aFailedSaveKeepsThePreviousStateAndRaisesTheError() = runBlocking {
        var fail = true
        val holder = DemoModeHolder(false) { if (fail) error("disk full") }
        assertFalse(holder.set(true))
        assertFalse(holder.enabled.value)
        assertTrue(holder.changeFailed.value)
        fail = false
        assertTrue(holder.set(true))
        assertTrue(holder.enabled.value)
        assertFalse(holder.changeFailed.value)
    }

    @Test
    fun settingTheCurrentStateWritesNothing() = runBlocking {
        var writes = 0
        val holder = DemoModeHolder(true) { writes++ }
        assertTrue(holder.set(true))
        assertEquals(0, writes)
    }

    @Test
    fun theLanguageOfTheInvitationFollowsTheSettingThenTheSystemThenEnglish() {
        assertEquals(Language.ES, LanguageResolver.resolve(LanguageSetting.ES, "en-US"))
        assertEquals(Language.EN, LanguageResolver.resolve(LanguageSetting.EN, "es-ES"))
        assertEquals(Language.ES, LanguageResolver.resolve(LanguageSetting.SYSTEM, "es-MX"))
        assertEquals(Language.EN, LanguageResolver.resolve(LanguageSetting.SYSTEM, "en-GB"))
        assertEquals(Language.EN, LanguageResolver.resolve(LanguageSetting.SYSTEM, "fr-FR"))
        assertEquals(Language.EN, LanguageResolver.resolve(LanguageSetting.SYSTEM, null))
        assertEquals(Language.EN, LanguageResolver.resolve(LanguageSetting.SYSTEM, ""))
    }
}
