package com.liasse.mobile.model.repository.settings

val FontScaleRange = 0.8f..1.2f

data class AppSettings(
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val accentColor: AccentColor = AccentColor.BROWN,
    val fontScale: Float = 1f,
    val profilePhotoPath: String? = null,
    val isGuideSeen: Boolean = false,
    val isAiEnabled: Boolean = false,
)

enum class ThemeMode { SYSTEM, LIGHT, DARK }

enum class AccentColor { BROWN, BLUE, GREEN, PINK, PURPLE }
