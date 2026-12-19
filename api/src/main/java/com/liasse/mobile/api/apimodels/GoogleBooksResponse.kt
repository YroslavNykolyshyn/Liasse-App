package com.liasse.mobile.api.apimodels

import com.google.gson.annotations.SerializedName

data class GoogleBooksResponse(
    @SerializedName("totalItems") val totalItems: Int = 0,
    @SerializedName("items") val items: List<GoogleVolumeItem>? = null,
)

data class GoogleVolumeItem(
    @SerializedName("id") val id: String,
    @SerializedName("volumeInfo") val volumeInfo: GoogleVolumeInfo? = null,
)

data class GoogleVolumeInfo(
    @SerializedName("title") val title: String? = null,
    @SerializedName("authors") val authors: List<String>? = null,
    @SerializedName("publisher") val publisher: String? = null,
    @SerializedName("publishedDate") val publishedDate: String? = null,
    @SerializedName("description") val description: String? = null,
    @SerializedName("pageCount") val pageCount: Int? = null,
    @SerializedName("categories") val categories: List<String>? = null,
    @SerializedName("industryIdentifiers") val industryIdentifiers: List<GoogleIndustryIdentifier>? = null,
    @SerializedName("imageLinks") val imageLinks: GoogleImageLinks? = null,
)

data class GoogleIndustryIdentifier(
    @SerializedName("type") val type: String? = null,
    @SerializedName("identifier") val identifier: String? = null,
)

data class GoogleImageLinks(
    @SerializedName("smallThumbnail") val smallThumbnail: String? = null,
    @SerializedName("thumbnail") val thumbnail: String? = null,
)
