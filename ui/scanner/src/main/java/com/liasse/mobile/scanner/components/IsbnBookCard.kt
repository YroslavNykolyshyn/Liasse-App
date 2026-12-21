package com.liasse.mobile.scanner.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.liasse.mobile.core.theme.AppTheme
import com.liasse.mobile.core.widgets.AppBookCover
import com.liasse.mobile.scanner.IsbnBookUiModel
import com.liasse.mobile.scanner.R

@Composable
internal fun IsbnBookCard(
    book: IsbnBookUiModel,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val shape = RoundedCornerShape(AppTheme.dimensions.cornerRadiusMedium)

    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(shape)
            .background(AppTheme.colors.inputBackground)
            .border(AppTheme.dimensions.dividerSize, AppTheme.colors.border, shape)
            .clickable(role = Role.Button, onClick = onClick)
            .padding(AppTheme.dimensions.paddingExtraSmall),
        horizontalArrangement = Arrangement.spacedBy(AppTheme.dimensions.paddingMedium),
    ) {
        IsbnBookCover(book = book)
        BookDetails(
            book = book,
            modifier = Modifier.weight(1f),
        )
    }
}

@Composable
internal fun IsbnBookCover(
    book: IsbnBookUiModel,
    modifier: Modifier = Modifier,
) {
    AppBookCover(
        coverPath = book.coverUrl,
        title = book.title,
        author = book.authors,
        contentDescription = stringResource(R.string.scan_isbn_cover_description, book.title),
        shape = RoundedCornerShape(AppTheme.dimensions.paddingTiny),
        modifier = modifier.size(width = 72.dp, height = 104.dp),
    )
}

@Composable
internal fun BookDetails(
    book: IsbnBookUiModel,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(AppTheme.dimensions.paddingTinyExtra),
    ) {
        Text(
            text = book.title,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.SemiBold,
            color = AppTheme.colors.textPrimary,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
        book.authors?.let {
            Text(
                text = it,
                style = MaterialTheme.typography.bodyMedium,
                color = AppTheme.colors.textPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        listOfNotNull(book.publisher, book.publishedYear)
            .joinToString(" · ")
            .ifEmpty { null }
            ?.let { DetailText(it) }
        DetailText(stringResource(R.string.scan_isbn_isbn_label, book.isbn))
        DetailText(
            book.pageCount?.let { stringResource(R.string.scan_isbn_pages, it) }
                ?: stringResource(R.string.scan_isbn_pages_unknown),
        )
    }
}

@Composable
private fun DetailText(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.bodySmall,
        color = AppTheme.colors.secondary,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
    )
}
