package com.liasse.mobile.api.apimodels

import com.google.gson.annotations.SerializedName

data class RecommendBookResponse(
    @SerializedName("numFound") val numFound: Int = 0,
    @SerializedName("docs") val docs: List<RecommendBookItem> = emptyList(),
)

data class RecommendBookItem(
    @SerializedName("key") val key: String,
    @SerializedName("title") val title: String? = null,
    @SerializedName("author_name") val authorNames: List<String>? = null,
    @SerializedName("cover_i") val coverId: Long? = null,
    @SerializedName("number_of_pages_median") val pageCount: Int? = null,
    @SerializedName("subject") val subjects: List<String>? = null,
)