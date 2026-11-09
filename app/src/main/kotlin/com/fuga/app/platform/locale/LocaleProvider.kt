package com.fuga.app.platform.locale

import androidx.appcompat.app.AppCompatDelegate
import androidx.core.os.LocaleListCompat
import app.fuga.domain.model.LanguageSetting

/**
 * Applies the Language_Setting with the AndroidX per-app locale API. On Android 13+ it delegates to the
 * platform LocaleManager; on API 29 to 32 it relies on the AppCompat backport, which needs an
 * AppCompatActivity and the AppLocalesMetadataHolderService entry in the manifest to persist the choice.
 * The activity is recreated by the API; no service is touched.
 */
class LocaleProvider {
    fun current(): LanguageSetting =
        LanguageTags.fromTags(AppCompatDelegate.getApplicationLocales().toLanguageTags())

    fun apply(setting: LanguageSetting) {
        AppCompatDelegate.setApplicationLocales(LocaleListCompat.forLanguageTags(LanguageTags.toTags(setting)))
    }
}
