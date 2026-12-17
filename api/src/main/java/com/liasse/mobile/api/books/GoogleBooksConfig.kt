package com.liasse.mobile.api.books

data class GoogleBooksConfig(
    val apiKey: String,
) {
    val isConfigured: Boolean
        get() = apiKey.isNotBlank()
}
