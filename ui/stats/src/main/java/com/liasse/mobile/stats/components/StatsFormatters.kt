package com.liasse.mobile.stats.components

import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.platform.LocalLocale
import com.liasse.mobile.core.utils.appLocale
import com.liasse.mobile.model.repository.settings.AppLanguage
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import java.util.Locale

@Composable
@ReadOnlyComposable
internal fun currentLocale(): Locale = appLocale(LocalLocale.current.platformLocale)

internal object StatsFormats {
    fun monthYear(locale: Locale): DateTimeFormatter = DateTimeFormatter.ofPattern("LLLL yyyy", locale)

    fun month(locale: Locale): DateTimeFormatter = DateTimeFormatter.ofPattern("LLLL", locale)

    fun fullDay(locale: Locale): DateTimeFormatter = DateTimeFormatter.ofPattern(
        if (locale.language == AppLanguage.UKRAINIAN.code) "EEEE, d MMMM" else "EEEE, MMMM d",
        locale,
    )

    fun shortDate(locale: Locale): DateTimeFormatter =
        DateTimeFormatter.ofLocalizedDate(FormatStyle.MEDIUM).withLocale(locale)

    fun time(locale: Locale): DateTimeFormatter =
        DateTimeFormatter.ofLocalizedTime(FormatStyle.SHORT).withLocale(locale)
}
