package com.liasse.mobile.model.repository.settings

import org.junit.Assert.assertEquals
import org.junit.Test
import java.util.Locale

class AppLanguageTest {
    @Test
    fun system_keepsTheDeviceLocale() {
        assertEquals(Locale.GERMANY, AppLanguage.SYSTEM.localeFor(Locale.GERMANY))
    }

    @Test
    fun chosenLanguage_keepsTheDeviceRegion() {
        assertEquals(
            Locale.forLanguageTag("en-UA"),
            AppLanguage.ENGLISH.localeFor(Locale.forLanguageTag("uk-UA")),
        )
        assertEquals(Locale.forLanguageTag("uk-US"), AppLanguage.UKRAINIAN.localeFor(Locale.US))
    }

    @Test
    fun chosenLanguage_onDeviceWithoutRegion_isPlainLanguage() {
        assertEquals(Locale.forLanguageTag("uk"), AppLanguage.UKRAINIAN.localeFor(Locale.ENGLISH))
    }

    @Test
    fun unknownCode_fallsBackToSystem() {
        assertEquals(AppLanguage.UKRAINIAN, AppLanguage.fromCode("uk"))
        assertEquals(AppLanguage.SYSTEM, AppLanguage.fromCode("de"))
        assertEquals(AppLanguage.SYSTEM, AppLanguage.fromCode(null))
    }
}
