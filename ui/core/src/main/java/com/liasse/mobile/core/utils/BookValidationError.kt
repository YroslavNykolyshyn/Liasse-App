package com.liasse.mobile.core.utils

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import com.liasse.mobile.core.R

data class BookValidationResult(
    val isValid: Boolean,
    val errors: Set<BookValidationError> = emptySet()
)

enum class BookValidationField {
    TITLE,
    AUTHOR,
    TOTAL_PAGES
}

enum class BookValidationError(
    val field: BookValidationField
) {
    TITLE_REQUIRED(BookValidationField.TITLE),
    TITLE_TOO_SHORT(BookValidationField.TITLE),
    TITLE_TOO_LONG(BookValidationField.TITLE),

    AUTHOR_REQUIRED(BookValidationField.AUTHOR),
    AUTHOR_TOO_SHORT(BookValidationField.AUTHOR),
    AUTHOR_TOO_LONG(BookValidationField.AUTHOR),

    INVALID_TOTAL_PAGES(BookValidationField.TOTAL_PAGES)
}

object BookValidator {

    private const val MIN_TITLE_LENGTH = 2
    private const val MAX_TITLE_LENGTH = 120

    private const val MIN_AUTHOR_LENGTH = 2
    private const val MAX_AUTHOR_LENGTH = 100

    private const val MAX_TOTAL_PAGES = 100_000L

    fun validate(
        title: String,
        author: String,
        totalPages: String
    ): BookValidationResult {
        val errors = buildSet {
            validateTitle(title)?.let(::add)
            validateAuthor(author)?.let(::add)
            validateTotalPages(totalPages)?.let(::add)
        }

        return BookValidationResult(
            isValid = errors.isEmpty(),
            errors = errors
        )
    }

    fun validateField(
        field: BookValidationField,
        value: String
    ): Set<BookValidationError> {
        val error = when (field) {
            BookValidationField.TITLE -> validateTitle(value)

            BookValidationField.AUTHOR -> validateAuthor(value)

            BookValidationField.TOTAL_PAGES -> validateTotalPages(value)
        }

        return setOfNotNull(error)
    }

    private fun validateTitle(value: String): BookValidationError? =
        when {
            value.isBlank() -> BookValidationError.TITLE_REQUIRED
            value.trim().length < MIN_TITLE_LENGTH ->
                BookValidationError.TITLE_TOO_SHORT
            value.length > MAX_TITLE_LENGTH ->
                BookValidationError.TITLE_TOO_LONG
            else -> null
        }

    private fun validateAuthor(value: String): BookValidationError? =
        when {
            value.isBlank() -> BookValidationError.AUTHOR_REQUIRED
            value.trim().length < MIN_AUTHOR_LENGTH ->
                BookValidationError.AUTHOR_TOO_SHORT
            value.length > MAX_AUTHOR_LENGTH ->
                BookValidationError.AUTHOR_TOO_LONG
            else -> null
        }

    private fun validateTotalPages(value: String): BookValidationError? {
        val pages = value.toLongOrNull()

        return if (pages == null || pages !in 1L..MAX_TOTAL_PAGES) {
            BookValidationError.INVALID_TOTAL_PAGES
        } else {
            null
        }
    }
}

@Composable
fun Set<BookValidationError>.getErrorMessage(
    field: BookValidationField
): String? {
    val error = firstOrNull { it.field == field } ?: return null

    return when (error) {
        BookValidationError.TITLE_REQUIRED ->
            stringResource(R.string.validation_title_required)

        BookValidationError.TITLE_TOO_SHORT ->
            stringResource(R.string.validation_title_too_short)

        BookValidationError.TITLE_TOO_LONG ->
            stringResource(R.string.validation_title_too_long)

        BookValidationError.AUTHOR_REQUIRED ->
            stringResource(R.string.validation_author_required)

        BookValidationError.AUTHOR_TOO_SHORT ->
            stringResource(R.string.validation_author_too_short)

        BookValidationError.AUTHOR_TOO_LONG ->
            stringResource(R.string.validation_author_too_long)

        BookValidationError.INVALID_TOTAL_PAGES ->
            stringResource(R.string.validation_invalid_total_pages)
    }
}