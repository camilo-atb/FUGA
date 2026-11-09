package com.fuga.app.platform.locale

import app.fuga.domain.model.LanguageSetting
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

class LanguageTagsTest {
    @Test
    fun roundTripsShippedSettings() {
        LanguageSetting.entries.forEach { assertEquals(it, LanguageTags.fromTags(LanguageTags.toTags(it))) }
    }

    @Test
    fun unshippedOrInvalidTagsGiveSystem() {
        listOf(null, "", "pt", "fr-CA", "zz", "  ").forEach {
            assertEquals(LanguageSetting.SYSTEM, LanguageTags.fromTags(it))
        }
    }

    @Test
    fun regionalTagsMapToTheShippedLanguage() {
        assertEquals(LanguageSetting.ES, LanguageTags.fromTags("es-CO"))
        assertEquals(LanguageSetting.EN, LanguageTags.fromTags("en-US,es"))
    }
}
