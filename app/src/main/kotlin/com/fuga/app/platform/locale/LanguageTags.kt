package com.fuga.app.platform.locale

import app.fuga.domain.model.LanguageSetting

/**
 * Pure mapping between Language_Setting and the BCP-47 tag list handed to the per-app locale API.
 * An empty list means "follow the system"; a system language that is not shipped falls back to English
 * because the default resources (values/) are English.
 */
object LanguageTags {
    fun toTags(setting: LanguageSetting): String = when (setting) {
        LanguageSetting.SYSTEM -> ""
        LanguageSetting.EN -> "en"
        LanguageSetting.ES -> "es"
    }

    /** Unknown or invalid stored tags give SYSTEM, without error (17.13). */
    fun fromTags(tags: String?): LanguageSetting {
        val first = tags?.trim()?.substringBefore(',')?.substringBefore('-')?.lowercase().orEmpty()
        return when (first) {
            "en" -> LanguageSetting.EN
            "es" -> LanguageSetting.ES
            else -> LanguageSetting.SYSTEM
        }
    }
}
