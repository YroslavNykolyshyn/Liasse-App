package com.liasse.mobile.core.theme

import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import com.liasse.mobile.model.repository.settings.AccentColor

@Immutable
data class AppColors(
    // Brand
    val primary: Color = Color(0xFF73513D),
    val secondary: Color = Color(0xFF958574),
    val darkPrimary: Color = Color(0xFFD0A98B),

    // Text
    val textPrimary: Color = Color(0xFF34291F),
    val textSecondary: Color = Color(0xFF958574),
    val textHint: Color = Color(0xFFA39484),

    // Backgrounds
    val background: Color = Color(0xFFF8F5EF),
    val surface: Color = Color(0xFFFFF8E9),
    val surfaceVariant: Color = Color(0xFFEFE8DE),
    val inputBackground: Color = Color(0xFFFFFCF8),
    val bottomBarBackground: Color = Color(0xFFFFFCF7),
    val errorContainerColor: Color = Color(0xFFFFF1ED),
    val favoriteBackground: Color = Color(0xFFAD3659),

    // Borders and accents
    val border: Color = Color(0xFFE8DED2),
    val outline: Color = Color(0xFFE8E0D6),
    val accent: Color = Color(0xFFE4D2C2),
    val focusedColor: Color = Color(0xFF79543E),

    // Error
    val errorColor: Color = Color(0xFFBA5145),
    val deleteColor: Color = Color(0xFFBA1A1A),

    // On-color
    val onPrimary: Color = Color(0xFFFFF8E9),
    val onSecondary: Color = Color(0xFF34291F),
)

fun darkAppColors() = AppColors(
    primary = Color(0xFFD0A98B),
    secondary = Color(0xFFB09F8E),

    // Text
    textPrimary = Color(0xFFF1E8DC),
    textSecondary = Color(0xFFB5A696),
    textHint = Color(0xFF8E8071),

    // Backgrounds
    background = Color(0xFF16120E),
    surface = Color(0xFF201A15),
    surfaceVariant = Color(0xFF2E2620),
    inputBackground = Color(0xFF1B1511),
    bottomBarBackground = Color(0xFF1C1712),

    // Borders and accents
    border = Color(0xFF3F342B),
    outline = Color(0xFF5A4C40),
    accent = Color(0xFF4A3A2E),

    // On-color
    onPrimary = Color(0xFF2A1D13),
    onSecondary = Color(0xFF1F1710),
)

fun AccentColor.colorFor(darkTheme: Boolean): Color =
    if (darkTheme) {
        when (this) {
            AccentColor.BROWN -> Color(0xFFD0A98B)
            AccentColor.BLUE -> Color(0xFF8FB0D0)
            AccentColor.GREEN -> Color(0xFF8CC49D)
            AccentColor.PINK -> Color(0xFFD883A6)
            AccentColor.PURPLE -> Color(0xFFB993E0)
        }
    } else {
        when (this) {
            AccentColor.BROWN -> Color(0xFF73513D)
            AccentColor.BLUE -> Color(0xFF6F8EAD)
            AccentColor.GREEN -> Color(0xFF6FA57F)
            AccentColor.PINK -> Color(0xFFB95C84)
            AccentColor.PURPLE -> Color(0xFF9B6BC9)
        }
    }

val LocalAppColors = staticCompositionLocalOf {
    AppColors()
}

val BookCoverPalette = listOf(
    Color(0xFF73513D),
    Color(0xFF8C3B2E),
    Color(0xFF3E5A4C),
    Color(0xFF2F4858),
    Color(0xFF5B3A55),
    Color(0xFF6B6B3A),
    Color(0xFF8A5A2B),
    Color(0xFF3B3F5C),
)
