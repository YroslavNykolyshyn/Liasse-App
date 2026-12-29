package com.liasse.mobile.widget.books

import android.graphics.Bitmap
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.min
import androidx.compose.ui.unit.sp
import androidx.glance.ColorFilter
import androidx.glance.GlanceModifier
import androidx.glance.Image
import androidx.glance.ImageProvider
import androidx.glance.LocalContext
import androidx.glance.LocalSize
import androidx.glance.appwidget.LinearProgressIndicator
import androidx.glance.background
import androidx.glance.layout.Alignment
import androidx.glance.layout.Box
import androidx.glance.layout.Column
import androidx.glance.layout.Row
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxHeight
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.fillMaxWidth
import androidx.glance.layout.height
import androidx.glance.layout.size
import androidx.glance.layout.width
import androidx.glance.text.FontFamily
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextAlign
import androidx.glance.text.TextStyle
import com.liasse.mobile.widget.R
import com.liasse.mobile.widget.WidgetColors
import com.liasse.mobile.widget.WidgetPadding
import com.liasse.mobile.widget.WidgetSurface
import com.liasse.mobile.widget.WidgetTab
import com.liasse.mobile.widget.widgetFontScale

private val WideWidth = 200.dp
private val ShortHeight = 105.dp
private val TallHeight = 145.dp
private val CompactTextHeight = 20.dp
private val CompactSpacing = 18.dp
private val MaxCoverHeight = 180.dp

@Composable
internal fun BooksWidgetContent(
    state: BooksWidgetState,
    cover: Bitmap?,
    colors: WidgetColors,
) {
    WidgetSurface(colors = colors, tab = WidgetTab.HOME) {
        when {
            state.current == null -> NoCurrentBook(colors)
            LocalSize.current.width >= WideWidth -> WideBook(state.current, cover, colors)
            else -> CompactBook(state.current, cover, colors)
        }
    }
}

@Composable
private fun WideBook(
    book: WidgetBook,
    cover: Bitmap?,
    colors: WidgetColors,
) {
    val size = LocalSize.current
    val fontScale = widgetFontScale()
    val isTall = size.height >= TallHeight * fontScale
    val hasRoomForAuthor = size.height >= ShortHeight * fontScale
    val coverHeight = min(size.height - WidgetPadding * 2, min(MaxCoverHeight, size.width * 0.5f))

    Row(modifier = GlanceModifier.fillMaxSize(), verticalAlignment = Alignment.CenterVertically) {
        BookCover(book, cover, colors, height = coverHeight)
        Spacer(modifier = GlanceModifier.width(14.dp))
        Column(
            modifier = GlanceModifier.defaultWeight().fillMaxHeight(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (isTall) {
                Text(
                    text = LocalContext.current.getString(R.string.widget_reading_now),
                    style = TextStyle(color = colors.primary, fontSize = 11.sp, fontWeight = FontWeight.Bold),
                    maxLines = 1,
                )
                Spacer(modifier = GlanceModifier.height(2.dp))
            }
            BookTitle(book, colors, maxLines = if (isTall) 2 else 1)
            if (hasRoomForAuthor) {
                Text(
                    text = book.author,
                    style = TextStyle(color = colors.textSecondary, fontSize = 13.sp),
                    maxLines = 1,
                )
            }
            if (book.totalPages > 0) {
                Spacer(modifier = GlanceModifier.height(if (isTall) 12.dp else 6.dp))
                BookProgress(book, colors)
            }
        }
    }
}

@Composable
private fun CompactBook(
    book: WidgetBook,
    cover: Bitmap?,
    colors: WidgetColors,
) {
    val coverHeight =
        min(
            LocalSize.current.height - WidgetPadding * 2 - CompactSpacing - CompactTextHeight * widgetFontScale(),
            MaxCoverHeight,
        )

    Column(
        modifier = GlanceModifier.fillMaxSize(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        BookCover(book, cover, colors, height = coverHeight)
        Spacer(modifier = GlanceModifier.height(8.dp))
        if (book.totalPages > 0) {
            ProgressBar(book, colors)
            Spacer(modifier = GlanceModifier.height(4.dp))
            Percent(book, colors)
        } else {
            Text(
                text = book.title,
                style = TextStyle(color = colors.textPrimary, fontSize = 13.sp, fontWeight = FontWeight.Bold),
                maxLines = 1,
            )
        }
    }
}

@Composable
private fun BookTitle(
    book: WidgetBook,
    colors: WidgetColors,
    maxLines: Int,
) {
    Text(
        text = book.title,
        style = TextStyle(
            color = colors.textPrimary,
            fontSize = 18.sp,
            fontWeight = FontWeight.Bold,
            fontFamily = FontFamily.Serif,
        ),
        maxLines = maxLines,
    )
}

@Composable
private fun BookProgress(
    book: WidgetBook,
    colors: WidgetColors,
) {
    ProgressBar(book, colors)
    Spacer(modifier = GlanceModifier.height(4.dp))
    Row(modifier = GlanceModifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Text(
            text = LocalContext.current.getString(R.string.widget_pages, book.currentPage, book.totalPages),
            modifier = GlanceModifier.defaultWeight(),
            style = TextStyle(color = colors.textSecondary, fontSize = 12.sp),
            maxLines = 1,
        )
        Percent(book, colors)
    }
}

@Composable
private fun ProgressBar(
    book: WidgetBook,
    colors: WidgetColors,
) {
    LinearProgressIndicator(
        progress = book.progress,
        modifier = GlanceModifier.fillMaxWidth().height(6.dp),
        color = colors.primary,
        backgroundColor = colors.track,
    )
}

@Composable
private fun Percent(
    book: WidgetBook,
    colors: WidgetColors,
) {
    Text(
        text = LocalContext.current.getString(R.string.widget_percent, book.percent),
        style = TextStyle(color = colors.primary, fontSize = 13.sp, fontWeight = FontWeight.Bold),
        maxLines = 1,
    )
}

@Composable
private fun NoCurrentBook(colors: WidgetColors) {
    val context = LocalContext.current

    Column(
        modifier = GlanceModifier.fillMaxSize(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = context.getString(R.string.widget_no_current_title),
            style = TextStyle(
                color = colors.textPrimary,
                fontSize = 18.sp,
                fontFamily = FontFamily.Serif,
                textAlign = TextAlign.Center,
            ),
        )
        if (LocalSize.current.height >= ShortHeight * widgetFontScale()) {
            Spacer(modifier = GlanceModifier.height(4.dp))
            Text(
                text = context.getString(R.string.widget_no_current_message),
                style = TextStyle(color = colors.textSecondary, fontSize = 13.sp, textAlign = TextAlign.Center),
            )
        }
    }
}

@Composable
private fun BookCover(
    book: WidgetBook,
    cover: Bitmap?,
    colors: WidgetColors,
    height: Dp,
) {
    val modifier = GlanceModifier.size(width = height * 2 / 3, height = height)

    if (cover != null) {
        Image(provider = ImageProvider(cover), contentDescription = null, modifier = modifier)
    } else {
        Box(
            modifier = modifier.background(
                imageProvider = ImageProvider(R.drawable.widget_cell),
                colorFilter = ColorFilter.tint(colors.primary),
            ),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = book.title.take(1).uppercase(),
                style = TextStyle(color = colors.onPrimary, fontSize = 28.sp, fontFamily = FontFamily.Serif),
            )
        }
    }
}
