package com.liasse.mobile.model.goodreads

import java.io.IOException
import java.io.Reader

internal class MalformedCsvException : IOException("A quoted field is never closed")

internal fun Reader.csvRecords(): Sequence<List<String>> = sequence {
    val reader = buffered()
    val field = StringBuilder()
    val record = mutableListOf<String>()
    var isQuoted = false
    var next = reader.read()
    if (next == BYTE_ORDER_MARK) next = reader.read()

    while (next != END_OF_FILE) {
        val char = next.toChar()
        next = reader.read()
        when {
            isQuoted && char == QUOTE && next == QUOTE.code -> {
                field.append(QUOTE)
                next = reader.read()
            }

            isQuoted && char == QUOTE -> isQuoted = false

            isQuoted -> field.append(char)

            char == QUOTE && field.isEmpty() -> isQuoted = true

            char == SEPARATOR -> record += field.takeText()

            char == '\n' || char == '\r' -> {
                record += field.takeText()
                if (!record.isBlankLine()) yield(record.toList())
                record.clear()
            }

            else -> field.append(char)
        }
    }

    if (isQuoted) throw MalformedCsvException()
    record += field.takeText()
    if (!record.isBlankLine()) yield(record.toList())
}

private fun StringBuilder.takeText(): String = toString().also { clear() }

private fun List<String>.isBlankLine(): Boolean = size == 1 && first().isBlank()

private const val END_OF_FILE = -1
private const val BYTE_ORDER_MARK = 0xFEFF
private const val QUOTE = '"'
private const val SEPARATOR = ','
