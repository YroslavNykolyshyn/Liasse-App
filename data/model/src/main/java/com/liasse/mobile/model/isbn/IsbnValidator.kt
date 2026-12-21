package com.liasse.mobile.model.isbn

sealed interface IsbnValidation {
    data class Valid(
        val isbn: Isbn,
    ) : IsbnValidation

    data object InvalidChecksum : IsbnValidation

    data object NotAnIsbn : IsbnValidation

    data object InvalidFormat : IsbnValidation
}

object IsbnValidator {
    private val ISBN_13_PREFIXES = listOf("978", "979")
    private const val ISBN_10_PREFIX = "978"

    fun validate(raw: String): IsbnValidation {
        val value = normalize(raw)
        return when {
            value.length == 13 && value.all(Char::isDigit) -> validateIsbn13(value)
            value.length == 10 && isIsbn10Shaped(value) -> validateIsbn10(value)
            value.length == 8 && value.all(Char::isDigit) -> IsbnValidation.NotAnIsbn
            else -> IsbnValidation.InvalidFormat
        }
    }

    fun parse(raw: String): Isbn? = (validate(raw) as? IsbnValidation.Valid)?.isbn

    fun normalize(raw: String): String = raw.filterNot { it.isWhitespace() || it == '-' }.uppercase()

    fun isValidIsbn13(value: String): Boolean =
        value.length == 13 && value.all(Char::isDigit) && isbn13CheckDigit(value.take(12)) == value.last()

    fun isValidIsbn10(value: String): Boolean =
        value.length == 10 && isIsbn10Shaped(value) && isbn10CheckDigit(value.take(9)) == value.last()

    fun toIsbn13(isbn10: String): String? {
        if (!isValidIsbn10(isbn10)) return null
        val body = ISBN_10_PREFIX + isbn10.take(9)
        return body + isbn13CheckDigit(body)
    }

    fun toIsbn10(isbn13: String): String? {
        if (!isValidIsbn13(isbn13) || !isbn13.startsWith(ISBN_10_PREFIX)) return null
        val body = isbn13.substring(3, 12)
        return body + isbn10CheckDigit(body)
    }

    private fun validateIsbn13(value: String): IsbnValidation = when {
        ISBN_13_PREFIXES.none(value::startsWith) -> IsbnValidation.NotAnIsbn
        !isValidIsbn13(value) -> IsbnValidation.InvalidChecksum
        else -> IsbnValidation.Valid(Isbn(value))
    }

    private fun validateIsbn10(value: String): IsbnValidation {
        val isbn13 = toIsbn13(value) ?: return IsbnValidation.InvalidChecksum
        return IsbnValidation.Valid(Isbn(isbn13))
    }

    private fun isIsbn10Shaped(value: String): Boolean =
        value.take(9).all(Char::isDigit) && (value[9].isDigit() || value[9] == 'X')

    private fun isbn13CheckDigit(first12: String): Char {
        val sum = first12.mapIndexed { index, c ->
            c.digitToInt() * if (index % 2 == 0) 1 else 3
        }.sum()
        return ((10 - sum % 10) % 10).digitToChar()
    }

    private fun isbn10CheckDigit(first9: String): Char {
        val sum = first9.mapIndexed { index, c -> c.digitToInt() * (10 - index) }.sum()
        return when (val check = (11 - sum % 11) % 11) {
            10 -> 'X'
            else -> check.digitToChar()
        }
    }
}
