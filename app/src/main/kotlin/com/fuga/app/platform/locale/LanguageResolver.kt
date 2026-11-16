package com.fuga.app.platform.locale

import app.fuga.domain.model.Language
import app.fuga.domain.model.LanguageSetting

/**
 * The shipped language used for Invitation text (17.2, 17.13): the Language_Setting if it names one; otherwise the system
 * language if it is shipped; otherwise English. Pure: the caller passes the system language tag (for example `es-ES`).
 */
object LanguageResolver {
    fun resolve(setting: LanguageSetting, systemTag: String?): Language = when (setting) {
        LanguageSetting.EN -> Language.EN
        LanguageSetting.ES -> Language.ES
        LanguageSetting.SYSTEM -> when (LanguageTags.fromTags(systemTag)) {
            LanguageSetting.ES -> Language.ES
            else -> Language.EN
        }
    }
}
