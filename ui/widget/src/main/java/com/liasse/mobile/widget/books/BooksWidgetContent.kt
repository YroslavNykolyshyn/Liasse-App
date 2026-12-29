package com.liasse.mobile.widget.books

import android.graphics.Bitmap
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.glance.GlanceModifier
import androidx.glance.Image
import androidx.glance.ImageProvider
import androidx.glance.LocalContext
import androidx.glance.appwidget.LinearProgressIndicator
import androidx.glance.appwidget.cornerRadius
import androidx.glance.appwidget.lazy.LazyColumn
import androidx.glance.appwidget.lazy.items
import androidx.glance.background
import androidx.glance.layout.Alignment
import androidx.glance.layout.Box
import androidx.glance.layout.Column
import androidx.glance.layout.ContentScale
import androidx.glance.layout.Row
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.fillMaxWidth
import androidx.glance.layout.height
import androidx.glance.layout.padding
import androidx.glance.layout.size
import androidx.glance.layout.width
import androidx.glance.text.FontFamily
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextStyle
import com.liasse.mobile.widget.R
import com.liasse.mobile.widget.WidgetColors
import com.liasse.mobile.widget.WidgetSurface
import com.liasse.mobile.widget.WidgetTab
import com.liasse.mobile.widget.opensTab

@Composable
internal fun BooksWidgetContent(
    state: BooksWidgetState,
    covers: Map<String, Bitmap>,
    colors: WidgetColors,
) {
    val context = LocalContext.current

    WidgetSurface(colors = colors, tab = WidgetTab.HOME) {
        LazyColumn(modifier = GlanceModifier.fillMaxSize()) {
            item {
                if (state.current == null) {
                    EmptyCurrentBook(colors)
                } else {
                    CurrentBook(state.current, covers[state.current.id], colors)
                }
            }
            if (state.shelf.isNotEmpty()) {
                item {
                    Text(
                        text = context.getString(R.string.widget_shelf_title, state.shelfCount),
                        modifier = GlanceModifier
                            .fillMaxWidth()
                            .opensTab(WidgetTab.HOME)
                            .padding(top = 12.dp, bottom = 4.dp),
                        style = TextStyle(
                            color = colors.textPrimary,
                            fontSize = 16.sp,
                            fontFamily = FontFamily.Serif,
                        ),
                    )
                }
                items(state.shelf) { book ->
                    ShelfBook(book, covers[book.id], colors)
                }
            }
        }
    }
}

@Composable
private fun CurrentBook(
    book: WidgetBook,
    cover: Bitmap?,
    colors: WidgetColors,
) {
    val context = LocalContext.current

    Row(
        modifier = GlanceModifier
            .fillMaxWidth()
            .background(colors.card)
            .cornerRadius(16.dp)
            .opensTab(WidgetTab.HOME)
            .padding(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        BookCover(book, cover, colors, size = DpSize(56.dp, 84.dp))
        Spacer(modifier = GlanceModifier.width(12.dp))
        Column(modifier = GlanceModifier.defaultWeight()) {
            Text(
                text = context.getString(R.string.widget_reading_now),
                style = TextStyle(color = colors.primary, fontSize = 11.sp, fontWeight = FontWeight.Bold),
                maxLines = 1,
            )
            Text(
                text = book.title,
                style = TextStyle(
                    color = colors.textPrimary,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    fontFamily = FontFamily.Serif,
                ),
                maxLines = 2,
            )
            Text(
                text = book.author,
                style = TextStyle(color = colors.textSecondary, fontSize = 13.sp),
                maxLines = 1,
            )
            if (book.totalPages > 0) {
                Spacer(modifier = GlanceModifier.height(8.dp))
                LinearProgressIndicator(
                    progress = book.progress,
                    modifier = GlanceModifier.fillMaxWidth().height(6.dp),
                    color = colors.primary,
                    backgroundColor = colors.track,
                )
                Spacer(modifier = GlanceModifier.height(4.dp))
                Text(
                    text = context.getString(R.string.widget_pages, book.currentPage, book.totalPages),
                    style = TextStyle(color = colors.textSecondary, fontSize = 12.sp),
                    maxLines = 1,
                )
            }
        }
    }
}

@Composable
private fun EmptyCurrentBook(colors: WidgetColors) {
    val context = LocalContext.current

    Column(
        modifier = GlanceModifier
            .fillMaxWidth()
            .background(colors.card)
            .cornerRadius(16.dp)
            .opensTab(WidgetTab.HOME)
            .padding(16.dp),
    ) {
        Text(
            text = context.getString(R.string.widget_no_current_title),
            style = TextStyle(color = colors.textPrimary, fontSize = 18.sp, fontFamily = FontFamily.Serif),
        )
        Text(
            text = context.getString(R.string.widget_no_current_message),
            style = TextStyle(color = colors.textSecondary, fontSize = 13.sp),
        )
    }
}

@Composable
private fun ShelfBook(
    book: WidgetBook,
    cover: Bitmap?,
    colors: WidgetColors,
) {
    Row(
        modifier = GlanceModifier
            .fillMaxWidth()
            .opensTab(WidgetTab.HOME)
            .padding(vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        BookCover(book, cover, colors, size = DpSize(32.dp, 48.dp))
        Spacer(modifier = GlanceModifier.width(12.dp))
        Column(modifier = GlanceModifier.defaultWeight()) {
            Text(
                text = book.title,
                style = TextStyle(color = colors.textPrimary, fontSize = 14.sp, fontWeight = FontWeight.Medium),
                maxLines = 1,
            )
            Text(
                text = book.author,
                style = TextStyle(color = colors.textSecondary, fontSize = 12.sp),
                maxLines = 1,
            )
        }
    }
}

@Composable
private fun BookCover(
    book: WidgetBook,
    cover: Bitmap?,
    colors: WidgetColors,
    size: DpSize,
) {
    val modifier = GlanceModifier.size(size.width, size.height).cornerRadius(4.dp)

    if (cover != null) {
        Image(
            provider = ImageProvider(cover),
            contentDescription = null,
            modifier = modifier,
            contentScale = ContentScale.Crop,
        )
    } else {
        Box(modifier = modifier.background(colors.primary), contentAlignment = Alignment.Center) {
            Text(
                text = book.title.take(1).uppercase(),
                style = TextStyle(color = colors.onPrimary, fontSize = 18.sp, fontFamily = FontFamily.Serif),
            )
        }
    }
}
