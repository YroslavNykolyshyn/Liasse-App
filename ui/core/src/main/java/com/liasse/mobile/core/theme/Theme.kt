package com.liasse.mobile.core.theme

import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Density
import com.liasse.mobile.model.repository.settings.AccentColor
import com.liasse.mobile.model.repository.settings.ThemeMode

val LocalDarkTheme = staticCompositionLocalOf { false }

private fun AppColors.toColorScheme(darkTheme: Boolean): ColorScheme =
    (if (darkTheme) darkColorScheme() else lightColorScheme()).copy(
        primary = primary,
        onPrimary = onPrimary,
        secondary = secondary,
        onSecondary = onSecondary,
        background = background,
        onBackground = textPrimary,
        surface = surface,
        onSurface = textPrimary,
        surfaceVariant = surfaceVariant,
        onSurfaceVariant = textPrimary,
        outline = outline,
        outlineVariant = border,
        surfaceTint = primary,
        inverseSurface = textPrimary,
        inverseOnSurface = background,
        inversePrimary = accent,
        surfaceContainerLowest = background,
        surfaceContainerLow = surface,
        surfaceContainer = surface,
        surfaceContainerHigh = surfaceVariant,
        surfaceContainerHighest = surfaceVariant,
    )

object AppTheme {
    val colors: AppColors
        @Composable
        @ReadOnlyComposable
        get() = LocalAppColors.current

    val dimensions: AppMetrics
        @Composable
        @ReadOnlyComposable
        get() = LocalDimensions.current
}

@Composable
fun ThemeMode.isDark(): Boolean = when (this) {
    ThemeMode.SYSTEM -> isSystemInDarkTheme()
    ThemeMode.LIGHT -> false
    ThemeMode.DARK -> true
}

private fun contrastRatio(
    a: Color,
    b: Color,
): Float {
    val la = a.luminance()
    val lb = b.luminance()
    return (maxOf(la, lb) + 0.05f) / (minOf(la, lb) + 0.05f)
}

private fun readableOn(
    background: Color,
    light: Color,
    dark: Color,
): Color = if (contrastRatio(background, light) >= contrastRatio(background, dark)) light else dark

fun appColors(
    darkTheme: Boolean,
    accent: AccentColor,
): AppColors {
    val base = if (darkTheme) darkAppColors() else AppColors()
    val primary = accent.colorFor(darkTheme)
    return base.copy(
        primary = primary,
        focusedColor = primary,
        onPrimary = readableOn(primary, light = Color(0xFFFFF8E9), dark = Color(0xFF1F1710)),
        accent = lerp(base.surface, primary, 0.22f), // the soft tint follows the chosen accent
    )
}

@Composable
fun MaterialAppTheme(
    themeMode: ThemeMode = ThemeMode.SYSTEM,
    accent: AccentColor = AccentColor.BROWN,
    fontScale: Float = 1f,
    content: @Composable () -> Unit,
) {
    val darkTheme = themeMode.isDark()

    val colors = remember(darkTheme, accent) { appColors(darkTheme, accent) }
    val colorScheme = remember(colors, darkTheme) { colors.toColorScheme(darkTheme) }
    val dimensions = remember { AppMetrics() }

    val systemDensity = LocalDensity.current
    val density = remember(systemDensity, fontScale) {
        Density(
            density = systemDensity.density,
            fontScale = systemDensity.fontScale * fontScale,
        )
    }

    CompositionLocalProvider(
        LocalDarkTheme provides darkTheme,
        LocalAppColors provides colors,
        LocalDimensions provides dimensions,
        LocalDensity provides density,
    ) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = MaterialTheme.typography,
            content = {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(colors.background),
                ) {
                    content()
                }
            },
        )
    }
}
