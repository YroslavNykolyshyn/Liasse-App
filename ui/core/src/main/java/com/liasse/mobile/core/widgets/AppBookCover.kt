package com.liasse.mobile.core.widgets

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.MenuBook
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import com.liasse.mobile.core.theme.BookCoverPalette
import com.liasse.mobile.core.theme.DMSerifDisplay
import com.liasse.mobile.core.theme.MaterialAppTheme
import kotlin.math.absoluteValue

@Composable
fun AppBookCover(
    coverPath: String?,
    title: String,
    modifier: Modifier = Modifier,
    author: String? = null,
    contentDescription: String? = null,
    shape: Shape = RoundedCornerShape(6.dp),
) {
    Box(modifier = modifier.clip(shape)) {
        GeneratedBookCover(
            title = title,
            author = author,
            modifier = Modifier.fillMaxSize(),
        )
        if (!coverPath.isNullOrBlank()) {
            AsyncImage(
                model = coverPath,
                contentDescription = contentDescription,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
            )
        }
    }
}

@Composable
private fun GeneratedBookCover(
    title: String,
    author: String?,
    modifier: Modifier = Modifier,
) {
    val cloth = BookCoverPalette[title.trim().lowercase().hashCode().absoluteValue % BookCoverPalette.size]
    val ink = Color(0xFFF6EBD9)
    val gilt = Color(0xFFD9B877)

    BoxWithConstraints(
        modifier = modifier.background(
            Brush.linearGradient(listOf(cloth.copy(alpha = 0.85f).compositeOver(Color.White), cloth)),
        ),
    ) {
        val coverWidth = maxWidth
        val spineWidth = coverWidth * 0.09f
        val inset = coverWidth * 0.1f
        val density = LocalDensity.current
        val titleSize = with(density) { (coverWidth * 0.13f).toSp() }
        val authorSize = with(density) { (coverWidth * 0.08f).toSp() }

        Row(modifier = Modifier.fillMaxSize()) {
            Box(
                modifier = Modifier
                    .width(spineWidth)
                    .fillMaxHeight()
                    .background(Color.Black.copy(alpha = 0.22f)),
            )
            Box(
                modifier = Modifier
                    .width(1.dp)
                    .fillMaxHeight()
                    .background(Color.White.copy(alpha = 0.18f)),
            )
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(start = spineWidth + inset * 0.6f, end = inset * 0.8f)
                .padding(vertical = inset),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween,
        ) {
            GiltRule(color = gilt)

            if (title.isBlank()) {
                Icon(
                    imageVector = Icons.AutoMirrored.Outlined.MenuBook,
                    contentDescription = null,
                    tint = ink,
                    modifier = Modifier.size(coverWidth * 0.35f),
                )
            } else {
                Text(
                    text = title,
                    color = ink,
                    fontFamily = DMSerifDisplay,
                    fontSize = titleSize,
                    lineHeight = titleSize * 1.1f,
                    textAlign = TextAlign.Center,
                    maxLines = 4,
                    overflow = TextOverflow.Ellipsis,
                )
            }

            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                if (!author.isNullOrBlank() && coverWidth >= 72.dp) {
                    Text(
                        text = author.uppercase(),
                        color = ink.copy(alpha = 0.8f),
                        fontSize = authorSize,
                        textAlign = TextAlign.Center,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(bottom = inset * 0.4f),
                    )
                }
                GiltRule(color = gilt)
            }
        }
    }
}

@Composable
private fun GiltRule(color: Color) {
    Box(
        modifier = Modifier
            .fillMaxWidth(0.6f)
            .height(1.dp)
            .background(color.copy(alpha = 0.7f)),
    )
}

@Preview
@Composable
private fun AppBookCoverPreview() {
    MaterialAppTheme {
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            AppBookCover(
                coverPath = null,
                title = "The Name of the Wind",
                author = "Patrick Rothfuss",
                modifier = Modifier.size(width = 116.dp, height = 164.dp),
            )
            AppBookCover(
                coverPath = null,
                title = "Dune",
                modifier = Modifier.size(width = 64.dp, height = 98.dp),
            )
            AppBookCover(
                coverPath = null,
                title = "",
                modifier = Modifier.size(width = 56.dp, height = 84.dp),
            )
        }
    }
}
