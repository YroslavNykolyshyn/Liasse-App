package com.liasse.mobile.model.repository.settings

import java.util.Locale

enum class AppLanguage(
    val code: String?,
) {
    SYSTEM(null),
    ENGLISH("en"),
    UKRAINIAN("uk"),
    ;

    fun localeFor(systemLocale: Locale): Locale = when (code) {
        null, systemLocale.language -> systemLocale
        else -> Locale.Builder().setLanguage(code).setRegion(systemLocale.country).build()
    }

    companion object {
        fun fromCode(code: String?): AppLanguage = entries.firstOrNull { it.code == code } ?: SYSTEM
    }
}
