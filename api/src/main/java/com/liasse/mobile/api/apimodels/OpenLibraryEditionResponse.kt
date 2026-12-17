package com.liasse.mobile.api.apimodels

import com.google.gson.annotations.SerializedName

data class OpenLibraryEdition(
    @SerializedName("key") val key: String? = null,
    @SerializedName("title") val title: String? = null,
    @SerializedName("authors") val authors: List<OpenLibraryNamed>? = null,
    @SerializedName("publishers") val publishers: List<OpenLibraryNamed>? = null,
    @SerializedName("publish_date") val publishDate: String? = null,
    @SerializedName("number_of_pages") val numberOfPages: Int? = null,
    @SerializedName("identifiers") val identifiers: OpenLibraryIdentifiers? = null,
    @SerializedName("cover") val cover: OpenLibraryCover? = null,
)

data class OpenLibraryNamed(
    @SerializedName("name") val name: String? = null,
)

data class OpenLibraryIdentifiers(
    @SerializedName("isbn_10") val isbn10: List<String>? = null,
    @SerializedName("isbn_13") val isbn13: List<String>? = null,
)

data class OpenLibraryCover(
    @SerializedName("small") val small: String? = null,
    @SerializedName("medium") val medium: String? = null,
    @SerializedName("large") val large: String? = null,
)
