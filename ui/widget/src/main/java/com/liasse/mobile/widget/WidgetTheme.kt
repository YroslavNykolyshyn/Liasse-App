package com.liasse.mobile.widget

import androidx.compose.ui.graphics.Color
import androidx.glance.color.ColorProvider
import androidx.glance.unit.ColorProvider
import com.liasse.mobile.core.theme.AppColors
import com.liasse.mobile.core.theme.appColors
import com.liasse.mobile.model.repository.settings.AccentColor
import com.liasse.mobile.model.repository.settings.ISettingsRepository
import com.liasse.mobile.model.repository.settings.ThemeMode
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import androidx.glance.unit.ColorProvider as FixedColorProvider

data class WidgetTheme(
    val themeMode: ThemeMode,
    val accentColor: AccentColor,
)

class WidgetThemeSource @Inject constructor(
    private val settingsRepository: ISettingsRepository,
) {
    fun observe(): Flow<WidgetTheme> = settingsRepository.settings
        .map { WidgetTheme(it.themeMode, it.accentColor) }
        .distinctUntilChanged()
}

internal class WidgetColors(
    theme: WidgetTheme,
) {
    private val day = appColors(darkTheme = theme.themeMode == ThemeMode.DARK, accent = theme.accentColor)
    private val night = appColors(darkTheme = theme.themeMode != ThemeMode.LIGHT, accent = theme.accentColor)

    val background = provider(AppColors::background)
    val primary = provider(AppColors::primary)
    val onPrimary = provider(AppColors::onPrimary)
    val track = provider(AppColors::border)
    val textPrimary = provider(AppColors::textPrimary)
    val textSecondary = provider(AppColors::textSecondary)
    val textHint = provider(AppColors::textHint)
    val onCover = FixedColorProvider(Color.White)

    private fun provider(color: (AppColors) -> Color): ColorProvider =
        ColorProvider(day = color(day), night = color(night))
}
