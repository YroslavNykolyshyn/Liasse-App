package com.liasse.mobile.model.repository.settings

import android.app.LocaleManager
import android.content.Context
import android.content.res.Configuration
import android.content.res.Resources
import android.os.Build
import android.os.LocaleList
import androidx.annotation.ChecksSdkIntAtLeast
import androidx.annotation.RequiresApi
import androidx.core.content.edit
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.Locale
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class AppLanguageStore @Inject constructor(
    @ApplicationContext private val context: Context,
) {
    private val _language = MutableStateFlow(context.savedAppLanguage())
    val language: StateFlow<AppLanguage> = _language.asStateFlow()

    val localizedContext: Context get() = context.withAppLanguage()

    fun refresh() {
        _language.value = context.savedAppLanguage()
    }

    fun setLanguage(language: AppLanguage) {
        if (systemHandlesAppLanguage) {
            val manager = context.localeManager
            manager.applicationLocales = when (language) {
                AppLanguage.SYSTEM -> LocaleList.getEmptyLocaleList()
                else -> LocaleList(language.localeFor(manager.systemLocales[0]))
            }
        } else {
            context.languagePreferences.edit { putString(KEY_LANGUAGE, language.code) }
        }
        _language.value = language
    }
}

val systemHandlesAppLanguage: Boolean
    @ChecksSdkIntAtLeast(api = Build.VERSION_CODES.TIRAMISU)
    get() = Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU

fun Context.savedAppLanguage(): AppLanguage = AppLanguage.fromCode(
    if (systemHandlesAppLanguage) {
        localeManager.applicationLocales[0]?.language
    } else {
        languagePreferences.getString(KEY_LANGUAGE, null)
    },
)

fun Context.withAppLanguage(): Context {
    val language = savedAppLanguage()
    if (systemHandlesAppLanguage || language == AppLanguage.SYSTEM) return this
    val configuration = Configuration().apply {
        fontScale = 0f
        setLocale(language.localeFor(deviceLocale))
    }
    return createConfigurationContext(configuration)
}

fun Context.applyDefaultLocale() {
    if (!systemHandlesAppLanguage) Locale.setDefault(savedAppLanguage().localeFor(deviceLocale))
}

private const val KEY_LANGUAGE = "language"

private val deviceLocale: Locale get() = Resources.getSystem().configuration.locales[0]

private val Context.languagePreferences
    get() = getSharedPreferences("app_language", Context.MODE_PRIVATE)

private val Context.localeManager: LocaleManager
    @RequiresApi(Build.VERSION_CODES.TIRAMISU)
    get() = getSystemService(LocaleManager::class.java)
