package com.liasse.mobile.core.utils

import java.time.Month
import java.time.format.TextStyle
import java.util.Locale
import org.junit.Assert.assertEquals
import org.junit.Test

class AppLocaleTest {

    @Test
    fun englishDeviceLocale_isKept() {
        assertEquals(Locale.UK, appLocale(Locale.UK))
    }

    @Test
    fun otherLanguage_becomesEnglishWithSameRegion() {
        val locale = appLocale(Locale.forLanguageTag("uk-UA"))

        assertEquals("en", locale.language)
        assertEquals("UA", locale.country)
        assertEquals("January", Month.JANUARY.getDisplayName(TextStyle.FULL_STANDALONE, locale))
    }

    @Test
    fun otherLanguageWithoutRegion_becomesPlainEnglish() {
        assertEquals(Locale.ENGLISH, appLocale(Locale.GERMAN))
    }
}
