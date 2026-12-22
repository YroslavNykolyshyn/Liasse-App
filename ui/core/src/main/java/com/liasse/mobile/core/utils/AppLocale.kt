package com.liasse.mobile.core.utils

import android.content.res.Configuration
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalProvidableLocaleList
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.text.intl.LocaleList
import com.liasse.mobile.model.repository.settings.AppLanguage
import java.util.Locale

private val FallbackLanguage: String = Locale.ENGLISH.language

private val TranslatedLanguages: Set<String> = AppLanguage.entries.mapNotNull { it.code }.toSet()

fun appLocale(deviceLocale: Locale = Locale.getDefault()): Locale = if (deviceLocale.language in TranslatedLanguages) {
    deviceLocale
} else {
    Locale.Builder().setLanguage(FallbackLanguage).setRegion(deviceLocale.country).build()
}

@Composable
fun ProvideAppLocale(content: @Composable () -> Unit) {
    val configuration = LocalConfiguration.current
    val deviceLocale = configuration.locales[0]
    val locale = appLocale(deviceLocale)
    if (locale == deviceLocale) {
        content()
    } else {
        val context = LocalContext.current
        val localizedContext = remember(context, configuration, locale) {
            context.createConfigurationContext(Configuration(configuration).apply { setLocale(locale) })
        }
        CompositionLocalProvider(
            LocalConfiguration provides localizedContext.resources.configuration,
            LocalContext provides localizedContext,
            LocalResources provides localizedContext.resources,
            LocalProvidableLocaleList provides LocaleList(locale.toLanguageTag()),
            content = content,
        )
    }
}
