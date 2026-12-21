package com.liasse.mobile.core.widgets

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import com.liasse.mobile.core.theme.AppTheme

sealed interface ButtonStyle {
    data object White : ButtonStyle

    data object Primary : ButtonStyle

    data object Surface : ButtonStyle
}

@Composable
fun AppActionButton(
    modifier: Modifier = Modifier,
    text: String,
    icon: ImageVector? = null,
    onClick: () -> Unit,
    style: ButtonStyle = ButtonStyle.Primary,
) {
    val backgroundColor = when (style) {
        ButtonStyle.White -> Color.Transparent
        ButtonStyle.Primary -> AppTheme.colors.primary
        ButtonStyle.Surface -> AppTheme.colors.surface
    }

    val contentColor = when (style) {
        ButtonStyle.White -> AppTheme.colors.primary
        ButtonStyle.Primary -> Color.White
        ButtonStyle.Surface -> AppTheme.colors.primary
    }

    val border = when (style) {
        ButtonStyle.White -> BorderStroke(AppTheme.dimensions.dividerSize, AppTheme.colors.primary)

        ButtonStyle.Primary,
        ButtonStyle.Surface,
        -> null
    }

    Row(
        modifier = modifier
            .heightIn(min = AppTheme.dimensions.buttonHeightMedium)
            .clip(RoundedCornerShape(AppTheme.dimensions.cornerRadiusLarge))
            .background(backgroundColor)
            .then(
                if (border != null) {
                    Modifier.border(
                        border = border,
                        shape = RoundedCornerShape(AppTheme.dimensions.cornerRadiusLarge),
                    )
                } else {
                    Modifier
                },
            )
            .clickable(
                role = Role.Button,
                onClick = onClick,
            )
            .padding(horizontal = AppTheme.dimensions.paddingMedium, vertical = AppTheme.dimensions.paddingRegular),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (icon != null) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = contentColor,
            )

            Spacer(Modifier.width(AppTheme.dimensions.paddingSmall))
        }

        Text(
            text = text,
            color = contentColor,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
        )
    }
}
