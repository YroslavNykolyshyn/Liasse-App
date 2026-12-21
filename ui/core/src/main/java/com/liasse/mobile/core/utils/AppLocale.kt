package com.liasse.mobile.core.utils

import java.util.Locale

private val AppLanguage: String = Locale.ENGLISH.language

fun appLocale(deviceLocale: Locale = Locale.getDefault()): Locale = if (deviceLocale.language == AppLanguage) {
    deviceLocale
} else {
    Locale.Builder().setLanguage(AppLanguage).setRegion(deviceLocale.country).build()
}
