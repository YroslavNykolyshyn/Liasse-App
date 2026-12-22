package com.liasse.mobile.core.utils

import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.Month
import java.time.format.TextStyle
import java.util.Locale

class AppLocaleTest {
    @Test
    fun englishDeviceLocale_isKept() {
        assertEquals(Locale.UK, appLocale(Locale.UK))
    }

    @Test
    fun ukrainianDeviceLocale_isKept() {
        val ukrainian = Locale.forLanguageTag("uk-UA")

        assertEquals(ukrainian, appLocale(ukrainian))
    }

    @Test
    fun otherLanguage_becomesEnglishWithSameRegion() {
        val locale = appLocale(Locale.GERMANY)

        assertEquals("en", locale.language)
        assertEquals("DE", locale.country)
        assertEquals("January", Month.JANUARY.getDisplayName(TextStyle.FULL_STANDALONE, locale))
    }

    @Test
    fun otherLanguageWithoutRegion_becomesPlainEnglish() {
        assertEquals(Locale.ENGLISH, appLocale(Locale.GERMAN))
    }
}
